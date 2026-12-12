package com.example.ui

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters

/** Legacy worker kept for scheduled jobs from installed older versions. */
class SyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = Result.success()

    companion object {
        fun disable(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("BaqiyatAutoSync")
        }
    }
}
