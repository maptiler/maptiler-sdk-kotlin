/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MTStoredTileRangeTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun addTile(
        tilesDir: File,
        sourceId: String,
        z: Int,
        x: Int,
        y: Int,
        ext: String,
    ) {
        val dir = File(tilesDir, "$sourceId/$z/$x").apply { mkdirs() }
        File(dir, "$y.$ext").writeBytes(byteArrayOf(1))
    }

    @Test
    fun scan_ReturnsZoomRangeAndBoundsOfStoredTiles() {
        val tilesDir = tempFolder.newFolder("tiles")
        addTile(tilesDir, "terrain", 2, 1, 1, "webp")
        addTile(tilesDir, "terrain", 2, 2, 2, "webp")
        addTile(tilesDir, "terrain", 3, 2, 2, "webp")
        addTile(tilesDir, "terrain", 3, 5, 5, "webp")

        val range = MTStoredTileRange.scan(tilesDir)["terrain"]!!

        assertEquals(2, range.minZoom)
        assertEquals(3, range.maxZoom)
        // Tiles x 1...2 and y 1...2 at zoom 2 span longitudes -90...90 and the latitudes between them.
        assertEquals(-90.0, range.bounds[0], 1e-9)
        assertEquals(-66.51326044311186, range.bounds[1], 1e-9)
        assertEquals(90.0, range.bounds[2], 1e-9)
        assertEquals(66.51326044311186, range.bounds[3], 1e-9)
    }

    @Test
    fun scan_BoundsIncludeAreasOnlyShallowerZoomsStore() {
        val tilesDir = tempFolder.newFolder("tiles")
        // The deepest zoom stores only part of the area, e.g. because the rest returned empty (204) tiles.
        addTile(tilesDir, "contours", 1, 0, 0, "pbf")
        addTile(tilesDir, "contours", 2, 1, 1, "pbf")

        val range = MTStoredTileRange.scan(tilesDir)["contours"]!!

        // Tile 0/0 at zoom 1 spans longitudes -180...0 and latitudes 0...85.05.
        assertEquals(-180.0, range.bounds[0], 1e-9)
        assertEquals(0.0, range.bounds[1], 1e-9)
        assertEquals(0.0, range.bounds[2], 1e-9)
        assertEquals(85.0511287798066, range.bounds[3], 1e-9)
    }

    @Test
    fun scan_SkipsSourcesWithoutTiles() {
        val tilesDir = tempFolder.newFolder("tiles")
        File(tilesDir, "empty/3").mkdirs()

        assertNull(MTStoredTileRange.scan(tilesDir)["empty"])
    }

    @Test
    fun transform_LimitsSourceToStoredTiles() {
        val style =
            buildJsonObject {
                put(
                    "sources",
                    buildJsonObject {
                        put(
                            "terrain-rgb",
                            buildJsonObject {
                                put("type", "raster-dem")
                                put("url", "https://api.maptiler.com/tiles/terrain-rgb-v2/tiles.json")
                            },
                        )
                    },
                )
            }
        val stored = MTStoredTileRange(minZoom = 9, maxZoom = 14, bounds = listOf(-111.0, 44.0, -110.0, 45.0))

        val source =
            MTStyleProcessor("http://127.0.0.1:1", "pack")
                .transform(style, maxZoom = 15, storedTiles = mapOf("terrain-rgb" to stored))["sources"]!!
                .jsonObject["terrain-rgb"]!!
                .jsonObject

        assertEquals(9, source["minzoom"]!!.jsonPrimitive.int)
        assertEquals(14, source["maxzoom"]!!.jsonPrimitive.int)
        assertEquals(listOf(-111.0, 44.0, -110.0, 45.0), source["bounds"]!!.jsonArray.map { it.jsonPrimitive.double })
    }

    @Test
    fun transform_WithoutStoredTiles_FallsBackToPackMaxZoom() {
        val style =
            buildJsonObject {
                put("sources", buildJsonObject { put("v", buildJsonObject { put("type", "vector") }) })
            }

        val source: JsonObject =
            MTStyleProcessor("http://127.0.0.1:1", "pack")
                .transform(style, maxZoom = 15)["sources"]!!
                .jsonObject["v"]!!
                .jsonObject

        assertEquals(JsonPrimitive(15), source["maxzoom"])
        assertTrue(source["bounds"] == null && source["minzoom"] == null)
    }
}
