package com.example.fridgefriend

import com.example.fridgefriend.data.account.UserSessionStore
import com.example.fridgefriend.data.food.FoodDatabase
import com.example.fridgefriend.data.food.FoodEntity
import com.example.fridgefriend.domain.expiry.ExpiryDateParser
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddFoodActivity : AppCompatActivity() {
    private companion object {
        const val TAG = "FridgeFriend"
    }

    private var ownerEmail: String? = null

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val foodName = result.data?.getStringExtra(CameraActivity.EXTRA_DETECTED_FOOD)
        if (result.resultCode == RESULT_OK && !foodName.isNullOrBlank()) {
            findViewById<EditText>(R.id.etFoodName).setText(foodName)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ownerEmail = UserSessionStore(this).activeEmail()
        if (ownerEmail == null) {
            Toast.makeText(this, R.string.login_required, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(R.layout.activity_add_food)

        // Connect XML elements
        val food = findViewById<EditText>(R.id.etFoodName)
        val quantity = findViewById<EditText>(R.id.etQuantity)
        val category = findViewById<EditText>(R.id.etCategory)
        val expiry = findViewById<EditText>(R.id.etExpiry)

        val save = findViewById<Button>(R.id.btnSaveFood)
        val scanFood = findViewById<Button>(R.id.btnScanFood)

        // Open Camera Activity
        scanFood.setOnClickListener {
            val intent = Intent(this, CameraActivity::class.java)
            cameraLauncher.launch(intent)
        }

        // Save food in Room Database
        save.setOnClickListener {

            val foodName = food.text.toString().trim()
            val foodQuantity = quantity.text.toString().trim()
            val foodCategory = category.text.toString().trim()
            val foodExpiry = expiry.text.toString().trim()

            // Validate input fields
            if (foodName.isEmpty() ||
                foodQuantity.isEmpty() ||
                foodCategory.isEmpty() ||
                foodExpiry.isEmpty()
            ) {
                Toast.makeText(
                    this,
                    getString(R.string.please_fill_all_fields),
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            if (ExpiryDateParser.parse(foodExpiry) == null) {
                expiry.error = getString(R.string.invalid_expiry_date)
                return@setOnClickListener
            }

            // Create food object
            val newFood = FoodEntity(
                foodName = foodName,
                quantity = foodQuantity,
                category = foodCategory,
                expiryDate = foodExpiry,
                ownerEmail = ownerEmail!!
            )

            // Get database instance
            val database = FoodDatabase.getDatabase(this)

            // Insert food into database
            save.isEnabled = false

            lifecycleScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        database.foodDao().insertFood(newFood)
                    }

                    Toast.makeText(
                        this@AddFoodActivity,
                        R.string.food_saved,
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()

                } catch (e: Exception) {
                    Log.e(TAG, "Unable to save food item", e)
                    Toast.makeText(
                        this@AddFoodActivity,
                        R.string.food_save_failed,
                        Toast.LENGTH_LONG
                    ).show()

                } finally {
                    save.isEnabled = true
                }
            }
        }
    }
}
