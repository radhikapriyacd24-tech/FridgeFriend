package com.example.fridgefriend

import com.example.fridgefriend.data.account.LocalAccountStore
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

class SignUpActivity : AppCompatActivity() {
    private companion object {
        const val TAG = "FridgeFriend"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        val name = findViewById<EditText>(R.id.etName)
        val email = findViewById<EditText>(R.id.etSignEmail)
        val password = findViewById<EditText>(R.id.etSignPassword)
        val confirm = findViewById<EditText>(R.id.etConfirmPassword)
        val register = findViewById<Button>(R.id.btnRegister)

        register.setOnClickListener {

            val n = name.text.toString().trim()
            val e = email.text.toString().trim()
            val p = password.text.toString()
            val cp = confirm.text.toString()

            when {
                n.isEmpty() || e.isEmpty() ||
                        p.isEmpty() || cp.isEmpty() -> {
                    Toast.makeText(
                        this, getString(R.string.please_fill_all_fields),
                        Toast.LENGTH_SHORT
                    ).show()
                }

                !android.util.Patterns.EMAIL_ADDRESS
                    .matcher(e).matches() -> {
                    Toast.makeText(
                        this, getString(R.string.enter_valid_email),
                        Toast.LENGTH_SHORT
                    ).show()
                }

                p.length < 6 -> {
                    Toast.makeText(
                        this, getString(R.string.password_minimum),
                        Toast.LENGTH_SHORT
                    ).show()
                }

                p != cp -> {
                    Toast.makeText(
                        this, getString(R.string.passwords_mismatch),
                        Toast.LENGTH_SHORT
                    ).show()
                }

                else -> registerAccount(n, e, p, register)
            }
        }
    }

    private fun registerAccount(name: String, email: String, password: String, register: Button) {
        register.isEnabled = false
        lifecycleScope.launch {
            val created = try {
                withContext(Dispatchers.IO) {
                    LocalAccountStore(this@SignUpActivity).register(email, password, name)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Account registration failed", e)
                null
            }
            register.isEnabled = true
            when (created) {
                true -> {
                    Toast.makeText(this@SignUpActivity, R.string.registration_success, Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this@SignUpActivity, LoginActivity::class.java))
                    finish()
                }
                false -> Toast.makeText(this@SignUpActivity, R.string.account_exists, Toast.LENGTH_LONG).show()
                null -> Toast.makeText(
                    this@SignUpActivity,
                    R.string.registration_unavailable,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
