package com.example.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.ResearchDatabase
import java.util.concurrent.TimeUnit

/**
 * Background integrity worker ensuring all 37 master records and 8 reference rules remain intact
 * and updating the last integrity check timestamp in user_settings.
 */
class ResearchIntegrityWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = ResearchDatabase.getInstance(applicationContext)
            ResearchDatabase.ensurePreloaded(db)
            val current = db.researchEngineDao().getUserSettings()
            if (current != null) {
                db.researchEngineDao().upsertUserSettings(
                    current.copy(lastIntegrityCheckAt = System.currentTimeMillis())
                )
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "research_flash_integrity_check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ResearchIntegrityWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
