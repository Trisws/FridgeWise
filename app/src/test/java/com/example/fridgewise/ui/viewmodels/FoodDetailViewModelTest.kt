package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.testutil.FakeFoodRepository
import com.example.fridgewise.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class FoodDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    private val today = LocalDate.of(2026, 12, 7)

    private fun food(id: Long, name: String, expiry: LocalDate) = FoodItem(
        id = id,
        name = name,
        quantity = 1.0,
        unit = FoodUnit.PIECE,
        purchaseDate = today.minusDays(5),
        expiryDate = expiry,
        storage = StorageLocation.FRIDGE,
        priceVnd = null,
        createdAt = 0L,
    )

    private val repo = FakeFoodRepository(
        listOf(
            food(1, "Sữa", today.plusDays(10)),
            food(2, "Trứng", today),
            food(3, "Đậu phụ", today.minusDays(2)),
        ),
    )

    private fun vm(id: Long) = FoodDetailViewModel(repo, clock, id)

    private fun TestScope.collect(vm: FoodDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    @Test
    fun `initial state is Loading before subscription`() {
        assertEquals(FoodDetailUiState.Loading, vm(1).uiState.value)
    }

    @Test
    fun `fresh item loads as Content with status and daysLeft`() = runTest {
        val v = vm(1)
        collect(v)
        val s = v.uiState.value as FoodDetailUiState.Content
        assertEquals("Sữa", s.item.name)
        assertEquals(ExpiryStatus.FRESH, s.status)
        assertEquals(10, s.daysLeft)
    }

    @Test
    fun `item expiring today is TODAY with 0 days`() = runTest {
        val v = vm(2)
        collect(v)
        val s = v.uiState.value as FoodDetailUiState.Content
        assertEquals(ExpiryStatus.TODAY, s.status)
        assertEquals(0, s.daysLeft)
    }

    @Test
    fun `expired item has negative daysLeft`() = runTest {
        val v = vm(3)
        collect(v)
        val s = v.uiState.value as FoodDetailUiState.Content
        assertEquals(ExpiryStatus.EXPIRED, s.status)
        assertEquals(-2, s.daysLeft)
    }

    @Test
    fun `unknown id gives NotFound`() = runTest {
        val v = vm(999)
        collect(v)
        assertEquals(FoodDetailUiState.NotFound, v.uiState.value)
    }

    @Test
    fun `repository update is reflected reactively`() = runTest {
        val v = vm(1)
        collect(v)
        repo.update(food(1, "Sữa đặc", today.plusDays(2)))
        val s = v.uiState.value as FoodDetailUiState.Content
        assertEquals("Sữa đặc", s.item.name)
        assertEquals(ExpiryStatus.SOON, s.status)
        assertEquals(2, s.daysLeft)
    }

    @Test
    fun `requestDelete shows confirm and dismissDelete hides it keeping item`() = runTest {
        val v = vm(1)
        collect(v)
        assertFalse(v.showDeleteConfirm.value)
        v.requestDelete()
        assertTrue(v.showDeleteConfirm.value)
        v.dismissDelete()
        assertFalse(v.showDeleteConfirm.value)
        assertEquals(3, repo.snapshot.size)
        assertTrue(v.uiState.value is FoodDetailUiState.Content)
    }

    @Test
    fun `confirmDelete deletes emits Deleted and never becomes NotFound`() = runTest {
        val v = vm(1)
        val states = mutableListOf<FoodDetailUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { v.uiState.collect { states += it } }
        v.requestDelete()
        v.confirmDelete()

        assertEquals(FoodDetailEvent.Deleted, v.events.first())
        assertFalse(v.showDeleteConfirm.value)
        assertTrue(repo.snapshot.none { it.id == 1L })
        assertFalse(states.toString(), states.any { it == FoodDetailUiState.NotFound })
        assertFalse(v.uiState.value == FoodDetailUiState.NotFound)
    }

    @Test
    fun `delete failure emits ShowError and keeps item and Content`() = runTest {
        repo.failDelete = true
        val v = vm(1)
        collect(v)
        v.confirmDelete()
        assertEquals(FoodDetailEvent.ShowError, v.events.first())
        assertEquals(3, repo.snapshot.size)
        assertTrue(v.uiState.value is FoodDetailUiState.Content)

        // retry works after failure
        repo.failDelete = false
        v.confirmDelete()
        assertEquals(FoodDetailEvent.Deleted, v.events.first())
        assertNull(withTimeoutOrNull(100) { v.events.first() })
    }

    @Test
    fun `observe failure gives Error`() = runTest {
        repo.failObserveById = true
        val v = vm(1)
        collect(v)
        assertEquals(FoodDetailUiState.Error, v.uiState.value)
    }

    @Test
    fun `double confirmDelete while in flight deletes once and emits one Deleted`() = runTest {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        repo.deleteGate = gate
        val v = vm(1)
        collect(v)
        v.confirmDelete()
        v.confirmDelete()
        gate.complete(Unit)
        assertEquals(FoodDetailEvent.Deleted, v.events.first())
        assertNull(withTimeoutOrNull(100) { v.events.first() })
        assertEquals(1, repo.deleteCalls)
    }

    @Test
    fun `sequential confirmDelete deletes once and emits one Deleted`() = runTest {
        val v = vm(1)
        collect(v)
        v.confirmDelete()
        assertEquals(FoodDetailEvent.Deleted, v.events.first())
        v.confirmDelete()
        assertNull(withTimeoutOrNull(100) { v.events.first() })
        assertEquals(1, repo.deleteCalls)
    }
}
