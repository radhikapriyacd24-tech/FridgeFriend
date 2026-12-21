package com.example.fridgefriend

import androidx.appcompat.app.AppCompatDelegate
import com.example.fridgefriend.domain.settings.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeMapperTest {
    @Test
    fun systemThemeFollowsDeviceSetting() {
        assertEquals(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            ThemeModeMapper.toAppCompatMode(ThemeChoice.SYSTEM)
        )
    }

    @Test
    fun lightAndDarkThemesMapToExplicitModes() {
        assertEquals(
            AppCompatDelegate.MODE_NIGHT_NO,
            ThemeModeMapper.toAppCompatMode(ThemeChoice.LIGHT)
        )
        assertEquals(
            AppCompatDelegate.MODE_NIGHT_YES,
            ThemeModeMapper.toAppCompatMode(ThemeChoice.DARK)
        )
    }
}
