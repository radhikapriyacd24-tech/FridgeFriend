package com.example.fridgefriend.data.food

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "food_items")
data class FoodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val foodName: String,
    val quantity: String,
    val category: String,
    val expiryDate: String,
    @ColumnInfo(defaultValue = "''") val ownerEmail: String = ""
)
