package com.example.fridgefriend

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.fridgefriend.data.settings.AppSettingsStore

class FridgeFriendApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val selectedTheme = AppSettingsStore(this).read().theme
        AppCompatDelegate.setDefaultNightMode(ThemeModeMapper.toAppCompatMode(selectedTheme))
    }
}
