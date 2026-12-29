/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MTOfflineStorageMigrationTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun writePack(
        root: File,
        id: String,
        content: String = "{}",
    ) {
        val packDir = File(root, id)
        File(packDir, "tiles/v/0/0").mkdirs()
        File(packDir, "metadata.json").writeText(content)
        File(packDir, "tiles/v/0/0/0.pbf").writeBytes(byteArrayOf(1))
    }

    @Test
    fun storesPacksOutsideAutoBackupAndMigratesLegacyPacks() {
        val context = mockk<Context>(relaxed = true)
        val filesDir = tempFolder.newFolder("files")
        val noBackupDir = tempFolder.newFolder("no_backup")
        every { context.filesDir } returns filesDir
        every { context.noBackupFilesDir } returns noBackupDir
        writePack(File(filesDir, "MapTilerSDK/Offline"), "A")

        val root = MTOfflineStoragePaths.getRootDirectory(context)

        assertEquals(File(noBackupDir, "MapTilerSDK/Offline"), root)
        assertTrue(File(root, "A/tiles/v/0/0/0.pbf").exists())
        assertFalse(File(filesDir, "MapTilerSDK/Offline").exists())
    }

    @Test
    fun movesLegacyDirectoryWhenRootIsMissing() {
        val legacyRoot = File(tempFolder.root, "files/MapTilerSDK/Offline")
        val root = File(tempFolder.root, "no_backup/MapTilerSDK/Offline")
        writePack(legacyRoot, "A")
        File(legacyRoot, "background_tasks.json").writeText("{}")

        val result = MTOfflineStorageMigration.migrate(legacyRoot, root)

        assertEquals(root, result)
        assertTrue(File(root, "A/tiles/v/0/0/0.pbf").exists())
        assertTrue(File(root, "background_tasks.json").exists())
        assertFalse(legacyRoot.exists())
    }

    @Test
    fun mergesIntoExistingRootWithoutOverwriting() {
        val legacyRoot = File(tempFolder.root, "files/MapTilerSDK/Offline")
        val root = File(tempFolder.root, "no_backup/MapTilerSDK/Offline")
        writePack(legacyRoot, "A")
        writePack(legacyRoot, "B", content = "legacy")
        writePack(root, "B", content = "current")

        val result = MTOfflineStorageMigration.migrate(legacyRoot, root)

        assertEquals(root, result)
        assertTrue(File(root, "A/metadata.json").exists())
        assertEquals("current", File(root, "B/metadata.json").readText())
        // The conflicting legacy pack is left in place, never deleted.
        assertTrue(File(legacyRoot, "B/metadata.json").exists())
    }

    @Test
    fun isIdempotentAndKeepsRootWhenNothingToMigrate() {
        val legacyRoot = File(tempFolder.root, "files/MapTilerSDK/Offline")
        val root = File(tempFolder.root, "no_backup/MapTilerSDK/Offline")
        assertEquals(root, MTOfflineStorageMigration.migrate(legacyRoot, root))

        writePack(legacyRoot, "A")
        MTOfflineStorageMigration.migrate(legacyRoot, root)
        assertEquals(root, MTOfflineStorageMigration.migrate(legacyRoot, root))
        assertTrue(File(root, "A/metadata.json").exists())
    }
}
