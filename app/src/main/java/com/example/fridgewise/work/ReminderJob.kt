package com.example.fridgewise.work

import com.example.fridgewise.data.repository.FoodRepository
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.LocalDate

/** Plain-JVM body of [ExpiryReminderWorker]: one summary notification or nothing (AC 4.2, 4.3). */
class ReminderJob(
    private val repository: FoodRepository,
    private val clock: Clock,
    private val notifier: ReminderNotifier,
) {
    enum class Outcome { SUCCESS, RETRY, FAILURE }

    /** @param attempt zero-based run attempt; a failure is retried once, then reported as [Outcome.FAILURE]. */
    suspend fun run(attempt: Int): Outcome = try {
        val content = ReminderPlanner.plan(repository.getAll(), LocalDate.now(clock))
        if (content != null) notifier.notify(content)
        Outcome.SUCCESS
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (attempt < MAX_RETRIES) Outcome.RETRY else Outcome.FAILURE
    }

    private companion object {
        const val MAX_RETRIES = 1
    }
}
