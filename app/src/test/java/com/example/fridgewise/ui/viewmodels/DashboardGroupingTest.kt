package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.testutil.FakeFoodRepository
import com.example.fridgewise.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardGroupingTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    private val today = LocalDate.of(2026, 12, 7)

    private fun ui(id: Long, status: ExpiryStatus, daysLeft: Int) = FoodItemUi(
        id = id,
        name = "Item $id",
        quantity = 1.0,
        unit = FoodUnit.PIECE,
        expiryDate = today.plusDays(daysLeft.toLong()),
        storage = StorageLocation.FRIDGE,
        status = status,
        daysLeft = daysLeft,
    )

    private fun food(id: Long, expiry: LocalDate, storage: StorageLocation = StorageLocation.FRIDGE) = FoodItem(
        id = id,
        name = "Food $id",
        quantity = 1.0,
        unit = FoodUnit.PIECE,
        purchaseDate = today.minusDays(5),
        expiryDate = expiry,
        storage = storage,
        priceVnd = null,
        createdAt = 0L,
    )

    private fun TestScope.subscribe(vm: DashboardViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    // --- pure grouping ---

    @Test
    fun `groups come in urgency order expired today soon fresh`() {
        val items = listOf(
            ui(1, ExpiryStatus.FRESH, 10),
            ui(2, ExpiryStatus.SOON, 2),
            ui(3, ExpiryStatus.TODAY, 0),
            ui(4, ExpiryStatus.EXPIRED, -1),
        )

        val groups = groupByStatus(items)

        assertEquals(
            listOf(ExpiryStatus.EXPIRED, ExpiryStatus.TODAY, ExpiryStatus.SOON, ExpiryStatus.FRESH),
            groups.map { it.status },
        )
        assertEquals(listOf(listOf(4L), listOf(3L), listOf(2L), listOf(1L)), groups.map { g -> g.items.map { it.id } })
    }

    @Test
    fun `items inside a group are sorted by days left ascending`() {
        val items = listOf(
            ui(1, ExpiryStatus.EXPIRED, -1),
            ui(2, ExpiryStatus.EXPIRED, -5),
            ui(3, ExpiryStatus.EXPIRED, -3),
            ui(4, ExpiryStatus.FRESH, 30),
            ui(5, ExpiryStatus.FRESH, 4),
        )

        val groups = groupByStatus(items)

        assertEquals(listOf(2L, 3L, 1L), groups.first { it.status == ExpiryStatus.EXPIRED }.items.map { it.id })
        assertEquals(listOf(5L, 4L), groups.first { it.status == ExpiryStatus.FRESH }.items.map { it.id })
    }

    @Test
    fun `empty groups are omitted`() {
        val groups = groupByStatus(listOf(ui(1, ExpiryStatus.SOON, 1), ui(2, ExpiryStatus.FRESH, 9)))

        assertEquals(listOf(ExpiryStatus.SOON, ExpiryStatus.FRESH), groups.map { it.status })
    }

    @Test
    fun `no items give no groups`() {
        assertTrue(groupByStatus(emptyList()).isEmpty())
    }

    @Test
    fun `equal days left keep the incoming order`() {
        val groups = groupByStatus(listOf(ui(7, ExpiryStatus.SOON, 2), ui(3, ExpiryStatus.SOON, 2), ui(5, ExpiryStatus.SOON, 2)))

        assertEquals(listOf(7L, 3L, 5L), groups.single().items.map { it.id })
    }

    // --- view model wiring ---

    private fun seededRepo() = FakeFoodRepository(
        listOf(
            food(1, today.plusDays(10), StorageLocation.FREEZER),
            food(2, today.plusDays(2)),
            food(3, today),
            food(4, today.plusDays(3), StorageLocation.FREEZER),
            food(5, today.minusDays(1)),
        ),
    )

    @Test
    fun `uiState groups all items by status when no status filter is active`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        val groups = vm.uiState.value.groups
        assertEquals(
            listOf(ExpiryStatus.EXPIRED, ExpiryStatus.TODAY, ExpiryStatus.SOON, ExpiryStatus.FRESH),
            groups.map { it.status },
        )
        assertEquals(listOf(5L, 3L, 2L, 4L, 1L), groups.flatMap { g -> g.items.map { it.id } })
    }

    @Test
    fun `status filter leaves a single group`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onStatusFilterChange(ExpiryStatus.SOON)

        val groups = vm.uiState.value.groups
        assertEquals(1, groups.size)
        assertEquals(ExpiryStatus.SOON, groups.single().status)
        assertEquals(listOf(2L, 4L), groups.single().items.map { it.id })
    }

    @Test
    fun `groups follow the storage filter and search`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onStorageFilterChange(StorageLocation.FREEZER)

        assertEquals(listOf(ExpiryStatus.SOON, ExpiryStatus.FRESH), vm.uiState.value.groups.map { it.status })

        vm.onQueryChange("zzz")
        assertTrue(vm.uiState.value.groups.isEmpty())
    }

    @Test
    fun `uiState exposes today from the injected clock`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        assertNull(vm.uiState.value.today)

        subscribe(vm)

        assertEquals(today, vm.uiState.value.today)
    }

    // --- status filter toggle (summary counts) ---

    @Test
    fun `tapping a status count selects it and tapping it again clears it`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onStatusToggle(ExpiryStatus.TODAY)
        assertEquals(ExpiryStatus.TODAY, vm.uiState.value.statusFilter)
        assertEquals(listOf(3L), vm.uiState.value.items.map { it.id })

        vm.onStatusToggle(ExpiryStatus.TODAY)
        assertNull(vm.uiState.value.statusFilter)
        assertEquals(5, vm.uiState.value.items.size)
    }

    @Test
    fun `tapping another status count switches the filter`() = runTest {
        val vm = DashboardViewModel(seededRepo(), clock, mainDispatcherRule.testDispatcher)
        subscribe(vm)

        vm.onStatusToggle(ExpiryStatus.SOON)
        vm.onStatusToggle(ExpiryStatus.EXPIRED)

        assertEquals(ExpiryStatus.EXPIRED, vm.uiState.value.statusFilter)
        assertEquals(listOf(5L), vm.uiState.value.items.map { it.id })
    }
}
