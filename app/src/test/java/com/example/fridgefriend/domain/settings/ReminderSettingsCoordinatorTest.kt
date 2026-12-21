package com.example.fridgefriend.domain.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSettingsCoordinatorTest {
    private val repository = FakeSettingsRepository()
    private val scheduler = FakeExpiryReminderScheduler()
    private val coordinator = ReminderSettingsCoordinator(repository, scheduler)

    @Test
    fun enablingWithoutNotificationPermissionDoesNotPersistOrSchedule() {
        val result = coordinator.setEnabled(true, notificationPermissionGranted = false)

        assertEquals(ReminderToggleResult.PERMISSION_REQUIRED, result)
        assertFalse(repository.settings.expiryRemindersEnabled)
        assertEquals(0, scheduler.scheduleCount)
        assertEquals(0, scheduler.cancelCount)
    }

    @Test
    fun enablingAfterPermissionPersistsAndSchedulesExactlyOnce() {
        val result = coordinator.setEnabled(true, notificationPermissionGranted = true)

        assertEquals(ReminderToggleResult.ENABLED, result)
        assertTrue(repository.settings.expiryRemindersEnabled)
        assertEquals(1, scheduler.scheduleCount)
        assertEquals(0, scheduler.cancelCount)
    }

    @Test
    fun disablingPersistsOffAndCancelsExistingWork() {
        repository.settings = AppSettings(expiryRemindersEnabled = true)

        val result = coordinator.setEnabled(false, notificationPermissionGranted = false)

        assertEquals(ReminderToggleResult.DISABLED, result)
        assertFalse(repository.settings.expiryRemindersEnabled)
        assertEquals(0, scheduler.scheduleCount)
        assertEquals(1, scheduler.cancelCount)
    }

    @Test
    fun themeChoiceIsPreservedWhenReminderPreferenceChanges() {
        repository.settings = AppSettings(theme = ThemeChoice.DARK)

        coordinator.setEnabled(true, notificationPermissionGranted = true)

        assertEquals(ThemeChoice.DARK, repository.settings.theme)
    }

    private class FakeSettingsRepository : SettingsRepository {
        var settings = AppSettings()

        override fun read(): AppSettings = settings

        override fun setTheme(theme: ThemeChoice) {
            settings = settings.copy(theme = theme)
        }

        override fun setExpiryRemindersEnabled(enabled: Boolean) {
            settings = settings.copy(expiryRemindersEnabled = enabled)
        }
    }

    private class FakeExpiryReminderScheduler : ExpiryReminderScheduler {
        var scheduleCount = 0
        var cancelCount = 0

        override fun schedule() {
            scheduleCount++
        }

        override fun cancel() {
            cancelCount++
        }
    }
}
