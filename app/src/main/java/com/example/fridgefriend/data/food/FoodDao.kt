package com.example.fridgefriend.data.food

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface FoodDao {

    @Insert
    suspend fun insertFood(food: FoodEntity)

    @Query("SELECT * FROM food_items")
    suspend fun getAllFood(): List<FoodEntity>

    @Query("SELECT * FROM food_items WHERE ownerEmail = :ownerEmail")
    suspend fun getFoodForAccount(ownerEmail: String): List<FoodEntity>

    @Query("UPDATE food_items SET ownerEmail = :ownerEmail WHERE ownerEmail = ''")
    suspend fun claimUnownedFood(ownerEmail: String)

    @Delete
    suspend fun deleteFood(food: FoodEntity)

    @Query("DELETE FROM food_items WHERE id = :foodId AND ownerEmail = :ownerEmail")
    suspend fun deleteFoodForAccount(foodId: Int, ownerEmail: String)

    @Query("""
        UPDATE food_items
        SET foodName = :foodName, quantity = :quantity, category = :category, expiryDate = :expiryDate
        WHERE id = :foodId AND ownerEmail = :ownerEmail
    """)
    suspend fun updateFoodForAccount(
        foodId: Int,
        ownerEmail: String,
        foodName: String,
        quantity: String,
        category: String,
        expiryDate: String
    )
}
