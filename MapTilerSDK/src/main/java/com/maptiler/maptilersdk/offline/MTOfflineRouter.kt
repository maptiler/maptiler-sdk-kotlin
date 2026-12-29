/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import java.io.File

/**
 * Handles routing of offline asset requests to local file system paths.
 *
 * Only the files a map needs are served: the style, sprites, glyphs and tiles of a pack. Pack internals such as
 * the manifest and metadata are never served, and paths that could leave the pack directory are rejected.
 */
internal class MTOfflineRouter(internal val context: Context) {
    /**
     * Represents a resolved offline resource.
     *
     * [file] is null for an empty response: glyph ranges a pack did not download are answered with an empty
     * glyph set, so the map renders the characters it has instead of failing the request.
     */
    data class ResolvedResource(
        val file: File?,
        val mimeType: String,
    )

    /**
     * Resolves a virtual path to a local file and its MIME type.
     *
     * @param rawPath The percent-encoded request path, expected to start with "/offline/".
     * @return The resolved resource, or null if not found or invalid.
     */
    fun resolve(rawPath: String): ResolvedResource? {
        // Expected: offline/<packID>/<resource...>
        val components = pathComponents(rawPath) ?: return null
        if (components.size < 3 || components[0] != "offline") {
            return null
        }

        val packId = components[1]
        val resource = components.drop(2)

        // Check if the pack is past its grace period.
        // If it is, we should not serve resources from it anymore.
        val isValid =
            try {
                val metadata = MTOfflineStorage.loadMetadataBlocking(context, packId)
                metadata == null || !metadata.isPastGracePeriod
            } catch (e: Exception) {
                true // Fallback to allowing if metadata is unreadable
            }

        if (!isValid) {
            return null
        }

        val packDir = MTOfflineStoragePaths.getPackDirectory(context, packId)
        val name = resource.first()

        val resolved =
            when {
                resource.size == 1 && name == "style.json" ->
                    existingFile(File(packDir, "style.json"), "application/json")

                resource.size == 1 && isSpriteFile(name) ->
                    existingFile(File(packDir, name), if (name.endsWith(".json")) "application/json" else "image/png")

                name == "glyphs" -> resolveGlyphs(packDir, resource.drop(1))

                name == "tiles" -> resolveTiles(packDir, resource.drop(1))

                else -> null
            } ?: return null

        val file = resolved.file
        return if (file == null || isInside(file, packDir)) resolved else null
    }

    private fun existingFile(
        file: File,
        mimeType: String,
    ): ResolvedResource? = if (file.isFile) ResolvedResource(file, mimeType) else null

    private fun resolveGlyphs(
        packDir: File,
        components: List<String>,
    ): ResolvedResource? {
        // components: {fontstack}, {range}.pbf
        if (components.size != 2 || !isGlyphRange(components[1])) return null

        val fontstack = components[0]
        val rangePbf = components[1]

        // Packs store glyphs under the whole font stack; fall back to the individual fonts of the stack.
        val fonts = listOf(fontstack) + fontstack.split(",").map { it.trim() }
        val glyphsDir = File(packDir, "glyphs")

        for (font in fonts) {
            if (!isSafeComponent(font)) continue
            val file = File(File(glyphsDir, font), rangePbf)
            if (file.isFile) {
                return ResolvedResource(file, "application/x-protobuf")
            }
        }

        return ResolvedResource(null, "application/x-protobuf")
    }

    private fun resolveTiles(
        packDir: File,
        components: List<String>,
    ): ResolvedResource? {
        // components: {sourceId}, {z}, {x}, {y}.{ext}
        if (components.size != 4) return null

        val z = components[1].toIntOrNull() ?: return null
        val x = components[2].toIntOrNull() ?: return null
        val y = components[3].substringBeforeLast('.').toIntOrNull() ?: return null
        val requestedExtension = if (components[3].contains('.')) components[3].substringAfterLast('.').lowercase() else ""

        val xDir = File(File(File(File(packDir, "tiles"), components[0]), z.toString()), x.toString())

        // Packs downloaded before the tile format was detected from TileJSON store raster tiles as `.pbf`.
        val candidates = listOf(requestedExtension) + TILE_EXTENSIONS.filter { it != requestedExtension }
        for (candidate in candidates) {
            val file = File(xDir, "$y.$candidate")
            if (file.isFile) {
                return ResolvedResource(file, tileMimeType(file, candidate))
            }
        }
        return null
    }

    private fun isInside(
        file: File,
        directory: File,
    ): Boolean = file.canonicalPath.startsWith(directory.canonicalPath + File.separator)

    /**
     * The MIME type of a tile, detected from its first bytes so that tiles stored with a wrong extension
     * are still decoded by the map.
     */
    private fun tileMimeType(
        file: File,
        extension: String,
    ): String {
        val header = ByteArray(12)
        val read =
            try {
                file.inputStream().use { it.read(header) }
            } catch (e: Exception) {
                0
            }
        return when {
            read >= 3 && header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte() ->
                "image/jpeg"
            read >= 4 && header.copyOfRange(0, 4).contentEquals(PNG_SIGNATURE) -> "image/png"
            read >= 12 &&
                header.copyOfRange(0, 4).contentEquals("RIFF".toByteArray()) &&
                header.copyOfRange(8, 12).contentEquals("WEBP".toByteArray()) -> "image/webp"
            else -> getMimeType(extension)
        }
    }

    private fun getMimeType(extension: String): String {
        return when (extension) {
            "json" -> "application/json"
            "png" -> "image/png"
            "pbf" -> "application/x-protobuf"
            "webp" -> "image/webp"
            "jpg", "jpeg" -> "image/jpeg"
            else -> "application/octet-stream"
        }
    }

    internal companion object {
        private val TILE_EXTENSIONS = listOf("pbf", "jpg", "png", "webp", "jpeg")
        private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)

        /**
         * Splits the request path into percent-decoded components. Returns null for paths with empty, `.` or `..`
         * components, or components that decode to a path separator.
         */
        fun pathComponents(rawPath: String): List<String>? {
            val path = rawPath.substringBefore('?')
            if (!path.startsWith("/")) {
                return null
            }

            return path.substring(1).split("/").map { raw ->
                val component =
                    try {
                        // Request paths are percent-encoded (e.g. font stacks with spaces); keep `+` literal.
                        java.net.URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
                    } catch (e: IllegalArgumentException) {
                        return null
                    }
                if (!isSafeComponent(component)) {
                    return null
                }
                component
            }
        }

        private fun isSafeComponent(component: String): Boolean =
            component.isNotEmpty() &&
                component != "." &&
                component != ".." &&
                !component.contains('/') &&
                !component.contains('\\') &&
                !component.contains('\u0000')

        private fun isSpriteFile(name: String): Boolean = name.startsWith("sprite") && (name.endsWith(".json") || name.endsWith(".png"))

        // A glyph range file name such as `0-255.pbf`.
        private fun isGlyphRange(name: String): Boolean {
            if (!name.endsWith(".pbf")) return false
            val bounds = name.removeSuffix(".pbf").split("-")
            return bounds.size == 2 && bounds.all { it.toIntOrNull() != null }
        }
    }
}
