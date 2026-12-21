package com.example.fridgefriend.data.account

import com.example.fridgefriend.R
import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Local-only account storage for this offline app. Passwords are salted and stretched before storage. */
class LocalAccountStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(context.getString(R.string.account_store_name), Context.MODE_PRIVATE)

    fun register(email: String, password: String, fullName: String): Boolean {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)
        val accountKey = accountKey(normalizedEmail)
        if (preferences.contains("$accountKey.hash")) return false

        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val hash = derive(password, salt)
        preferences.edit(commit = true) {
            putString("$accountKey.email", normalizedEmail)
            putString("$accountKey.name", fullName.trim())
            putString("$accountKey.salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            putString("$accountKey.hash", Base64.encodeToString(hash, Base64.NO_WRAP))
        }
        return true
    }

    fun authenticate(email: String, password: String): Boolean {
        val key = accountKey(email.trim().lowercase(Locale.ROOT))
        val salt = preferences.getString("$key.salt", null)?.let {
            Base64.decode(it, Base64.NO_WRAP)
        } ?: return false
        val expected = preferences.getString("$key.hash", null)?.let {
            Base64.decode(it, Base64.NO_WRAP)
        } ?: return false
        return MessageDigest.isEqual(expected, derive(password, salt))
    }

    private fun accountKey(email: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(email.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private companion object {
        const val SALT_BYTES = 16
        const val ITERATIONS = 120_000
        const val KEY_BITS = 256
    }
}
