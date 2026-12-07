package com.example.fridgewise.work

import com.example.fridgewise.data.model.ExpiryCalculator
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import java.time.LocalDate

/** One line of the reminder notification. */
data class ReminderLine(val name: String, val status: ExpiryStatus, val daysLeft: Int)

/** Content of the daily summary notification (AC 4.2). */
data class ReminderContent(val total: Int, val lines: List<ReminderLine>, val moreCount: Int)

/** Pure selection of what the daily reminder shows. `today` is passed in, never read from a clock. */
object ReminderPlanner {
    const val MAX_LINES = 5

    /** Returns `null` when no item is [ExpiryStatus.TODAY] or [ExpiryStatus.SOON] (AC 4.3). */
    fun plan(items: List<FoodItem>, today: LocalDate): ReminderContent? {
        val due = items
            .map { item ->
                ReminderLine(
                    name = item.name,
                    status = ExpiryCalculator.status(item.expiryDate, today),
                    daysLeft = ExpiryCalculator.daysLeft(item.expiryDate, today),
                )
            }
            .filter { it.status == ExpiryStatus.TODAY || it.status == ExpiryStatus.SOON }
            .sortedWith(compareBy<ReminderLine> { it.daysLeft }.thenBy { it.name })
        if (due.isEmpty()) return null
        return ReminderContent(
            total = due.size,
            lines = due.take(MAX_LINES),
            moreCount = (due.size - MAX_LINES).coerceAtLeast(0),
        )
    }
}
