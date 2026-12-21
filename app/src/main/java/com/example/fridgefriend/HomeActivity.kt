package com.example.fridgefriend

import com.example.fridgefriend.data.account.UserSessionStore
import com.example.fridgefriend.data.food.FoodDatabase
import com.example.fridgefriend.data.food.FoodEntity
import com.example.fridgefriend.domain.expiry.ExpiryDateParser
import com.example.fridgefriend.domain.expiry.ExpiryStatus
import com.example.fridgefriend.domain.expiry.ExpiryStatusClassifier
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeActivity : AppCompatActivity() {
    companion object {
        private const val TAG = "FridgeFriend"
    }


    private lateinit var totalFood: TextView
    private lateinit var expiringSoon: TextView
    private lateinit var expiredItems: TextView
    private lateinit var emptyFood: TextView
    private lateinit var foodListContainer: LinearLayout
    private var activeEmail: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        activeEmail = UserSessionStore(this).activeEmail()
        if (activeEmail == null) {
            Toast.makeText(this, R.string.login_required, Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        // Connect XML views
        totalFood = findViewById(R.id.txtTotalFood)
        expiringSoon = findViewById(R.id.txtExpiringSoon)
        expiredItems = findViewById(R.id.txtExpiredItems)
        emptyFood = findViewById(R.id.txtEmptyFood)
        foodListContainer = findViewById(R.id.foodListContainer)

        val addFood = findViewById<Button>(R.id.btnAddFood)

        // Open Add Food screen
        addFood.setOnClickListener {
            startActivity(
                Intent(this, AddFoodActivity::class.java)
            )
        }

        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadFoodItems()
    }

    // Load food items from Room database
    private fun loadFoodItems() {

        lifecycleScope.launch {

            try {
                val database =
                    FoodDatabase.getDatabase(this@HomeActivity)

                val accountEmail = activeEmail ?: return@launch
                val foodItems = withContext(Dispatchers.IO) {
                    database.foodDao().claimUnownedFood(accountEmail)
                    database.foodDao().getFoodForAccount(accountEmail)
                }

                displayFoodItems(foodItems)

            } catch (e: Exception) {
                Log.e(TAG, "Unable to load the food inventory", e)
                Toast.makeText(
                    this@HomeActivity,
                    R.string.food_load_failed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Display food items and expiry status
    private fun displayFoodItems(foodItems: List<FoodEntity>) {

        foodListContainer.removeAllViews()

        var expiringCount = 0
        var expiredCount = 0

        for (food in foodItems) {

            // Food card
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 20, 24, 20)
                setBackgroundColor(getColor(R.color.card_surface))
            }

            // Food details
            val foodDetails = TextView(this).apply {

                text = getString(R.string.food_card_details, food.foodName, food.quantity, food.category, food.expiryDate)

                textSize = 15f
                setTextColor(getColor(R.color.app_text_primary))
            }

            card.addView(foodDetails)

            // Expiry status
            val statusText = TextView(this)

            when (ExpiryStatusClassifier.classify(food.expiryDate)) {
                ExpiryStatus.EXPIRED -> {
                    statusText.setText(R.string.status_expired)
                    statusText.setTextColor(getColor(R.color.status_danger))
                    expiredCount++
                }
                ExpiryStatus.EXPIRING_SOON -> {
                    statusText.setText(R.string.status_expiring)
                    statusText.setTextColor(getColor(R.color.status_warning))
                    expiringCount++
                }
                ExpiryStatus.WITHIN_EXPIRY_DATE -> {
                    statusText.setText(R.string.status_within_expiry_date)
                    statusText.setTextColor(getColor(R.color.status_success))
                }
                ExpiryStatus.INVALID_DATE -> {
                    statusText.setText(R.string.status_invalid_date)
                    statusText.setTextColor(getColor(R.color.status_neutral))
                }
            }

            statusText.textSize = 14f
            statusText.setPadding(0, 8, 0, 8)

            card.addView(statusText)

            // Edit and Delete buttons
            val buttonLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val editButton = Button(this).apply {
                text = getString(R.string.edit_food)
            }

            val deleteButton = Button(this).apply {
                text = getString(R.string.delete_food)
            }

            val editParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(4, 4, 4, 4)
            }

            val deleteParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(4, 4, 4, 4)
            }

            buttonLayout.addView(editButton, editParams)
            buttonLayout.addView(deleteButton, deleteParams)

            card.addView(buttonLayout)

            // Edit food
            editButton.setOnClickListener {
                showEditDialog(food)
            }

            // Delete food
            deleteButton.setOnClickListener {

                AlertDialog.Builder(this)
                    .setTitle(R.string.delete_food_title)
                    .setMessage(
                        getString(R.string.delete_food_message, food.foodName)
                    )
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete_food) { _, _ ->

                        deleteButton.isEnabled = false

                        lifecycleScope.launch {

                            try {

                                val database =
                                    FoodDatabase.getDatabase(
                                        this@HomeActivity
                                    )

                                withContext(Dispatchers.IO) {
                                    activeEmail?.let { database.foodDao().deleteFoodForAccount(food.id, it) }
                                }

                                Toast.makeText(
                                    this@HomeActivity,
                                    R.string.food_deleted,
                                    Toast.LENGTH_SHORT
                                ).show()

                                loadFoodItems()

                            } catch (e: Exception) {
                                Log.e(TAG, "Unable to delete food item ${food.id}", e)
                                deleteButton.isEnabled = true

                                Toast.makeText(
                                    this@HomeActivity,
                                    R.string.food_delete_failed,
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                    .show()
            }

            // Add card to screen
            val cardParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 12, 0, 12)
            }

            foodListContainer.addView(card, cardParams)
        }

        // Update dashboard counts
        totalFood.text = getString(R.string.food_count, foodItems.size)
        expiringSoon.text = getString(R.string.expiring_count, expiringCount)
        expiredItems.text = getString(R.string.expired_count, expiredCount)

        emptyFood.visibility =
            if (foodItems.isEmpty()) View.VISIBLE else View.GONE
    }

    // Edit food details
    private fun showEditDialog(food: FoodEntity) {

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 10, 30, 10)
        }

        val foodName = EditText(this).apply {
            hint = getString(R.string.food_name_hint)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
            setText(food.foodName)
        }

        val quantity = EditText(this).apply {
            hint = getString(R.string.quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
            setText(food.quantity)
        }

        val category = EditText(this).apply {
            hint = getString(R.string.category_hint)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
            setText(food.category)
        }

        val expiry = EditText(this).apply {
            hint = getString(R.string.edit_expiry_hint)
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
            setText(food.expiryDate)
        }

        layout.addView(foodName)
        layout.addView(quantity)
        layout.addView(category)
        layout.addView(expiry)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.edit_food_title)
            .setView(layout)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val updatedName =
                        foodName.text.toString().trim()

                    val updatedQuantity =
                        quantity.text.toString().trim()

                    val updatedCategory =
                        category.text.toString().trim()

                    val updatedExpiry =
                        expiry.text.toString().trim()

                    // Validate expiry date
                    val validDate = ExpiryDateParser.parse(updatedExpiry) != null

                    if (
                        updatedName.isEmpty() ||
                        updatedQuantity.isEmpty() ||
                        updatedCategory.isEmpty() ||
                        !validDate
                    ) {

                        Toast.makeText(
                            this,
                            getString(R.string.edit_food_validation),
                            Toast.LENGTH_LONG
                        ).show()

                        return@setOnClickListener
                    }

                    val updatedFood = food.copy(
                        foodName = updatedName,
                        quantity = updatedQuantity,
                        category = updatedCategory,
                        expiryDate = updatedExpiry
                    )

                    lifecycleScope.launch {

                        try {

                            val database =
                                FoodDatabase.getDatabase(
                                    this@HomeActivity
                                )

                            withContext(Dispatchers.IO) {
                                activeEmail?.let {
                                    database.foodDao().updateFoodForAccount(
                                        foodId = updatedFood.id,
                                        ownerEmail = it,
                                        foodName = updatedFood.foodName,
                                        quantity = updatedFood.quantity,
                                        category = updatedFood.category,
                                        expiryDate = updatedFood.expiryDate
                                    )
                                }
                            }

                            Toast.makeText(
                                this@HomeActivity,
                                R.string.food_updated,
                                Toast.LENGTH_SHORT
                            ).show()

                            dialog.dismiss()
                            loadFoodItems()

                        } catch (e: Exception) {
                            Log.e(TAG, "Unable to update food item ${food.id}", e)
                            Toast.makeText(
                                this@HomeActivity,
                                R.string.food_update_failed,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
        }

        dialog.show()
    }
}
