package com.example.fridgewise.data.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Pure expiry rules (docs/01-requirements.md §1). `today` is always passed in, never read from a clock. */
object ExpiryCalculator {
    const val SOON_THRESHOLD_DAYS = 3

    fun daysLeft(expiry: LocalDate, today: LocalDate): Int =
        ChronoUnit.DAYS.between(today, expiry).toInt()

    fun status(expiry: LocalDate, today: LocalDate): ExpiryStatus {
        val days = daysLeft(expiry, today)
        return when {
            days < 0 -> ExpiryStatus.EXPIRED
            days == 0 -> ExpiryStatus.TODAY
            days <= SOON_THRESHOLD_DAYS -> ExpiryStatus.SOON
            else -> ExpiryStatus.FRESH
        }
    }

    fun summary(items: List<FoodItem>, today: LocalDate): InventorySummary {
        val counts = items.groupingBy { status(it.expiryDate, today) }.eachCount()
        val expired = counts[ExpiryStatus.EXPIRED] ?: 0
        return InventorySummary(
            inStock = items.size - expired,
            today = counts[ExpiryStatus.TODAY] ?: 0,
            soon = counts[ExpiryStatus.SOON] ?: 0,
            expired = expired,
        )
    }
}
