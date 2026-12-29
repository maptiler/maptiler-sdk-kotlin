/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The outcome of a download run. A pack is complete only when every task succeeded or was already on disk.
 */
internal data class MTDownloadSummary(
    val succeeded: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    /** The first error of a failed task, if any. */
    val firstError: Exception? = null,
) {
    val processed: Int
        get() = succeeded + skipped

    fun isComplete(taskCount: Int): Boolean = failed == 0 && processed == taskCount
}

/**
 * An actor-like class responsible for managing offline downloads.
 */
internal class MTOfflineDownloader(
    private val context: Context,
    private val maxInFlight: Int = 5,
) {
    // A single download run. Each run has its own cancellation, so cancelling a run never affects a later one.
    private class Run(val channel: Channel<MTDownloadTask>) {
        @Volatile
        var isCancelled: Boolean = false
    }

    @Volatile
    private var currentRun: Run? = null

    private val progressMutex = Mutex()

    /**
     * Downloads the specified tasks.
     *
     * A failed task does not stop the others; failures are counted in the returned summary.
     *
     * @param tasks The list of tasks to execute.
     * @param packId The ID of the offline pack.
     * @param progressHandler A callback for progress updates (completed, skipped).
     * @return How many tasks succeeded, were already on disk, or failed.
     * @throws CancellationException If the run was cancelled.
     */
    suspend fun download(
        tasks: List<MTDownloadTask>,
        packId: String,
        progressHandler: (suspend (completed: Int, skipped: Int) -> Unit)? = null,
    ): MTDownloadSummary =
        withContext(Dispatchers.IO) {
            val run = Run(Channel(capacity = Channel.BUFFERED))
            currentRun = run

            MTOfflineStorage.cleanStaleTempFiles(context, packId)

            val (pendingTasks, skippedCount) = filterPendingTasks(tasks)
            progressMutex.withLock {
                progressHandler?.invoke(0, skippedCount)
            }

            if (pendingTasks.isEmpty()) return@withContext MTDownloadSummary(skipped = skippedCount)

            var succeeded = 0
            var failed = 0
            var firstError: Exception? = null

            try {
                coroutineScope {
                    // Workers (consumers)
                    repeat(maxInFlight) {
                        launch {
                            for (task in run.channel) {
                                if (run.isCancelled) break
                                try {
                                    task.execute()
                                    progressMutex.withLock {
                                        succeeded++
                                        if (!run.isCancelled) {
                                            progressHandler?.invoke(1, 0)
                                        }
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    progressMutex.withLock {
                                        failed++
                                        if (firstError == null) firstError = e
                                    }
                                }
                            }
                        }
                    }

                    // Producer
                    launch {
                        for (task in pendingTasks) {
                            if (run.isCancelled) break
                            run.channel.send(task)
                        }
                        run.channel.close() // Signal workers that no more tasks are coming
                    }
                }
            } catch (e: Exception) {
                if (run.isCancelled || e is CancellationException) {
                    throw CancellationException("Download cancelled")
                }
                throw e
            }

            if (run.isCancelled) {
                throw CancellationException("Download cancelled")
            }
            progressMutex.withLock {
                MTDownloadSummary(succeeded = succeeded, skipped = skippedCount, failed = failed, firstError = firstError)
            }
        }

    private fun filterPendingTasks(tasks: List<MTDownloadTask>): Pair<List<MTDownloadTask>, Int> {
        val pendingTasks = mutableListOf<MTDownloadTask>()
        var skippedCount = 0

        for (task in tasks) {
            val destFile = task.destinationFile
            if (destFile != null && MTOfflineStorage.isFileVerified(destFile)) {
                // Check for size mismatch if it's a resource task
                if (task is MTResourceDownloadTask) {
                    val expectedSize = task.resource.size
                    if (expectedSize == null || destFile.length() == expectedSize) {
                        skippedCount++
                        continue
                    }
                } else {
                    skippedCount++
                    continue
                }
            }
            pendingTasks.add(task)
        }

        return Pair(pendingTasks, skippedCount)
    }

    /**
     * Cancels the ongoing download process.
     */
    fun cancel() {
        val run = currentRun ?: return
        run.isCancelled = true
        // Cancelling the channel wakes up a producer suspended on a full buffer and stops the workers.
        run.channel.cancel()
    }
}
