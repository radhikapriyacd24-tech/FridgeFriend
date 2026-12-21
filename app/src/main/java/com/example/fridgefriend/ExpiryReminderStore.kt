package com.example.fridgefriend

import android.content.Context
import androidx.core.content.edit

class ExpiryReminderStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        context.getString(R.string.expiry_reminders_store_name),
        Context.MODE_PRIVATE
    )

    fun wasSent(foodId: Int, expiryDate: String): Boolean =
        preferences.getBoolean(key(foodId, expiryDate), false)

    fun markSent(foodId: Int, expiryDate: String) {
        preferences.edit(commit = true) { putBoolean(key(foodId, expiryDate), true) }
    }

    private fun key(foodId: Int, expiryDate: String) = "$foodId:$expiryDate"
}
