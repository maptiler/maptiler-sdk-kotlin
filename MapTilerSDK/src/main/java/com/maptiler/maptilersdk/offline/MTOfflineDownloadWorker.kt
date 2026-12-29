/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.maptiler.maptilersdk.logging.MTLogType
import com.maptiler.maptilersdk.logging.MTLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A WorkManager worker responsible for downloading offline packs in the background.
 */
public class MTOfflineDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            val packId = inputData.getString("packId") ?: return@withContext Result.failure()

            MTLogger.log("Background download started for pack $packId", MTLogType.INFO)

            val metadata = MTOfflineStorage.loadMetadata(applicationContext, packId) ?: return@withContext Result.failure()
            val manifest = MTOfflineStorage.loadManifest(applicationContext, packId) ?: return@withContext Result.failure()

            val downloader = MTOfflineDownloader(applicationContext)
            val tasks = buildTasks(manifest, packId)

            metadata.state = MTOfflinePackState.DOWNLOADING
            MTOfflineStorage.saveMetadata(applicationContext, packId, metadata)

            var totalCompletedInSession = 0
            var initialSkipped = 0
            var lastSaveTime = 0L

            try {
                val summary =
                    downloader.download(tasks, packId) { completed, skipped ->
                        if (skipped > 0 && totalCompletedInSession == 0) {
                            initialSkipped = skipped
                        }
                        totalCompletedInSession += completed

                        val currentDownloaded = initialSkipped + totalCompletedInSession
                        metadata.downloadedResources = currentDownloaded

                        val now = System.currentTimeMillis()
                        // Throttle metadata saves to at most once per second during download
                        if (now - lastSaveTime > 1000 || currentDownloaded == metadata.totalResources) {
                            lastSaveTime = now
                            metadata.size = MTOfflineStorage.calculatePackSize(applicationContext, packId)
                            MTOfflineStorage.saveMetadata(applicationContext, packId, metadata)

                            // Publish progress so observers of the WorkInfo receive updates while the work is running.
                            setProgress(
                                workDataOf(
                                    KEY_DOWNLOADED_RESOURCES to currentDownloaded,
                                    KEY_TOTAL_RESOURCES to metadata.totalResources,
                                    KEY_TOTAL_TILE_RESOURCES to metadata.totalTileResources,
                                ),
                            )
                        }
                    }

                if (!summary.isComplete(tasks.size)) {
                    throw summary.firstError ?: IllegalStateException("${summary.failed} resources failed to download")
                }

                metadata.state = MTOfflinePackState.COMPLETED
                metadata.downloadedResources = metadata.totalResources
                metadata.size = MTOfflineStorage.calculatePackSize(applicationContext, packId)
                MTOfflineStorage.saveMetadata(applicationContext, packId, metadata)

                MTLogger.log("Background download completed for pack $packId", MTLogType.INFO)
                Result.success()
            } catch (e: Exception) {
                MTLogger.log("Background download failed for pack $packId: ${e.message}", MTLogType.ERROR)

                // If it was cancelled, we don't mark it as failed, it might be paused or cancelled by user
                if (isStopped) {
                    return@withContext Result.success()
                }

                metadata.state = MTOfflinePackState.FAILED
                MTOfflineStorage.saveMetadata(applicationContext, packId, metadata)
                // Retry a few times for transient errors, then report the failure instead of retrying forever.
                if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
            }
        }

    internal companion object {
        const val MAX_ATTEMPTS = 3
        const val KEY_DOWNLOADED_RESOURCES = "downloadedResources"
        const val KEY_TOTAL_RESOURCES = "totalResources"
        const val KEY_TOTAL_TILE_RESOURCES = "totalTileResources"
    }

    private fun buildTasks(
        from: MTManifest,
        packId: String,
    ): List<MTDownloadTask> {
        val tasks = mutableListOf<MTDownloadTask>()
        val context = applicationContext

        from.style?.let { style ->
            tasks.add(MTStyleDownloadTask(context, style, packId))
        }

        val otherResources = from.tiles + from.glyphs + from.sprites
        tasks.addAll(otherResources.map { MTResourceDownloadTask(context, it, packId) })

        return tasks
    }
}
