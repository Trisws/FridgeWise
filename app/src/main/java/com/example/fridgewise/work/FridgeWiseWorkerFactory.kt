package com.example.fridgewise.work

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.example.fridgewise.di.AppContainer

/** Injects [AppContainer] dependencies into workers (manual DI, ADR-002). */
class FridgeWiseWorkerFactory(private val container: AppContainer) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? = when (workerClassName) {
        ExpiryReminderWorker::class.java.name -> ExpiryReminderWorker(
            appContext = appContext,
            params = workerParameters,
            repository = container.foodRepository,
            clock = container.clock,
            notifier = container.reminderNotifier,
        )

        else -> null
    }
}
