package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.InventorySummary
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.testutil.FakeFoodRepository
import com.example.fridgewise.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 2026-12-07T03:00Z == 2026-12-07 10:00 in Asia/Ho_Chi_Minh
    private val clock = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    private val today = LocalDate.of(2026, 12, 7)

    private fun food(
        id: Long,
        name: String,
        expiry: LocalDate,
        storage: StorageLocation = StorageLocation.FRIDGE,
    ) = FoodItem(
        id = id,
        name = name,
        quantity = 1.0,
        unit = FoodUnit.PIECE,
        purchaseDate = today.minusDays(5),
        expiryDate = expiry,
        storage = storage,
        priceVnd = null,
        createdAt = 0L,
    )

    private val expiredMilk = food(1, "Sữa tươi", today.minusDays(1))
    private val todayEggs = food(2, "Trứng gà", today)
    private val soonTofu = food(3, "Đậu phụ", today.plusDays(2))
    private val freshMeat = food(4, "Thịt bò", today.plusDays(10), StorageLocation.FREEZER)
    private val soonYogurt = food(5, "Sữa chua", today.plusDays(3), StorageLocation.FREEZER)

    private fun seededRepo() = FakeFoodRepository(listOf(freshMeat, soonTofu, todayEggs, soonYogurt, expiredMilk))

    private fun TestScope.subscribe(vm: DashboardViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    // --- loading / content ---

    @Test
    fun `uiState starts loading and then shows content once subscribed`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        assertTrue(vm.uiState.value.isLoading)

        subscribe(vm)

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.error)
        assertTrue(state.hasAnyItems)
        assertEquals(5, state.items.size)
    }

    // --- AC 1.1 counters ---

    @Test
    fun `counters follow expiry rules and item expiring today is in stock not expired`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        assertEquals(
            InventorySummary(inStock = 4, today = 1, soon = 2, expired = 1),
            vm.uiState.value.summary,
        )
    }

    @Test
    fun `item expiring today alone counts as today and in stock with zero expired`() = runTest {
        val vm = DashboardViewModel(FakeFoodRepository(listOf(todayEggs)), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        val state = vm.uiState.value
        assertEquals(InventorySummary(inStock = 1, today = 1, soon = 0, expired = 0), state.summary)
        assertEquals(ExpiryStatus.TODAY, state.items.single().status)
        assertEquals(0, state.items.single().daysLeft)
    }

    // --- AC 1.2 ordering and row data ---

    @Test
    fun `items are sorted by expiry date ascending with status and days left`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        val items = vm.uiState.value.items
        assertEquals(listOf(1L, 2L, 3L, 5L, 4L), items.map { it.id })
        assertEquals(
            listOf(ExpiryStatus.EXPIRED, ExpiryStatus.TODAY, ExpiryStatus.SOON, ExpiryStatus.SOON, ExpiryStatus.FRESH),
            items.map { it.status },
        )
        assertEquals(listOf(-1, 0, 2, 3, 10), items.map { it.daysLeft })
    }

    // --- AC 1.3 empty ---

    @Test
    fun `empty repository yields hasAnyItems false and zero counters`() = runTest {
        val vm = DashboardViewModel(FakeFoodRepository(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.hasAnyItems)
        assertTrue(state.items.isEmpty())
        assertEquals(InventorySummary(0, 0, 0, 0), state.summary)
    }

    // --- AC 1.4 search ---

    @Test
    fun `search is case and accent insensitive`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onQueryChange("SUA")
        assertEquals(listOf("Sữa tươi", "Sữa chua"), vm.uiState.value.items.map { it.name })
        assertEquals("SUA", vm.uiState.value.query)

        vm.onQueryChange("dau")
        assertEquals(listOf("Đậu phụ"), vm.uiState.value.items.map { it.name })

        vm.onQueryChange("  thịt  ")
        assertEquals(listOf("Thịt bò"), vm.uiState.value.items.map { it.name })
    }

    @Test
    fun `blank search shows all items`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onQueryChange("   ")
        assertEquals(5, vm.uiState.value.items.size)
    }

    // --- AC 1.5 filters ---

    @Test
    fun `storage filter shows only items in that storage`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onStorageFilterChange(StorageLocation.FREEZER)
        val state = vm.uiState.value
        assertEquals(StorageLocation.FREEZER, state.storageFilter)
        assertEquals(listOf(5L, 4L), state.items.map { it.id })
        assertTrue(state.items.all { it.storage == StorageLocation.FREEZER })
    }

    @Test
    fun `status filter shows only items with that status`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onStatusFilterChange(ExpiryStatus.SOON)
        assertEquals(listOf(3L, 5L), vm.uiState.value.items.map { it.id })

        vm.onStatusFilterChange(ExpiryStatus.TODAY)
        assertEquals(listOf(2L), vm.uiState.value.items.map { it.id })
    }

    @Test
    fun `storage and status filters combine with search`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onStorageFilterChange(StorageLocation.FREEZER)
        vm.onStatusFilterChange(ExpiryStatus.SOON)
        assertEquals(listOf(5L), vm.uiState.value.items.map { it.id })

        vm.onQueryChange("sua")
        assertEquals(listOf(5L), vm.uiState.value.items.map { it.id })
    }

    @Test
    fun `summary always reflects all items regardless of filters`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)
        val unfiltered = vm.uiState.value.summary

        vm.onQueryChange("trung")
        vm.onStorageFilterChange(StorageLocation.FRIDGE)
        vm.onStatusFilterChange(ExpiryStatus.TODAY)

        val state = vm.uiState.value
        assertEquals(1, state.items.size)
        assertEquals(unfiltered, state.summary)
        assertEquals(InventorySummary(inStock = 4, today = 1, soon = 2, expired = 1), state.summary)
    }

    // --- AC 1.8 no match ---

    @Test
    fun `filters with no match give empty items but hasAnyItems true`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onQueryChange("pizza")
        val state = vm.uiState.value
        assertTrue(state.items.isEmpty())
        assertTrue(state.hasAnyItems)

        vm.onQueryChange("")
        vm.onStorageFilterChange(StorageLocation.FREEZER)
        vm.onStatusFilterChange(ExpiryStatus.EXPIRED)
        assertTrue(vm.uiState.value.items.isEmpty())
        assertTrue(vm.uiState.value.hasAnyItems)
    }

    @Test
    fun `clearFilters resets query storage and status and shows all items`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)
        vm.onQueryChange("pizza")
        vm.onStorageFilterChange(StorageLocation.FREEZER)
        vm.onStatusFilterChange(ExpiryStatus.EXPIRED)

        vm.clearFilters()

        val state = vm.uiState.value
        assertEquals("", state.query)
        assertNull(state.storageFilter)
        assertNull(state.statusFilter)
        assertEquals(5, state.items.size)
    }

    // --- AC 1.7 reactive ---

    @Test
    fun `adding editing and deleting in repository updates counters and list immediately`() = runTest {
        val repo = FakeFoodRepository(listOf(freshMeat))
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)
        assertEquals(InventorySummary(1, 0, 0, 0), vm.uiState.value.summary)

        val newId = repo.add(food(0, "Cá hồi", today.minusDays(2)))
        assertEquals(InventorySummary(inStock = 1, today = 0, soon = 0, expired = 1), vm.uiState.value.summary)
        assertEquals(listOf(newId, 4L), vm.uiState.value.items.map { it.id })

        repo.update(repo.getById(newId)!!.copy(expiryDate = today))
        assertEquals(InventorySummary(inStock = 2, today = 1, soon = 0, expired = 0), vm.uiState.value.summary)

        repo.delete(4L)
        assertEquals(listOf(newId), vm.uiState.value.items.map { it.id })
        assertEquals(InventorySummary(inStock = 1, today = 1, soon = 0, expired = 0), vm.uiState.value.summary)
    }

    @Test
    fun `repository change keeps active filters applied`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)
        vm.onStorageFilterChange(StorageLocation.FREEZER)

        repo.add(food(0, "Kem", today.plusDays(20), StorageLocation.FREEZER))
        repo.add(food(0, "Rau muống", today.plusDays(1), StorageLocation.FRIDGE))

        assertEquals(listOf("Sữa chua", "Thịt bò", "Kem"), vm.uiState.value.items.map { it.name })
        assertEquals(7, vm.uiState.value.summary.inStock + vm.uiState.value.summary.expired)
    }

    // --- AC 1.6 delete + undo ---

    @Test
    fun `deleteItem removes item and emits ShowUndo with its name`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.deleteItem(3L)

        assertEquals(DashboardEvent.ShowUndo("Đậu phụ"), vm.events.first())
        assertNull(repo.getById(3L))
        assertFalse(vm.uiState.value.items.any { it.id == 3L })
        assertEquals(InventorySummary(inStock = 3, today = 1, soon = 1, expired = 1), vm.uiState.value.summary)
    }

    @Test
    fun `deleteItem with unknown id does nothing`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.deleteItem(999L)
        vm.undoDelete()

        assertEquals(5, repo.snapshot.size)
        assertEquals(5, vm.uiState.value.items.size)
    }

    @Test
    fun `undoDelete restores the same item with its original id`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.deleteItem(3L)
        vm.events.first()
        vm.undoDelete()

        assertEquals(soonTofu, repo.getById(3L))
        assertEquals(listOf(1L, 2L, 3L, 5L, 4L), vm.uiState.value.items.map { it.id })
        assertEquals(InventorySummary(inStock = 4, today = 1, soon = 2, expired = 1), vm.uiState.value.summary)
    }

    @Test
    fun `undoDelete twice restores only once`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.deleteItem(3L)
        vm.events.first()
        vm.undoDelete()
        // Item is removed again outside of the dashboard flow; a second undo must not resurrect it.
        repo.delete(3L)
        vm.undoDelete()

        assertNull(repo.getById(3L))
        assertEquals(4, repo.snapshot.size)
    }

    @Test
    fun `undoDelete after onUndoExpired does not restore the item`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.deleteItem(3L)
        vm.events.first()
        vm.onUndoExpired()
        vm.undoDelete()

        assertNull(repo.getById(3L))
        assertFalse(vm.uiState.value.items.any { it.id == 3L })
    }

    @Test
    fun `deleteItem emits ShowError and keeps item when repository delete throws`() = runTest {
        val repo = seededRepo().apply { failDelete = true }
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.deleteItem(3L)

        assertEquals(DashboardEvent.ShowError, vm.events.first())
        assertEquals(soonTofu, repo.getById(3L))
        assertEquals(5, vm.uiState.value.items.size)
        assertFalse(vm.uiState.value.error)
        // A failed delete must not arm undo: nothing should be restored afterwards.
        repo.failDelete = false
        repo.delete(3L)
        vm.undoDelete()
        assertNull(repo.getById(3L))
    }

    @Test
    fun `undoDelete emits ShowError when repository restore throws`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.deleteItem(3L)
        assertEquals(DashboardEvent.ShowUndo("Đậu phụ"), vm.events.first())
        repo.failRestore = true
        vm.undoDelete()

        assertEquals(DashboardEvent.ShowError, vm.events.first())
        assertNull(repo.getById(3L))
        assertEquals(4, vm.uiState.value.items.size)
    }

    // --- error + retry ---

    @Test
    fun `failing observeAll shows error state and retry recovers to content`() = runTest {
        val repo = seededRepo().apply { failObserve = true }
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        val errorState = vm.uiState.value
        assertTrue(errorState.error)
        assertFalse(errorState.isLoading)
        assertTrue(errorState.items.isEmpty())

        vm.retry()

        val state = vm.uiState.value
        assertFalse(state.error)
        assertTrue(state.hasAnyItems)
        assertEquals(listOf(1L, 2L, 3L, 5L, 4L), state.items.map { it.id })
        assertEquals(InventorySummary(inStock = 4, today = 1, soon = 2, expired = 1), state.summary)
    }

    @Test
    fun `undoDelete without prior delete does nothing`() = runTest {
        val repo = seededRepo()
        val vm = DashboardViewModel(repo, clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.undoDelete()

        assertEquals(5, repo.snapshot.size)
    }
}
