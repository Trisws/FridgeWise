package com.example.fridgewise.data.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fridgewise.data.db.AppDatabase
import com.example.fridgewise.data.entity.FoodItemEntity
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class FoodItemDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: FoodItemDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        dao = db.foodItemDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun entity(
        name: String = "Sữa",
        expiry: LocalDate = LocalDate.of(2026, 12, 10),
        purchase: LocalDate = LocalDate.of(2026, 12, 1),
        id: Long = 0,
        price: Long? = 32_000,
    ) = FoodItemEntity(
        id = id,
        name = name,
        quantity = 1.5,
        unit = FoodUnit.LITER,
        purchaseDate = purchase,
        expiryDate = expiry,
        storage = StorageLocation.FREEZER,
        priceVnd = price,
        createdAt = 1_700_000_000_000L,
    )

    @Test
    fun insert_thenGetById_returnsSameItemWithGeneratedId() = runBlocking {
        val id = dao.insert(entity())

        assertNotEquals(0L, id)
        assertEquals(entity(id = id), dao.getById(id))
    }

    @Test
    fun getById_unknownId_returnsNull() = runBlocking {
        assertNull(dao.getById(12345L))
    }

    @Test
    fun nullablePrice_roundTripsAsNull() = runBlocking {
        val id = dao.insert(entity(price = null))

        assertNull(dao.getById(id)?.priceVnd)
    }

    @Test
    fun observeAll_ordersByExpiryDateThenName() = runBlocking {
        val d1 = LocalDate.of(2026, 12, 5)
        val d2 = LocalDate.of(2026, 12, 9)
        dao.insert(entity(name = "Z-late", expiry = d2))
        dao.insert(entity(name = "B-early", expiry = d1))
        dao.insert(entity(name = "A-early", expiry = d1))
        dao.insert(entity(name = "A-late", expiry = d2))

        val names = dao.observeAll().first().map { it.name }

        assertEquals(listOf("A-early", "B-early", "A-late", "Z-late"), names)
        assertEquals(names, dao.getAll().map { it.name })
    }

    @Test
    fun update_changesStoredFields() = runBlocking {
        val id = dao.insert(entity(name = "Sữa"))
        val updated = entity(id = id, name = "Sữa chua", expiry = LocalDate.of(2027, 1, 2))

        dao.update(updated)

        assertEquals(updated, dao.getById(id))
        assertEquals(1, dao.getAll().size)
    }

    @Test
    fun deleteById_removesOnlyThatItem() = runBlocking {
        val keep = dao.insert(entity(name = "Keep"))
        val gone = dao.insert(entity(name = "Gone"))

        dao.deleteById(gone)

        assertNull(dao.getById(gone))
        assertNotNull(dao.getById(keep))
        assertEquals(listOf("Keep"), dao.getAll().map { it.name })
    }

    @Test
    fun insertWithExistingId_replacesRow() = runBlocking {
        val id = dao.insert(entity(name = "Old"))

        dao.insert(entity(id = id, name = "New"))

        assertEquals(1, dao.getAll().size)
        assertEquals("New", dao.getById(id)?.name)
    }

    @Test
    fun restoreAfterDelete_keepsOriginalId() = runBlocking {
        val id = dao.insert(entity(name = "Undo me"))
        val original = dao.getById(id)!!
        dao.deleteById(id)
        assertNull(dao.getById(id))

        val restoredId = dao.insert(original)

        assertEquals(id, restoredId)
        assertEquals(original, dao.getById(id))
    }

    @Test
    fun observeById_emitsItemThenNullAfterDelete() = runBlocking {
        val id = dao.insert(entity())
        val emissions = Channel<FoodItemEntity?>(Channel.UNLIMITED)
        coroutineScope {
            val job = launch(Dispatchers.IO) { dao.observeById(id).collect { emissions.send(it) } }
            assertEquals(id, withTimeout(5_000) { emissions.receive() }?.id)

            dao.deleteById(id)

            assertNull(withTimeout(5_000) { emissions.receive() })
            job.cancel()
        }
    }

    @Test
    fun localDateConverters_roundTripIncludingPre1970AndEpoch() = runBlocking {
        val dates = listOf(
            LocalDate.of(1969, 12, 31),
            LocalDate.of(1900, 1, 1),
            LocalDate.of(1970, 1, 1),
            LocalDate.of(2024, 2, 29),
            LocalDate.of(2099, 12, 31),
        )
        dates.forEach { date ->
            val id = dao.insert(entity(name = date.toString(), purchase = date, expiry = date))
            val loaded = dao.getById(id)!!
            assertEquals(date, loaded.purchaseDate)
            assertEquals(date, loaded.expiryDate)
        }
    }
}
