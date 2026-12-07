package com.example.fridgewise.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Daily WorkManager entry point; all logic lives in [ReminderJob]. */
class ExpiryReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val job: ReminderJob,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = when (job.run(runAttemptCount)) {
        ReminderJob.Outcome.SUCCESS -> Result.success()
        ReminderJob.Outcome.RETRY -> Result.retry()
        ReminderJob.Outcome.FAILURE -> Result.failure()
    }

    companion object {
        const val UNIQUE_NAME = "expiry-reminder"
    }
}
