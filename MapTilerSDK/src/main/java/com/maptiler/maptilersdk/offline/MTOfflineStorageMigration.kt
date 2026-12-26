/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import com.maptiler.maptilersdk.logging.MTLogType
import com.maptiler.maptilersdk.logging.MTLogger
import java.io.File

/**
 * Moves offline packs from the legacy `filesDir` location into `noBackupFilesDir`.
 *
 * Both directories are in the app's data directory on the same volume, so moving is a rename: it is atomic,
 * copies no data and needs no free space. No pack is ever deleted; if a move fails, packs stay where they are
 * and the move is retried on the next launch.
 */
internal object MTOfflineStorageMigration {
    /**
     * Moves the contents of [legacyRoot] into [root] and returns the directory to use.
     *
     * When [root] does not exist yet, the whole directory is moved at once, and [legacyRoot] is returned only if
     * that move fails. Otherwise each pack is moved separately, items already present in [root] are left in place,
     * and [root] is returned. A pack that could not be moved stays in [legacyRoot] and is moved on the next launch.
     */
    fun migrate(
        legacyRoot: File,
        root: File,
    ): File {
        if (!legacyRoot.exists()) {
            return root
        }

        return try {
            if (!root.exists()) {
                root.parentFile?.mkdirs()
                if (legacyRoot.renameTo(root)) {
                    MTLogger.log("Moved offline packs to ${root.path}", MTLogType.INFO)
                    root
                } else {
                    MTLogger.log("Failed to move offline packs from ${legacyRoot.path}", MTLogType.ERROR)
                    legacyRoot
                }
            } else {
                legacyRoot.listFiles().orEmpty().forEach { item ->
                    val destination = File(root, item.name)
                    if (!destination.exists() && !item.renameTo(destination)) {
                        MTLogger.log("Failed to move offline pack item ${item.name}", MTLogType.ERROR)
                    }
                }
                if (legacyRoot.list()?.isEmpty() == true) {
                    legacyRoot.delete()
                }
                root
            }
        } catch (e: Exception) {
            MTLogger.log("Failed to move offline packs from ${legacyRoot.path}: ${e.message}", MTLogType.ERROR)
            if (root.exists()) root else legacyRoot
        }
    }
}
