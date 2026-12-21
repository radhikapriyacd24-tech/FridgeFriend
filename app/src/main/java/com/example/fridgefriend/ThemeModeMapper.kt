package com.example.fridgefriend

import androidx.appcompat.app.AppCompatDelegate
import com.example.fridgefriend.domain.settings.ThemeChoice

object ThemeModeMapper {
    fun toAppCompatMode(choice: ThemeChoice): Int = when (choice) {
        ThemeChoice.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        ThemeChoice.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        ThemeChoice.DARK -> AppCompatDelegate.MODE_NIGHT_YES
    }
}
