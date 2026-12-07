package com.example.fridgewise.work

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Unique 24 h periodic job; KEEP avoids duplicates on every app start (ADR-003). */
class WorkManagerReminderScheduler(private val workManager: WorkManager) : ReminderScheduler {
    override fun sync(enabled: Boolean) {
        if (enabled) {
            workManager.enqueueUniquePeriodicWork(
                ExpiryReminderWorker.UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ExpiryReminderWorker>(REPEAT_INTERVAL_HOURS, TimeUnit.HOURS).build(),
            )
        } else {
            workManager.cancelUniqueWork(ExpiryReminderWorker.UNIQUE_NAME)
        }
    }

    private companion object {
        const val REPEAT_INTERVAL_HOURS = 24L
    }
}
