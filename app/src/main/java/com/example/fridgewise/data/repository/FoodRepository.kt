package com.example.fridgewise.data.repository

import com.example.fridgewise.data.model.FoodItem
import kotlinx.coroutines.flow.Flow

/** Single source of truth for food items. */
interface FoodRepository {
    /** All items, sorted by expiry date ascending, then name. */
    fun observeAll(): Flow<List<FoodItem>>
    fun observeById(id: Long): Flow<FoodItem?>
    suspend fun getAll(): List<FoodItem>
    suspend fun getById(id: Long): FoodItem?
    suspend fun add(item: FoodItem): Long
    suspend fun update(item: FoodItem)
    suspend fun delete(id: Long)

    /** Re-inserts a previously deleted item, keeping its id (undo). */
    suspend fun restore(item: FoodItem)
}
