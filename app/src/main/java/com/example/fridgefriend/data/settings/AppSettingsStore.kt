package com.example.fridgefriend.data.settings

import android.content.Context
import androidx.core.content.edit
import com.example.fridgefriend.domain.settings.AppSettings
import com.example.fridgefriend.domain.settings.SettingsRepository
import com.example.fridgefriend.domain.settings.ThemeChoice

class AppSettingsStore(context: Context) : SettingsRepository {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun read(): AppSettings {
        val theme = preferences.getString(KEY_THEME, null)
            ?.let { stored -> runCatching { ThemeChoice.valueOf(stored) }.getOrNull() }
            ?: ThemeChoice.SYSTEM
        val remindersEnabled = preferences.getBoolean(KEY_EXPIRY_REMINDERS_ENABLED, false)
        return AppSettings(theme, remindersEnabled)
    }

    override fun setTheme(theme: ThemeChoice) {
        preferences.edit(commit = true) { putString(KEY_THEME, theme.name) }
    }

    override fun setExpiryRemindersEnabled(enabled: Boolean) {
        preferences.edit(commit = true) {
            putBoolean(KEY_EXPIRY_REMINDERS_ENABLED, enabled)
        }
    }

    private companion object {
        const val PREFS_NAME = "app_settings"
        const val KEY_THEME = "theme_choice"
        const val KEY_EXPIRY_REMINDERS_ENABLED = "expiry_reminders_enabled"
    }
}
