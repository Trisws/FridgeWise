package com.example.fridgewise.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class WorkManagerReminderSchedulerTest {
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerReminderScheduler

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        // The app removes the default initializer, so the test helper must initialise WorkManager itself.
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        workManager = WorkManager.getInstance(context)
        scheduler = WorkManagerReminderScheduler(workManager)
    }

    private fun infos(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(ExpiryReminderWorker.UNIQUE_NAME).get()

    @Test
    fun enabling_enqueuesExactlyOneUniquePeriodicWork() {
        scheduler.sync(true)

        val infos = infos()
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.single().state)
        assertEquals(TimeUnit.HOURS.toMillis(24), infos.single().periodicityInfo?.repeatIntervalMillis)
    }

    @Test
    fun enablingTwice_keepsSingleWorkWithSameId() {
        scheduler.sync(true)
        val firstId = infos().single().id

        scheduler.sync(true)

        val infos = infos()
        assertEquals(1, infos.size)
        assertEquals(firstId, infos.single().id)
        assertEquals(WorkInfo.State.ENQUEUED, infos.single().state)
        // KEEP must not touch the existing work; UPDATE would keep the id but bump the generation.
        assertEquals(0, infos.single().generation)
    }

    @Test
    fun disabling_cancelsTheWork() {
        scheduler.sync(true)

        scheduler.sync(false)

        assertTrue(infos().all { it.state == WorkInfo.State.CANCELLED })
        assertTrue(infos().none { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun disablingWhenNothingScheduled_isHarmless() {
        scheduler.sync(false)

        assertTrue(infos().none { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun reEnablingAfterCancel_enqueuesNewWork() {
        scheduler.sync(true)
        val firstId = infos().single().id
        scheduler.sync(false)

        scheduler.sync(true)

        val enqueued = infos().filter { it.state == WorkInfo.State.ENQUEUED }
        assertEquals(1, enqueued.size)
        assertNotEquals(firstId, enqueued.single().id)
    }
}
