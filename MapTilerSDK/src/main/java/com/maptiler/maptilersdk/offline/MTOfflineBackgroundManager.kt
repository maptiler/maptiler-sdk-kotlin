/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.UUID

/**
 * Manages background downloading using WorkManager.
 */
internal object MTOfflineBackgroundManager {
    /**
     * The unique work name of a pack's background download.
     */
    fun uniqueWorkName(packId: String): String = "offline_pack_$packId"

    /**
     * Enqueues download tasks to be processed in the background.
     *
     * @return The id of the enqueued work.
     */
    fun enqueue(
        context: Context,
        packId: String,
        tasks: List<MTDownloadTask>,
    ): UUID {
        val workManager = WorkManager.getInstance(context)

        val constraints =
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .build()

        val inputData =
            Data.Builder()
                .putString("packId", packId)
                .build()

        val workRequest =
            OneTimeWorkRequestBuilder<MTOfflineDownloadWorker>()
                .setConstraints(constraints)
                .setInputData(inputData)
                .addTag("offline_pack_$packId")
                .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(packId),
            ExistingWorkPolicy.REPLACE,
            workRequest,
        )
        return workRequest.id
    }

    /**
     * Cancels any pending or running background tasks for the given pack.
     */
    fun cancelTasks(
        context: Context,
        packId: String,
    ) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(uniqueWorkName(packId))
    }
}
