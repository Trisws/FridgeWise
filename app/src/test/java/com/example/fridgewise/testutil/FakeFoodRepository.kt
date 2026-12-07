package com.example.fridgewise.testutil

import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.repository.FoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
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

    /** Test helper: synchronously adds an item (keeps its id if non-zero). */
    fun seedItem(item: FoodItem): Long = seed(item)

    private fun sorted(list: List<FoodItem>) =
        list.sortedWith(compareBy<FoodItem>({ it.expiryDate }, { it.name }))

    /** When true, the next observeAll() collection throws once, then the flag resets. */
    var failObserve = false

    /** When true, delete() throws. */
    var failDelete = false

    /** When set, add() suspends until completed before inserting. */
    var addGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    /** When true, add() throws. */
    var failAdd = false

    /** When true, restore() throws. */
    var failRestore = false

    override fun observeAll(): Flow<List<FoodItem>> = flow {
        if (failObserve) {
            failObserve = false
            throw IllegalStateException("observeAll failed")
        }
        emitAll(items)
    }

    /** When true, observeById() collection throws. */
    var failObserveById = false

    override fun observeById(id: Long): Flow<FoodItem?> = flow {
        if (failObserveById) throw IllegalStateException("observeById failed")
        emitAll(items.map { list -> list.firstOrNull { it.id == id } })
    }

    /** When set, getAll() throws this. */
    var failGetAll: Throwable? = null

    override suspend fun getAll(): List<FoodItem> {
        failGetAll?.let { throw it }
        return items.value
    }

    /** When true, getById() throws. */
    var failGetById = false

    /** When set, getById() suspends until completed. */
    var getByIdGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    /** When set, delete() suspends until completed. */
    var deleteGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    /** Number of delete() calls that reached the repository. */
    var deleteCalls = 0

    override suspend fun getById(id: Long): FoodItem? {
        getByIdGate?.await()
        if (failGetById) throw IllegalStateException("getById failed")
        return items.value.firstOrNull { it.id == id }
    }

    override suspend fun add(item: FoodItem): Long {
        addGate?.await()
        if (failAdd) throw IllegalStateException("add failed")
        return seed(item.copy(id = 0))
    }

    override suspend fun update(item: FoodItem) {
        items.value = sorted(items.value.map { if (it.id == item.id) item else it })
    }

    override suspend fun delete(id: Long) {
        deleteCalls++
        deleteGate?.await()
        if (failDelete) throw IllegalStateException("delete failed")
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun restore(item: FoodItem) {
        if (failRestore) throw IllegalStateException("restore failed")
        items.value = sorted(items.value.filterNot { it.id == item.id } + item)
        nextId = maxOf(nextId, item.id + 1)
    }
}
