package com.example.fridgewise.testutil

import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.repository.FoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [FoodRepository] mirroring the Room DAO ordering: expiryDate ASC, then name ASC. */
class FakeFoodRepository(initial: List<FoodItem> = emptyList()) : FoodRepository {
    private var nextId = 1L
    private val items = MutableStateFlow<List<FoodItem>>(emptyList())

    init {
        initial.forEach { seed(it) }
    }

    /** Current snapshot (sorted), for assertions. */
    val snapshot: List<FoodItem> get() = items.value

    private fun seed(item: FoodItem): Long {
        val id = if (item.id != 0L) item.id else nextId
        nextId = maxOf(nextId, id + 1)
        items.value = sorted(items.value + item.copy(id = id))
        return id
    }

    private fun sorted(list: List<FoodItem>) =
        list.sortedWith(compareBy<FoodItem>({ it.expiryDate }, { it.name }))

    override fun observeAll(): Flow<List<FoodItem>> = items

    override fun observeById(id: Long): Flow<FoodItem?> = items.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getAll(): List<FoodItem> = items.value

    override suspend fun getById(id: Long): FoodItem? = items.value.firstOrNull { it.id == id }

    override suspend fun add(item: FoodItem): Long = seed(item.copy(id = 0))

    override suspend fun update(item: FoodItem) {
        items.value = sorted(items.value.map { if (it.id == item.id) item else it })
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun restore(item: FoodItem) {
        items.value = sorted(items.value.filterNot { it.id == item.id } + item)
        nextId = maxOf(nextId, item.id + 1)
    }
}
