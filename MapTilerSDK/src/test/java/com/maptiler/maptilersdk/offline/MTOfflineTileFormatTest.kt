/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import android.net.Uri
import com.maptiler.maptilersdk.helpers.JsonConfig
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.URL

class MTOfflineTileFormatTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val jpegHeader =
        byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 0x10, 0x4A, 0x46, 0x49, 0x46, 0, 1)

    private fun source(
        id: String,
        type: String,
        template: String,
        format: String? = null,
    ) = MTOfflineSourceMetadata(id, type, template, 0, 14, format)

    // Glyph URLs percent-encode font stacks with android.net.Uri, which is not available in unit tests.
    @Before
    fun mockUriEncoding() {
        mockkStatic(Uri::class)
        every { Uri.encode(any()) } answers { java.net.URLEncoder.encode(firstArg<String>(), "UTF-8") }
    }

    @After
    fun unmockUriEncoding() {
        unmockkStatic(Uri::class)
    }

    @Test
    fun extensionComesFromTileJSONFormat() {
        // MapTiler TileJSON templates have no extension; the format field tells the tile type.
        val base = "https://api.maptiler.com/tiles"
        assertEquals("jpg", MTOfflineResourcePlan.tileExtension(source("s", "raster", "$base/satellite-v2/{z}/{x}/{y}?key=K", "jpg")))
        assertEquals(
            "webp",
            MTOfflineResourcePlan.tileExtension(source("t", "raster-dem", "$base/terrain-rgb-v2/{z}/{x}/{y}?key=K", "webp")),
        )
        assertEquals("pbf", MTOfflineResourcePlan.tileExtension(source("v", "vector", "$base/v3/{z}/{x}/{y}?key=K", "pbf")))
    }

    @Test
    fun extensionFallsBackToTemplateThenSourceType() {
        assertEquals("jpg", MTOfflineResourcePlan.tileExtension(source("a", "raster", "https://t/{z}/{x}/{y}.jpeg?key=K")))
        assertEquals("png", MTOfflineResourcePlan.tileExtension(source("b", "raster", "https://t/{z}/{x}/{y}.png")))
        assertEquals("png", MTOfflineResourcePlan.tileExtension(source("c", "raster", "https://t/{z}/{x}/{y}")))
        assertEquals("webp", MTOfflineResourcePlan.tileExtension(source("d", "raster-dem", "https://t/{z}/{x}/{y}")))
        assertEquals("pbf", MTOfflineResourcePlan.tileExtension(source("e", "vector", "https://t/{z}/{x}/{y}")))
        // A query parameter containing an extension does not count.
        assertEquals("pbf", MTOfflineResourcePlan.tileExtension(source("f", "vector", "https://t/{z}/{x}/{y}?fallback=a.png")))
    }

    @Test
    fun tileJSONDecodesFormat() {
        val json = """{"tiles":["https://api.maptiler.com/tiles/satellite-v2/{z}/{x}/{y}?key=K"],"format":"jpg"}"""
        assertEquals("jpg", JsonConfig.json.decodeFromString(MTTileJSON.serializer(), json).format)
    }

    @Test
    fun manifestStoresTilesWithFormatExtensionAndWithoutKey() {
        val metadata =
            MTOfflineStyleMetadata(
                styleUrl = "https://api.maptiler.com/maps/satellite/style.json?key=K",
                sources =
                    listOf(
                        source("satellite", "raster", "https://api.maptiler.com/tiles/satellite-v2/{z}/{x}/{y}?key=K&mtsid=S", "jpg"),
                    ),
                glyphsTemplate = "https://api.maptiler.com/fonts/{fontstack}/{range}.pbf?key=K",
                fontStacks = listOf(listOf("Noto Sans Regular")),
                sprites = listOf(MTOfflineSpriteMetadata("default", "https://api.maptiler.com/maps/satellite/sprite?key=K")),
            )
        val region =
            MTOfflineRegionDefinition(
                bbox = MTBoundingBox(8.5, 47.3, 8.6, 47.4),
                minZoom = 0,
                maxZoom = 0,
                referenceStyle = MTMapReferenceStyle.CUSTOM(URL("https://api.maptiler.com/maps/satellite/style.json")),
                glyphRanges = MTOfflineGlyphRanges.Custom(listOf(0)),
            )
        val plan = MTOfflineResourcePlan(region, metadata)

        val tile = plan.tileResources(apiKey = "K").first()
        assertEquals("tiles/satellite/0/0/0.jpg", tile.destinationPath)
        assertEquals("https://api.maptiler.com/tiles/satellite-v2/0/0/0", tile.url)

        val resources = plan.tileResources("K") + plan.glyphResources("K") + plan.spriteResources("K")
        assertTrue(resources.isNotEmpty())
        assertTrue(resources.none { it.url.contains("key=") })
    }

    @Test
    fun storedRangeRecordsTileExtension() {
        val tilesDir = tempFolder.newFolder("tiles")
        File(tilesDir, "satellite/14/8579").mkdirs()
        File(tilesDir, "satellite/14/8579/5736.jpg").writeBytes(jpegHeader)

        assertEquals("jpg", MTStoredTileRange.scan(tilesDir)["satellite"]?.extension)
        assertEquals("jpg", MTStoredTileRange.storedExtension(tilesDir, "satellite"))
        assertNull(MTStoredTileRange.storedExtension(tilesDir, "missing"))
    }

    @Test
    fun styleRequestsTilesWithStoredExtension() {
        val style =
            buildJsonObject {
                put(
                    "sources",
                    buildJsonObject {
                        put(
                            "satellite",
                            buildJsonObject {
                                put("type", "raster")
                                put("url", "https://api.maptiler.com/tiles/satellite-v2/tiles.json")
                            },
                        )
                    },
                )
            }
        // A pack downloaded before the format was detected stores raster tiles as `.pbf`.
        val stored = MTStoredTileRange(13, 14, listOf(8.5, 47.3, 8.6, 47.4), extension = "pbf")
        val terrain = MTStoredTileRange(13, 14, listOf(8.5, 47.3, 8.6, 47.4), extension = "png")

        val sources =
            MTStyleProcessor("http://127.0.0.1:1/t", "p")
                .transform(
                    style,
                    isTerrainEnabled = true,
                    storedTiles = mapOf("satellite" to stored, "maptiler-terrain" to terrain),
                )["sources"]!!
                .jsonObject

        val satelliteTiles = sources["satellite"]!!.jsonObject["tiles"]!!.jsonArray.first().jsonPrimitive.content
        val terrainTiles = sources["maptiler-terrain"]!!.jsonObject["tiles"]!!.jsonArray.first().jsonPrimitive.content
        assertTrue(satelliteTiles.endsWith("{y}.pbf"))
        assertTrue(terrainTiles.endsWith("{y}.png"))
    }

    @Test
    fun routerServesTileStoredWithOtherExtension() {
        val context = mockk<Context>(relaxed = true)
        every { context.filesDir } returns tempFolder.newFolder("files")
        every { context.noBackupFilesDir } returns tempFolder.newFolder("no_backup")
        val tileDir = File(MTOfflineStoragePaths.getPackDirectory(context, "p"), "tiles/satellite/14/8579")
        tileDir.mkdirs()
        File(tileDir, "5736.pbf").writeBytes(jpegHeader)

        val resolved = MTOfflineRouter(context).resolve("/offline/p/tiles/satellite/14/8579/5736.jpg")

        assertEquals("5736.pbf", resolved?.file?.name)
        assertEquals("image/jpeg", resolved?.mimeType)
        assertFalse(resolved?.file == null)
    }
}
