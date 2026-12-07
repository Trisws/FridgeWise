package com.example.fridgewise.data.model

import java.time.LocalDate

/** Domain model of one food item in the fridge or freezer. */
data class FoodItem(
    val id: Long = 0,
    val name: String,
    val quantity: Double,
    val unit: FoodUnit,
    val purchaseDate: LocalDate,
    val expiryDate: LocalDate,
    val storage: StorageLocation,
    val priceVnd: Long?,
    val createdAt: Long,
)
