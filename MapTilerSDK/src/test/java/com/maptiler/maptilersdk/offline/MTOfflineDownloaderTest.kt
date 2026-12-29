/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class MTOfflineDownloaderTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context

    private class FakeTask(
        override val id: String,
        override val destinationFile: File? = null,
        private val error: Exception? = null,
        private val work: suspend () -> Unit = {},
    ) : MTDownloadTask {
        override suspend fun execute() {
            work()
            error?.let { throw it }
        }
    }

    @Before
    fun setUp() {
        context = mockk(relaxed = true)
        every { context.filesDir } returns tempFolder.newFolder("files")
        every { context.noBackupFilesDir } returns tempFolder.newFolder("no_backup")
        every { context.cacheDir } returns tempFolder.newFolder("cache")
    }

    @Test
    fun summaryCountsOutcomesAndFailuresDoNotStopOtherTasks() =
        runBlocking {
            val skippedFile = tempFolder.newFile("skipped.pbf").apply { writeBytes(byteArrayOf(1)) }
            val tasks =
                List(20) { FakeTask("ok-$it") } +
                    FakeTask("skipped", destinationFile = skippedFile) +
                    FakeTask("failed", error = IllegalStateException("404"))

            val summary = MTOfflineDownloader(context).download(tasks, "pack")

            assertEquals(20, summary.succeeded)
            assertEquals(1, summary.skipped)
            assertEquals(1, summary.failed)
            assertEquals("404", summary.firstError?.message)
            assertFalse(summary.isComplete(tasks.size))
        }

    @Test
    fun allTasksOnDiskComplete() =
        runBlocking {
            val tasks =
                List(50) { index ->
                    FakeTask("t-$index", destinationFile = tempFolder.newFile("$index.pbf").apply { writeBytes(byteArrayOf(1)) })
                }
            val reported = AtomicInteger()

            val summary =
                MTOfflineDownloader(
                    context,
                ).download(tasks, "pack") { completed, skipped -> reported.addAndGet(completed + skipped) }

            assertTrue(summary.isComplete(tasks.size))
            assertEquals(50, reported.get())
        }

    @Test
    fun cancelWithFullBufferDoesNotHang() =
        runBlocking {
            val downloader = MTOfflineDownloader(context, maxInFlight = 1)
            val started = CompletableDeferred<Unit>()
            // Far more tasks than the channel buffer, so the producer is suspended on a full buffer when cancelled.
            val tasks =
                List(1000) { index ->
                    FakeTask("t-$index", work = {
                        started.complete(Unit)
                        delay(50)
                    })
                }

            val run = async(Dispatchers.IO) { runCatching { downloader.download(tasks, "pack") } }
            started.await()
            downloader.cancel()

            val result = withTimeout(5_000) { run.await() }
            assertTrue(result.exceptionOrNull() is CancellationException)
        }

    @Test
    fun cancellingOneRunDoesNotAffectTheNext() =
        runBlocking {
            val downloader = MTOfflineDownloader(context, maxInFlight = 2)
            val started = CompletableDeferred<Unit>()
            val slowTasks =
                List(100) { index ->
                    FakeTask("slow-$index", work = {
                        started.complete(Unit)
                        delay(20)
                    })
                }

            val first = async(Dispatchers.IO) { runCatching { downloader.download(slowTasks, "pack") } }
            started.await()
            downloader.cancel()

            // A new run started right after cancelling, while the first run may still be winding down.
            val second = downloader.download(List(30) { FakeTask("new-$it") }, "pack")

            assertTrue(withTimeout(5_000) { first.await() }.exceptionOrNull() is CancellationException)
            assertEquals(30, second.succeeded)
            assertTrue(second.isComplete(30))
        }
}
