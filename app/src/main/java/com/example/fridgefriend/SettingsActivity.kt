package com.example.fridgefriend

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.example.fridgefriend.data.account.UserSessionStore
import com.example.fridgefriend.data.settings.AppSettingsStore
import com.example.fridgefriend.data.settings.WorkManagerExpiryReminderScheduler
import com.example.fridgefriend.domain.settings.ThemeChoice
import com.example.fridgefriend.domain.settings.ReminderSettingsCoordinator
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsActivity : AppCompatActivity() {
    private lateinit var settingsStore: AppSettingsStore
    private lateinit var reminderCoordinator: ReminderSettingsCoordinator
    private lateinit var remindersSwitch: SwitchMaterial
    private var pendingReminderEnable = false
    private var updatingReminderSwitch = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!pendingReminderEnable) return@registerForActivityResult
            pendingReminderEnable = false
            if (granted) {
                enableReminders()
            } else {
                setReminderSwitchChecked(false)
                Toast.makeText(this, R.string.reminders_permission_denied, Toast.LENGTH_LONG)
                    .show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        settingsStore = AppSettingsStore(this)
        reminderCoordinator = ReminderSettingsCoordinator(
            settingsStore,
            WorkManagerExpiryReminderScheduler(this)
        )

        findViewById<androidx.appcompat.widget.Toolbar>(R.id.settingsToolbar).apply {
            title = getString(R.string.settings_title)
            setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
            setNavigationContentDescription(R.string.back)
            setNavigationOnClickListener { finish() }
        }

        val currentSettings = settingsStore.read()
        val themeGroup = findViewById<RadioGroup>(R.id.themeOptions)
        themeGroup.check(themeRadioId(currentSettings.theme))
        themeGroup.setOnCheckedChangeListener { _, checkedId ->
            val selectedTheme = themeChoiceFor(checkedId) ?: return@setOnCheckedChangeListener
            settingsStore.setTheme(selectedTheme)
            AppCompatDelegate.setDefaultNightMode(ThemeModeMapper.toAppCompatMode(selectedTheme))
        }

        remindersSwitch = findViewById(R.id.switchExpiryReminders)
        remindersSwitch.isChecked = currentSettings.expiryRemindersEnabled
        remindersSwitch.setOnCheckedChangeListener { _, enabled ->
            if (updatingReminderSwitch) return@setOnCheckedChangeListener
            if (enabled) requestPermissionThenEnable() else disableReminders()
        }

        findViewById<android.view.View>(R.id.btnSettingsSignOut).setOnClickListener {
            UserSessionStore(this).clear()
            finishAffinity()
            startActivity(Intent(this, MainActivity::class.java))
        }
    }

    private fun requestPermissionThenEnable() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasNotificationPermission()) {
            enableReminders()
            return
        }

        setReminderSwitchChecked(false)
        pendingReminderEnable = true
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun enableReminders() {
        reminderCoordinator.setEnabled(
            enabled = true,
            notificationPermissionGranted = true
        )
        setReminderSwitchChecked(true)
        Toast.makeText(this, R.string.reminders_enabled, Toast.LENGTH_SHORT).show()
    }

    private fun disableReminders() {
        reminderCoordinator.setEnabled(
            enabled = false,
            notificationPermissionGranted = hasNotificationPermission()
        )
        Toast.makeText(this, R.string.reminders_disabled, Toast.LENGTH_SHORT).show()
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    private fun setReminderSwitchChecked(checked: Boolean) {
        updatingReminderSwitch = true
        remindersSwitch.isChecked = checked
        updatingReminderSwitch = false
    }

    private fun themeRadioId(theme: ThemeChoice): Int =
        when (theme) {
            ThemeChoice.SYSTEM -> R.id.radioThemeSystem
            ThemeChoice.LIGHT -> R.id.radioThemeLight
            ThemeChoice.DARK -> R.id.radioThemeDark
        }

    private fun themeChoiceFor(id: Int) = when (id) {
        R.id.radioThemeSystem -> ThemeChoice.SYSTEM
        R.id.radioThemeLight -> ThemeChoice.LIGHT
        R.id.radioThemeDark -> ThemeChoice.DARK
        else -> null
    }
}
