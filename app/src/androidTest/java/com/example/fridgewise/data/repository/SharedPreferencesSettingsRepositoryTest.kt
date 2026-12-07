package com.example.fridgewise.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSettingsRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun clearPrefs() {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before
    fun setUp() = clearPrefs()

    @After
    fun tearDown() = clearPrefs()

    @Test
    fun defaults_remindersEnabledTrue_permissionNotAsked() {
        val repo = SharedPreferencesSettingsRepository(context)

        assertTrue(repo.remindersEnabled.value)
        assertFalse(repo.notificationPermissionAsked)
    }

    @Test
    fun setRemindersEnabledFalse_updatesFlowAndPersistsAcrossInstances() {
        val repo = SharedPreferencesSettingsRepository(context)

        repo.setRemindersEnabled(false)

        assertFalse(repo.remindersEnabled.value)
        assertFalse(SharedPreferencesSettingsRepository(context).remindersEnabled.value)
    }

    @Test
    fun reEnablingReminders_persistsTrue() {
        SharedPreferencesSettingsRepository(context).setRemindersEnabled(false)
        SharedPreferencesSettingsRepository(context).setRemindersEnabled(true)

        assertTrue(SharedPreferencesSettingsRepository(context).remindersEnabled.value)
    }

    @Test
    fun notificationPermissionAsked_persistsAcrossInstances() {
        SharedPreferencesSettingsRepository(context).notificationPermissionAsked = true

        assertTrue(SharedPreferencesSettingsRepository(context).notificationPermissionAsked)
    }

    private companion object {
        const val PREFS_NAME = "fridgewise_settings"
    }
}
