package com.example.fridgewise.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fridgewise.data.repository.FoodRepository
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.LocalDate

/** Daily job: posts one summary of items expiring today or soon, or nothing (AC 4.2, 4.3). */
class ExpiryReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val repository: FoodRepository,
    private val clock: Clock,
    private val notifier: ReminderNotifier,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = try {
        val content = ReminderPlanner.plan(repository.getAll(), LocalDate.now(clock))
        if (content != null) notifier.notify(content)
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
    }

    companion object {
        const val UNIQUE_NAME = "expiry-reminder"
        private const val MAX_RETRIES = 1
    }
}
