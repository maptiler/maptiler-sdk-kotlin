/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import java.io.File
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.sinh

/**
 * Zoom range and geographic bounds of the tiles a pack stores for one source.
 *
 * The offline style advertises these on each local source so the map never requests tiles
 * the pack does not have, which would fail to load (raster tiles report an image error).
 */
internal data class MTStoredTileRange(
    val minZoom: Int,
    val maxZoom: Int,
    /** West, south, east, north in degrees. */
    val bounds: List<Double>,
    /**
     * The extension the tiles are stored with (e.g. `pbf`, `jpg`, `webp`). The offline style requests tiles
     * with this extension, so it always matches the files on disk.
     */
    val extension: String? = null,
) {
    internal companion object {
        /**
         * Scans the `<sourceId>/<z>/<x>/<y>.<ext>` tree under [tilesDir].
         *
         * @return The stored range per source id; sources without tiles are left out.
         */
        fun scan(tilesDir: File): Map<String, MTStoredTileRange> =
            tilesDir
                .listFiles { file -> file.isDirectory }
                .orEmpty()
                .mapNotNull { sourceDir -> scanSource(sourceDir)?.let { sourceDir.name to it } }
                .toMap()

        /**
         * The extension of the tiles stored for one source, or null if the source has no tiles.
         */
        fun storedExtension(
            tilesDir: File,
            sourceId: String,
        ): String? = scanSource(File(tilesDir, sourceId))?.extension

        private fun scanSource(sourceDir: File): MTStoredTileRange? {
            val zoomDirs =
                sourceDir
                    .listFiles { file -> file.isDirectory }
                    .orEmpty()
                    .mapNotNull { dir -> dir.name.toIntOrNull()?.let { it to dir } }
            val (maxZoom, maxZoomDir) = zoomDirs.maxByOrNull { it.first } ?: return null

            // The deepest zoom gives the tightest bounds; shallower zooms cover the same area.
            var minX = Int.MAX_VALUE
            var maxX = Int.MIN_VALUE
            var minY = Int.MAX_VALUE
            var maxY = Int.MIN_VALUE
            val extensionCounts = mutableMapOf<String, Int>()
            maxZoomDir.listFiles { file -> file.isDirectory }.orEmpty().forEach { xDir ->
                val x = xDir.name.toIntOrNull() ?: return@forEach
                xDir.listFiles().orEmpty().forEach { tile ->
                    val y = tile.nameWithoutExtension.toIntOrNull() ?: return@forEach
                    extensionCounts[tile.extension] = (extensionCounts[tile.extension] ?: 0) + 1
                    minX = minOf(minX, x)
                    maxX = maxOf(maxX, x)
                    minY = minOf(minY, y)
                    maxY = maxOf(maxY, y)
                }
            }
            if (minX == Int.MAX_VALUE) return null

            return MTStoredTileRange(
                minZoom = zoomDirs.minOf { it.first },
                maxZoom = maxZoom,
                bounds =
                    listOf(
                        tileEdgeLongitude(minX, maxZoom),
                        tileEdgeLatitude(maxY + 1, maxZoom),
                        tileEdgeLongitude(maxX + 1, maxZoom),
                        tileEdgeLatitude(minY, maxZoom),
                    ),
                extension = extensionCounts.maxByOrNull { it.value }?.key,
            )
        }

        private fun tileEdgeLongitude(
            x: Int,
            zoom: Int,
        ): Double = x.toDouble() / (1L shl zoom) * 360.0 - 180.0

        private fun tileEdgeLatitude(
            y: Int,
            zoom: Int,
        ): Double = Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * y.toDouble() / (1L shl zoom)))))
    }
}
