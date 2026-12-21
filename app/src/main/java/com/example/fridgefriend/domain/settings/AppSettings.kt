package com.example.fridgefriend.domain.settings

enum class ThemeChoice {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val expiryRemindersEnabled: Boolean = false
)

interface SettingsRepository {
    fun read(): AppSettings
    fun setTheme(theme: ThemeChoice)
    fun setExpiryRemindersEnabled(enabled: Boolean)
}

interface ExpiryReminderScheduler {
    fun schedule()
    fun cancel()
}

enum class ReminderToggleResult {
    ENABLED,
    DISABLED,
    PERMISSION_REQUIRED
}

/** Applies the persisted reminder preference and its unique periodic-work side effect. */
class ReminderSettingsCoordinator(
    private val repository: SettingsRepository,
    private val scheduler: ExpiryReminderScheduler
) {
    fun setEnabled(enabled: Boolean, notificationPermissionGranted: Boolean): ReminderToggleResult {
        if (enabled && !notificationPermissionGranted) {
            return ReminderToggleResult.PERMISSION_REQUIRED
        }

        repository.setExpiryRemindersEnabled(enabled)
        if (enabled) {
            scheduler.schedule()
            return ReminderToggleResult.ENABLED
        }

        scheduler.cancel()
        return ReminderToggleResult.DISABLED
    }
}
