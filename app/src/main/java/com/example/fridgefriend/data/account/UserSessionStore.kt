package com.example.fridgefriend.data.account

import com.example.fridgefriend.R
import android.content.Context
import androidx.core.content.edit
import java.util.Locale

/** Stores the currently selected local profile; this is not a cloud authentication token. */
class UserSessionStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        context.getString(R.string.user_session_store_name),
        Context.MODE_PRIVATE
    )

    fun activeEmail(): String? = preferences.getString(KEY_ACTIVE_EMAIL, null)

    fun activate(email: String) {
        preferences.edit(commit = true) {
            putString(KEY_ACTIVE_EMAIL, email.trim().lowercase(Locale.ROOT))
        }
    }

    fun clear() {
        preferences.edit(commit = true) { remove(KEY_ACTIVE_EMAIL) }
    }

    private companion object {
        const val KEY_ACTIVE_EMAIL = "active_email"
    }
}
