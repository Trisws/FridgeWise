package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.testutil.FakeReminderScheduler
import com.example.fridgewise.testutil.FakeSettingsRepository
import com.example.fridgewise.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeSettingsRepository()
    private val scheduler = FakeReminderScheduler()
    private val vm = SettingsViewModel(repo, scheduler)

    @Test
    fun initialValueMirrorsRepository() {
        assertTrue(vm.remindersEnabled.value)
        val off = SettingsViewModel(FakeSettingsRepository(false), FakeReminderScheduler())
        assertFalse(off.remindersEnabled.value)
    }

    @Test
    fun disablingPersistsAndCancelsSchedule() {
        vm.setRemindersEnabled(false)
        assertFalse(repo.remindersEnabled.value)
        assertFalse(vm.remindersEnabled.value)
        assertEquals(listOf(false), scheduler.syncCalls)
    }

    @Test
    fun enablingPersistsAndReschedules() {
        val offRepo = FakeSettingsRepository(false)
        val sch = FakeReminderScheduler()
        val model = SettingsViewModel(offRepo, sch)
        model.setRemindersEnabled(true)
        assertTrue(offRepo.remindersEnabled.value)
        assertTrue(model.remindersEnabled.value)
        assertEquals(listOf(true), sch.syncCalls)
    }

    @Test
    fun togglingTwiceRecordsBothCallsInOrder() {
        vm.setRemindersEnabled(false)
        vm.setRemindersEnabled(true)
        assertEquals(listOf(false, true), scheduler.syncCalls)
        assertTrue(vm.remindersEnabled.value)
    }

    @Test
    fun shouldRequestTrueOnFreshState() {
        assertTrue(vm.shouldRequestNotificationPermission())
        assertFalse(vm.notificationPermissionAsked)
    }

    @Test
    fun shouldRequestFalseAfterRequested() {
        vm.onNotificationPermissionRequested()
        assertTrue(vm.notificationPermissionAsked)
        assertFalse(vm.shouldRequestNotificationPermission())
    }

    @Test
    fun shouldRequestFalseWhenRemindersOff() {
        val m = SettingsViewModel(FakeSettingsRepository(false), FakeReminderScheduler())
        assertFalse(m.shouldRequestNotificationPermission())
    }

    @Test
    fun permissionDeniedDisablesRemindersAndSyncs() {
        vm.onNotificationPermissionResult(false)
        assertFalse(vm.remindersEnabled.value)
        assertEquals(listOf(false), scheduler.syncCalls)
        assertTrue(vm.notificationPermissionAsked)
    }

    @Test
    fun permissionGrantedEnablesRemindersAndSyncs() {
        val r = FakeSettingsRepository(false)
        val sch = FakeReminderScheduler()
        val m = SettingsViewModel(r, sch)
        m.onNotificationPermissionResult(true)
        assertTrue(m.remindersEnabled.value)
        assertEquals(listOf(true), sch.syncCalls)
        assertTrue(m.notificationPermissionAsked)
    }
}
