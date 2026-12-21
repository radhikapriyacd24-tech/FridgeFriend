package com.example.fridgefriend

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fridgefriend.data.settings.AppSettingsStore
import com.example.fridgefriend.domain.settings.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppSettingsStoreTest {
    @Test
    fun themeAndReminderChoiceSurviveAStoreRecreation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val firstStore = AppSettingsStore(context)

        firstStore.setTheme(ThemeChoice.DARK)
        firstStore.setExpiryRemindersEnabled(true)

        val restored = AppSettingsStore(context).read()

        assertEquals(ThemeChoice.DARK, restored.theme)
        assertEquals(true, restored.expiryRemindersEnabled)

        firstStore.setTheme(ThemeChoice.SYSTEM)
        firstStore.setExpiryRemindersEnabled(false)
    }
}
