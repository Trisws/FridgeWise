package com.example.fridgewise.data.repository

import com.example.fridgewise.data.dao.FoodItemDao
import com.example.fridgewise.data.entity.toEntity
import com.example.fridgewise.data.entity.toModel
import com.example.fridgewise.data.model.FoodItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomFoodRepository(private val dao: FoodItemDao) : FoodRepository {
    override fun observeAll(): Flow<List<FoodItem>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }

    override fun observeById(id: Long): Flow<FoodItem?> = dao.observeById(id).map { it?.toModel() }

    override suspend fun getAll(): List<FoodItem> = dao.getAll().map { it.toModel() }

    override suspend fun getById(id: Long): FoodItem? = dao.getById(id)?.toModel()

    override suspend fun add(item: FoodItem): Long = dao.insert(item.toEntity())

    override suspend fun update(item: FoodItem) = dao.update(item.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun restore(item: FoodItem) {
        dao.insert(item.toEntity())
    }
}
