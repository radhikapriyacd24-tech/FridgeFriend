package com.example.fridgefriend

import com.example.fridgefriend.data.account.LocalAccountStore
import com.example.fridgefriend.data.account.UserSessionStore
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

class LoginActivity : AppCompatActivity() {
    private companion object {
        const val TAG = "FridgeFriend"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val email = findViewById<EditText>(R.id.etEmail)
        val password = findViewById<EditText>(R.id.etPassword)
        val login = findViewById<Button>(R.id.btnLogin)
        val signup = findViewById<TextView>(R.id.tvSignUp)

        login.setOnClickListener {

            val userEmail = email.text.toString().trim()
            val userPassword = password.text.toString()

            if (userEmail.isEmpty() || userPassword.isEmpty()) {
                Toast.makeText(
                    this,
                    getString(R.string.enter_all_details),
                    Toast.LENGTH_SHORT
                ).show()

            } else authenticate(userEmail, userPassword, login)
        }

        signup.setOnClickListener {
            startActivity(
                Intent(this, SignUpActivity::class.java)
            )
        }
    }

    private fun authenticate(email: String, password: String, login: Button) {
        login.isEnabled = false
        lifecycleScope.launch {
            val authenticated = try {
                withContext(Dispatchers.IO) {
                    LocalAccountStore(this@LoginActivity).authenticate(email, password)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Account verification failed", e)
                null
            }
            login.isEnabled = true
            when (authenticated) {
                true -> {
                    UserSessionStore(this@LoginActivity).activate(email)
                    startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                }
                false -> Toast.makeText(
                    this@LoginActivity,
                    R.string.invalid_credentials,
                    Toast.LENGTH_LONG
                ).show()
                null -> Toast.makeText(
                    this@LoginActivity,
                    R.string.account_unavailable,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
