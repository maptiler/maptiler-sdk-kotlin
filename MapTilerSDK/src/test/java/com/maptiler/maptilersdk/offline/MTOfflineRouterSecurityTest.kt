/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MTOfflineRouterSecurityTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var router: MTOfflineRouter

    // Creates a pack with the files a pack has on disk, including ones that must never be served.
    @Before
    fun setUp() {
        val context = mockk<Context>(relaxed = true)
        every { context.filesDir } returns tempFolder.newFolder("files")
        every { context.noBackupFilesDir } returns tempFolder.newFolder("no_backup")

        val root = MTOfflineStoragePaths.getRootDirectory(context)
        val packDir = File(root, "p")
        File(packDir, "tiles/v/1/2").mkdirs()
        File(packDir, "glyphs/Font").mkdirs()
        File(packDir, "tiles/v/1/2/3.pbf").writeBytes(byteArrayOf(1))
        File(packDir, "glyphs/Font/0-255.pbf").writeBytes(byteArrayOf(1))
        File(packDir, "style.json").writeText("{}")
        File(packDir, "manifest.json").writeText("""{"key":"secret"}""")
        File(packDir, "metadata.json").writeText("{}")
        File(root, "background_tasks.json").writeText("{}")

        router = MTOfflineRouter(context)
    }

    @Test
    fun servesMapResources() {
        assertNotNull(router.resolve("/offline/p/style.json"))
        assertNotNull(router.resolve("/offline/p/tiles/v/1/2/3.pbf"))
        assertNotNull(router.resolve("/offline/p/glyphs/Font/0-255.pbf")?.file)
        assertNotNull(router.resolve("/offline/p/glyphs/Font%2COther/0-255.pbf")?.file)
        assertNotNull(router.resolve("/offline/p/style.json?v=1"))
    }

    @Test
    fun doesNotServePackInternals() {
        assertNull(router.resolve("/offline/p/manifest.json"))
        assertNull(router.resolve("/offline/p/metadata.json"))
    }

    @Test
    fun rejectsPathTraversal() {
        val paths =
            listOf(
                "/offline/p/tiles/../../p/manifest.json",
                "/offline/p/tiles/%2E%2E/%2E%2E/p/manifest.json",
                "/offline/p/tiles/v/..%2F..%2F..%2Fmanifest.json/2/3.pbf",
                "/offline/p/tiles/%2E%2E/%2E%2E/%2E%2E/background_tasks.json",
                "/offline/../p/style.json",
                "/offline/p/sprite..%2Fmanifest.json",
                "/offline/p/glyphs/..%2F..%2Fp/manifest.json",
                "/offline/p/glyphs/%2E%2E/0-255.pbf",
                "/offline/p//style.json",
            )
        for (path in paths) {
            assertNull("$path must not resolve", router.resolve(path))
        }
    }

    @Test
    fun rejectsMalformedTileCoordinates() {
        assertNull(router.resolve("/offline/p/tiles/v/a/2/3.pbf"))
        assertNull(router.resolve("/offline/p/tiles/v/1/2/three.pbf"))
    }

    @Test
    fun pathComponentsRejectUnsafeComponents() {
        assertNull(MTOfflineRouter.pathComponents("/offline/%2E%2E/x"))
        assertNull(MTOfflineRouter.pathComponents("/offline/a%2Fb/x"))
        assertNull(MTOfflineRouter.pathComponents("/offline/a%5Cb/x"))
        assertNull(MTOfflineRouter.pathComponents("offline/p/style.json"))
        assertFalse(MTOfflineRouter.pathComponents("/offline/p/glyphs/A%20B/0-255.pbf").isNullOrEmpty())
    }
}
