package com.example.fridgewise.work

import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.testutil.FakeFoodRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CancellationException

class ReminderJobTest {

    private val clock = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    private val today = LocalDate.of(2026, 12, 7)
    private val notified = mutableListOf<ReminderContent>()
    private val notifier = ReminderNotifier { notified += it }

    private fun food(name: String, days: Long) = FoodItem(
        name = name, quantity = 1.0, unit = FoodUnit.PIECE,
        purchaseDate = today.minusDays(5), expiryDate = today.plusDays(days),
        storage = StorageLocation.FRIDGE, priceVnd = null, createdAt = 0L,
    )

    private fun job(repo: FakeFoodRepository) = ReminderJob(repo, clock, notifier)

    @Test
    fun dueItemsNotifyOnceAndSucceed() = runTest {
        val repo = FakeFoodRepository(listOf(food("soon", 2), food("today", 0), food("fresh", 9), food("old", -1)))
        assertEquals(ReminderJob.Outcome.SUCCESS, job(repo).run(0))
        assertEquals(1, notified.size)
        assertEquals(2, notified[0].total)
        assertEquals(
            listOf(ReminderLine("today", ExpiryStatus.TODAY, 0), ReminderLine("soon", ExpiryStatus.SOON, 2)),
            notified[0].lines,
        )
    }

    @Test
    fun onlyFreshOrExpiredDoesNotNotify() = runTest {
        val repo = FakeFoodRepository(listOf(food("fresh", 9), food("old", -1)))
        assertEquals(ReminderJob.Outcome.SUCCESS, job(repo).run(0))
        assertTrue(notified.isEmpty())
    }

    @Test
    fun emptyDoesNotNotify() = runTest {
        assertEquals(ReminderJob.Outcome.SUCCESS, job(FakeFoodRepository()).run(0))
        assertTrue(notified.isEmpty())
    }

    @Test
    fun failureRetriesOnceThenFails() = runTest {
        val repo = FakeFoodRepository(listOf(food("today", 0)))
        repo.failGetAll = IllegalStateException("boom")
        assertEquals(ReminderJob.Outcome.RETRY, job(repo).run(0))
        assertEquals(ReminderJob.Outcome.FAILURE, job(repo).run(1))
        assertTrue(notified.isEmpty())
    }

    @Test
    fun cancellationIsRethrown() = runTest {
        val repo = FakeFoodRepository()
        repo.failGetAll = CancellationException("cancelled")
        try {
            job(repo).run(0)
            fail("expected CancellationException")
        } catch (e: CancellationException) {
            assertEquals("cancelled", e.message)
        }
        assertTrue(notified.isEmpty())
    }
}
