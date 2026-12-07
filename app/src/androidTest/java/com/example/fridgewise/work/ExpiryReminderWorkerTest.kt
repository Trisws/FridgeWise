package com.example.fridgewise.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.data.repository.FoodRepository
import com.example.fridgewise.di.FridgeWiseApplication
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class ExpiryReminderWorkerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 7)
    private val clock = Clock.fixed(Instant.parse("2026-12-07T08:00:00Z"), ZoneOffset.UTC)

    private class RecordingNotifier : ReminderNotifier {
        val received = mutableListOf<ReminderContent>()
        override fun notify(content: ReminderContent) {
            received += content
        }
    }

    private class FakeRepository(
        private val items: List<FoodItem> = emptyList(),
        private val failure: Exception? = null,
    ) : FoodRepository {
        override fun observeAll(): Flow<List<FoodItem>> = flowOf(items)
        override fun observeById(id: Long): Flow<FoodItem?> = flowOf(items.firstOrNull { it.id == id })
        override suspend fun getAll(): List<FoodItem> = failure?.let { throw it } ?: items
        override suspend fun getById(id: Long): FoodItem? = items.firstOrNull { it.id == id }
        override suspend fun add(item: FoodItem): Long = error("not used")
        override suspend fun update(item: FoodItem) = error("not used")
        override suspend fun delete(id: Long) = error("not used")
        override suspend fun restore(item: FoodItem) = error("not used")
    }

    private fun item(id: Long, name: String, daysFromToday: Long) = FoodItem(
        id = id,
        name = name,
        quantity = 1.0,
        unit = FoodUnit.PIECE,
        purchaseDate = today.minusDays(5),
        expiryDate = today.plusDays(daysFromToday),
        storage = StorageLocation.FRIDGE,
        priceVnd = null,
        createdAt = 0,
    )

    private fun run(repo: FoodRepository, notifier: ReminderNotifier, attempt: Int = 0): ListenableWorker.Result {
        val factory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ): ListenableWorker? = if (workerClassName == ExpiryReminderWorker::class.java.name) {
                ExpiryReminderWorker(appContext, workerParameters, ReminderJob(repo, clock, notifier))
            } else {
                null
            }
        }
        val worker = TestListenableWorkerBuilder<ExpiryReminderWorker>(context)
            .setWorkerFactory(factory)
            .setRunAttemptCount(attempt)
            .build()
        return runBlocking { worker.doWork() }
    }

    @Test
    fun itemsDueWithinThreshold_succeedsAndNotifiesWithRightContent() {
        val notifier = RecordingNotifier()
        val repo = FakeRepository(
            listOf(
                item(1, "Thịt bò", 2),
                item(2, "Sữa", 0),
                item(3, "Gạo", 30),
                item(4, "Cũ", -2),
            ),
        )

        val result = run(repo, notifier)

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(1, notifier.received.size)
        val content = notifier.received.single()
        assertEquals(2, content.total)
        assertEquals(0, content.moreCount)
        assertEquals(
            listOf(
                ReminderLine("Sữa", ExpiryStatus.TODAY, 0),
                ReminderLine("Thịt bò", ExpiryStatus.SOON, 2),
            ),
            content.lines,
        )
    }

    @Test
    fun nothingDue_succeedsWithoutNotification() {
        val notifier = RecordingNotifier()
        val repo = FakeRepository(listOf(item(1, "Gạo", 30), item(2, "Cũ", -1)))

        val result = run(repo, notifier)

        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(notifier.received.isEmpty())
    }

    @Test
    fun emptyFridge_succeedsWithoutNotification() {
        val notifier = RecordingNotifier()

        assertEquals(ListenableWorker.Result.success(), run(FakeRepository(), notifier))
        assertTrue(notifier.received.isEmpty())
    }

    @Test
    fun repositoryFailure_retriesOnFirstAttemptThenFails() {
        val notifier = RecordingNotifier()
        val repo = FakeRepository(failure = IllegalStateException("db down"))

        assertEquals(ListenableWorker.Result.retry(), run(repo, notifier, attempt = 0))
        assertEquals(ListenableWorker.Result.failure(), run(repo, notifier, attempt = 1))
        assertTrue(notifier.received.isEmpty())
    }

    @Test
    fun productionWorkerFactory_buildsExpiryReminderWorker() {
        val container = (context as FridgeWiseApplication).container

        val worker = TestListenableWorkerBuilder<ExpiryReminderWorker>(context)
            .setWorkerFactory(FridgeWiseWorkerFactory(container))
            .build()

        assertEquals(ExpiryReminderWorker::class.java, worker.javaClass)
    }
}
