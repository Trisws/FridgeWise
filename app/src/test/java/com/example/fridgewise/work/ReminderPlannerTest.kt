package com.example.fridgewise.work

import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ReminderPlannerTest {

    private val today = LocalDate.of(2026, 12, 7)

    private fun food(name: String, daysFromToday: Long) = FoodItem(
        name = name,
        quantity = 1.0,
        unit = FoodUnit.PIECE,
        purchaseDate = today.minusDays(5),
        expiryDate = today.plusDays(daysFromToday),
        storage = StorageLocation.FRIDGE,
        priceVnd = null,
        createdAt = 0L,
    )

    private fun names(c: ReminderContent) = c.lines.map { it.name }

    @Test
    fun noItemsReturnsNull() {
        assertNull(ReminderPlanner.plan(emptyList(), today))
    }

    @Test
    fun onlyFreshAndExpiredReturnsNull() {
        val items = listOf(food("a", -5), food("b", -1), food("c", 4), food("d", 30))
        assertNull(ReminderPlanner.plan(items, today))
    }

    @Test
    fun keepsTodayAndSoonExcludesExpiredAndFresh() {
        val items = listOf(food("expired", -2), food("today", 0), food("soon", 2), food("fresh", 10))
        val c = ReminderPlanner.plan(items, today)!!
        assertEquals(listOf("today", "soon"), names(c))
        assertEquals(2, c.total)
    }

    @Test
    fun boundaryDays() {
        assertNotNull(ReminderPlanner.plan(listOf(food("x", 3)), today))
        assertNull(ReminderPlanner.plan(listOf(food("x", 4)), today))
        assertNotNull(ReminderPlanner.plan(listOf(food("x", 0)), today))
        assertNull(ReminderPlanner.plan(listOf(food("x", -1)), today))
    }

    @Test
    fun sortedByDaysLeftThenName() {
        val items = listOf(food("b", 2), food("c", 0), food("a", 2), food("d", 1))
        val c = ReminderPlanner.plan(items, today)!!
        assertEquals(listOf("c", "d", "a", "b"), names(c))
    }

    @Test
    fun exactlyFiveHasNoMore() {
        val items = (1..5).map { food("i$it", 1) }
        val c = ReminderPlanner.plan(items, today)!!
        assertEquals(5, c.lines.size)
        assertEquals(0, c.moreCount)
        assertEquals(5, c.total)
    }

    @Test
    fun sevenEligibleShowsFiveAndMoreTwo() {
        val items = (1..7).map { food("i$it", (it % 4).toLong()) } + food("fresh", 20) + food("old", -3)
        val c = ReminderPlanner.plan(items, today)!!
        assertEquals(5, c.lines.size)
        assertEquals(2, c.moreCount)
        assertEquals(7, c.total)
        assertEquals(c.lines.sortedBy { it.daysLeft }, c.lines)
    }

    @Test
    fun lineDaysLeftAndStatusCorrect() {
        val c = ReminderPlanner.plan(listOf(food("t", 0), food("s", 3)), today)!!
        assertEquals(ReminderLine("t", ExpiryStatus.TODAY, 0), c.lines[0])
        assertEquals(ReminderLine("s", ExpiryStatus.SOON, 3), c.lines[1])
    }
}
