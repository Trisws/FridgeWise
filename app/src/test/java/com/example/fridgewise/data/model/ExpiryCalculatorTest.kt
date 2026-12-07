package com.example.fridgewise.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ExpiryCalculatorTest {

    private val today = LocalDate.of(2026, 12, 7)

    private fun item(expiry: LocalDate, name: String = "x") = FoodItem(
        name = name,
        quantity = 1.0,
        unit = FoodUnit.PIECE,
        purchaseDate = today.minusDays(10),
        expiryDate = expiry,
        storage = StorageLocation.FRIDGE,
        priceVnd = null,
        createdAt = 0L,
    )

    // --- daysLeft ---

    @Test
    fun `daysLeft is zero when expiry is today`() {
        assertEquals(0, ExpiryCalculator.daysLeft(today, today))
    }

    @Test
    fun `daysLeft is negative for past expiry and positive for future expiry`() {
        assertEquals(-1, ExpiryCalculator.daysLeft(today.minusDays(1), today))
        assertEquals(1, ExpiryCalculator.daysLeft(today.plusDays(1), today))
        assertEquals(3, ExpiryCalculator.daysLeft(today.plusDays(3), today))
        assertEquals(4, ExpiryCalculator.daysLeft(today.plusDays(4), today))
    }

    @Test
    fun `daysLeft counts across month and year boundary`() {
        val newYearsEve = LocalDate.of(2026, 12, 31)
        assertEquals(1, ExpiryCalculator.daysLeft(LocalDate.of(2027, 1, 1), newYearsEve))
        assertEquals(-1, ExpiryCalculator.daysLeft(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2)))
        assertEquals(1, ExpiryCalculator.daysLeft(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 2, 28)))
    }

    @Test
    fun `daysLeft handles leap day`() {
        assertEquals(2, ExpiryCalculator.daysLeft(LocalDate.of(2028, 3, 1), LocalDate.of(2028, 2, 28)))
    }

    // --- status boundaries ---

    @Test
    fun `status is EXPIRED one day after expiry`() {
        assertEquals(ExpiryStatus.EXPIRED, ExpiryCalculator.status(today.minusDays(1), today))
    }

    @Test
    fun `status is TODAY not EXPIRED on the expiry date itself`() {
        assertEquals(ExpiryStatus.TODAY, ExpiryCalculator.status(today, today))
    }

    @Test
    fun `status is SOON for one to three days left`() {
        assertEquals(ExpiryStatus.SOON, ExpiryCalculator.status(today.plusDays(1), today))
        assertEquals(ExpiryStatus.SOON, ExpiryCalculator.status(today.plusDays(2), today))
        assertEquals(ExpiryStatus.SOON, ExpiryCalculator.status(today.plusDays(3), today))
    }

    @Test
    fun `status is FRESH from four days left`() {
        assertEquals(ExpiryStatus.FRESH, ExpiryCalculator.status(today.plusDays(4), today))
    }

    @Test
    fun `status handles far past and far future`() {
        assertEquals(ExpiryStatus.EXPIRED, ExpiryCalculator.status(today.minusYears(5), today))
        assertEquals(ExpiryStatus.FRESH, ExpiryCalculator.status(today.plusYears(5), today))
    }

    @Test
    fun `status is SOON when expiry is next day across year boundary`() {
        assertEquals(
            ExpiryStatus.SOON,
            ExpiryCalculator.status(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 31)),
        )
        assertEquals(
            ExpiryStatus.FRESH,
            ExpiryCalculator.status(LocalDate.of(2027, 1, 4), LocalDate.of(2026, 12, 31)),
        )
    }

    // --- summary ---

    @Test
    fun `summary of empty list is all zero`() {
        assertEquals(InventorySummary(0, 0, 0, 0), ExpiryCalculator.summary(emptyList(), today))
    }

    @Test
    fun `summary counts per status and inStock excludes expired`() {
        val items = listOf(
            item(today.minusDays(3)), // EXPIRED
            item(today.minusDays(1)), // EXPIRED
            item(today), // TODAY
            item(today.plusDays(1)), // SOON
            item(today.plusDays(3)), // SOON
            item(today.plusDays(4)), // FRESH
            item(today.plusDays(30)), // FRESH
        )
        assertEquals(
            InventorySummary(inStock = 5, today = 1, soon = 2, expired = 2),
            ExpiryCalculator.summary(items, today),
        )
    }

    @Test
    fun `summary counts item expiring today as in stock`() {
        assertEquals(
            InventorySummary(inStock = 1, today = 1, soon = 0, expired = 0),
            ExpiryCalculator.summary(listOf(item(today)), today),
        )
    }

    @Test
    fun `summary with only expired items has zero in stock`() {
        assertEquals(
            InventorySummary(inStock = 0, today = 0, soon = 0, expired = 2),
            ExpiryCalculator.summary(listOf(item(today.minusDays(1)), item(today.minusDays(9))), today),
        )
    }
}
