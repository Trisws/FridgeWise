package com.example.fridgewise.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import java.time.LocalDate

@Entity(tableName = "food_items", indices = [Index("expiryDate")])
data class FoodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: Double,
    val unit: FoodUnit,
    val purchaseDate: LocalDate,
    val expiryDate: LocalDate,
    val storage: StorageLocation,
    val priceVnd: Long?,
    val createdAt: Long,
)

fun FoodItemEntity.toModel(): FoodItem = FoodItem(
    id = id,
    name = name,
    quantity = quantity,
    unit = unit,
    purchaseDate = purchaseDate,
    expiryDate = expiryDate,
    storage = storage,
    priceVnd = priceVnd,
    createdAt = createdAt,
)

fun FoodItem.toEntity(): FoodItemEntity = FoodItemEntity(
    id = id,
    name = name,
    quantity = quantity,
    unit = unit,
    purchaseDate = purchaseDate,
    expiryDate = expiryDate,
    storage = storage,
    priceVnd = priceVnd,
    createdAt = createdAt,
)
