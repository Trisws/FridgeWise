package com.example.fridgewise.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.testutil.FakeFoodRepository
import com.example.fridgewise.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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
class FoodFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 2026-12-07T03:00Z == 2026-12-07 10:00 in Asia/Ho_Chi_Minh
    private val clock = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    private val today = LocalDate.of(2026, 12, 7)

    private val repo = FakeFoodRepository()

    private fun newVm() = FoodFormViewModel(repo, clock)

    private fun FoodFormViewModel.fillValid() {
        onNameChange("  Sữa tươi  ")
        onExpiryDateChange(today.plusDays(5))
    }

    @Test
    fun `initial state uses clock date and defaults`() {
        val s = newVm().uiState.value
        assertEquals(today, s.purchaseDate)
        assertNull(s.expiryDate)
        assertEquals(StorageLocation.FRIDGE, s.storage)
        assertEquals(FoodUnit.PIECE, s.unit)
        assertEquals("1", s.quantityText)
        assertEquals("", s.name)
        assertFalse(s.isSaving)
    }

    @Test
    fun `save with blank name sets NAME_REQUIRED and saves nothing`() {
        val vm = newVm()
        vm.onExpiryDateChange(today.plusDays(1))
        vm.onNameChange("   ")
        vm.save()
        assertEquals(FormError.NAME_REQUIRED, vm.uiState.value.errors.name)
        assertTrue(repo.snapshot.isEmpty())
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun `save with expiry before purchase is rejected`() {
        val vm = newVm()
        vm.onNameChange("Milk")
        vm.onExpiryDateChange(today.minusDays(1))
        vm.save()
        assertEquals(FormError.EXPIRY_BEFORE_PURCHASE, vm.uiState.value.errors.expiry)
        assertTrue(repo.snapshot.isEmpty())
    }

    @Test
    fun `save without expiry is rejected with EXPIRY_REQUIRED`() {
        val vm = newVm()
        vm.onNameChange("Milk")
        vm.save()
        assertEquals(FormError.EXPIRY_REQUIRED, vm.uiState.value.errors.expiry)
        assertTrue(repo.snapshot.isEmpty())
    }

    @Test
    fun `save with invalid quantity is rejected`() {
        val vm = newVm()
        vm.fillValid()
        vm.onQuantityChange("0")
        vm.save()
        assertEquals(FormError.QUANTITY_INVALID, vm.uiState.value.errors.quantity)
        assertTrue(repo.snapshot.isEmpty())
    }

    @Test
    fun `save with invalid price is rejected`() {
        val vm = newVm()
        vm.fillValid()
        vm.onPriceChange("abc")
        vm.save()
        assertEquals(FormError.PRICE_INVALID, vm.uiState.value.errors.price)
        assertTrue(repo.snapshot.isEmpty())
    }

    @Test
    fun `save with empty price stores null price`() = runTest {
        val vm = newVm()
        vm.fillValid()
        vm.save()
        assertEquals(FoodFormEvent.Saved, vm.events.first())
        assertEquals(1, repo.snapshot.size)
        assertNull(repo.snapshot.single().priceVnd)
    }

    @Test
    fun `valid save inserts one item with trimmed name and createdAt and emits Saved`() = runTest {
        val vm = newVm()
        vm.fillValid()
        vm.onPriceChange("32.000")
        vm.onQuantityChange("2,5")
        vm.onUnitChange(FoodUnit.KILOGRAM)
        vm.onStorageChange(StorageLocation.FREEZER)
        vm.save()

        assertEquals(FoodFormEvent.Saved, vm.events.first())
        val item = repo.snapshot.single()
        assertEquals("Sữa tươi", item.name)
        assertEquals(clock.millis(), item.createdAt)
        assertEquals(2.5, item.quantity, 0.0)
        assertEquals(FoodUnit.KILOGRAM, item.unit)
        assertEquals(StorageLocation.FREEZER, item.storage)
        assertEquals(today, item.purchaseDate)
        assertEquals(today.plusDays(5), item.expiryDate)
        assertEquals(32000L, item.priceVnd)
    }

    @Test
    fun `editing a field clears its error`() {
        val vm = newVm()
        vm.onQuantityChange("x")
        vm.onPriceChange("x")
        vm.save()
        val e = vm.uiState.value.errors
        assertEquals(FormError.NAME_REQUIRED, e.name)
        assertEquals(FormError.QUANTITY_INVALID, e.quantity)
        assertEquals(FormError.EXPIRY_REQUIRED, e.expiry)
        assertEquals(FormError.PRICE_INVALID, e.price)

        vm.onNameChange("a")
        assertNull(vm.uiState.value.errors.name)
        vm.onQuantityChange("1")
        assertNull(vm.uiState.value.errors.quantity)
        vm.onExpiryDateChange(today)
        assertNull(vm.uiState.value.errors.expiry)
        vm.onPriceChange("")
        assertNull(vm.uiState.value.errors.price)
    }

    @Test
    fun `second save while first is suspended inserts one item and emits one Saved`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repo.addGate = gate
        val vm = newVm()
        vm.fillValid()
        vm.save()
        assertTrue(vm.uiState.value.isSaving)
        vm.save()
        assertTrue(repo.snapshot.isEmpty())
        gate.complete(Unit)
        assertEquals(FoodFormEvent.Saved, vm.events.first())
        assertEquals(1, repo.snapshot.size)
        // no second event queued
        assertNull(withTimeoutOrNull(100) { vm.events.first() })
    }

    @Test
    fun `repository failure emits ShowError and resets isSaving`() = runTest {
        repo.failAdd = true
        val vm = newVm()
        vm.fillValid()
        vm.save()
        assertEquals(FoodFormEvent.ShowError, vm.events.first())
        assertFalse(vm.uiState.value.isSaving)
        assertTrue(repo.snapshot.isEmpty())

        // can retry after failure
        repo.failAdd = false
        vm.save()
        assertEquals(FoodFormEvent.Saved, vm.events.first())
        assertEquals(1, repo.snapshot.size)
    }

    // ---- edit mode ----

    private val existing = FoodItem(
        id = 7,
        name = "Thịt bò",
        quantity = 0.5,
        unit = FoodUnit.KILOGRAM,
        purchaseDate = today.minusDays(2),
        expiryDate = today.plusDays(9),
        storage = StorageLocation.FREEZER,
        priceVnd = 120000L,
        createdAt = 12345L,
    )

    private fun editVm(id: Long = 7) = FoodFormViewModel(repo, clock, id)

    @Test
    fun `edit mode prefills all fields`() {
        repo.seedItem(existing)
        val s = editVm().uiState.value
        assertTrue(s.isEditing)
        assertFalse(s.isLoading)
        assertFalse(s.notFound)
        assertEquals("Thịt bò", s.name)
        assertEquals("0,5", s.quantityText)
        assertEquals(FoodUnit.KILOGRAM, s.unit)
        assertEquals(today.minusDays(2), s.purchaseDate)
        assertEquals(today.plusDays(9), s.expiryDate)
        assertEquals(StorageLocation.FREEZER, s.storage)
        assertEquals("120000", s.priceText)
    }

    @Test
    fun `edit mode prefills whole quantity without decimals and null price as empty`() {
        repo.seedItem(existing.copy(quantity = 2.0, priceVnd = null))
        val s = editVm().uiState.value
        assertEquals("2", s.quantityText)
        assertEquals("", s.priceText)
    }

    @Test
    fun `create mode is not editing and not loading`() {
        val s = newVm().uiState.value
        assertFalse(s.isEditing)
        assertFalse(s.isLoading)
        assertFalse(s.notFound)
    }

    @Test
    fun `edit mode unknown id sets notFound`() {
        val s = editVm(999).uiState.value
        assertTrue(s.notFound)
        assertFalse(s.isLoading)
    }

    @Test
    fun `edit save updates same item keeping id and createdAt and emits Saved`() = runTest {
        repo.seedItem(existing)
        val vm = editVm()
        vm.onNameChange("  Thịt heo ")
        vm.onQuantityChange("1,5")
        vm.onPriceChange("99.000")
        vm.save()

        assertEquals(FoodFormEvent.Saved, vm.events.first())
        val item = repo.snapshot.single()
        assertEquals(7L, item.id)
        assertEquals(12345L, item.createdAt)
        assertEquals("Thịt heo", item.name)
        assertEquals(1.5, item.quantity, 0.0)
        assertEquals(99000L, item.priceVnd)
        assertEquals(today.plusDays(9), item.expiryDate)
    }

    @Test
    fun `edit mode validation still applies`() = runTest {
        repo.seedItem(existing)
        val vm = editVm()
        vm.onNameChange("   ")
        vm.save()
        assertEquals(FormError.NAME_REQUIRED, vm.uiState.value.errors.name)
        assertEquals("Thịt bò", repo.snapshot.single().name)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun `edit save on unknown id is ignored`() = runTest {
        val vm = editVm(999)
        vm.onNameChange("X")
        vm.onExpiryDateChange(today.plusDays(1))
        vm.save()
        assertTrue(repo.snapshot.isEmpty())
        assertNull(withTimeoutOrNull(100) { vm.events.first() })
    }

    @Test
    fun `edit mode getById failure sets loadError not notFound and save is ignored`() = runTest {
        repo.seedItem(existing)
        repo.failGetById = true
        val vm = editVm()
        val s = vm.uiState.value
        assertTrue(s.loadError)
        assertFalse(s.notFound)
        assertFalse(s.isLoading)
        vm.onNameChange("Changed")
        vm.save()
        assertEquals("Thịt bò", repo.snapshot.single().name)
        assertNull(withTimeoutOrNull(100) { vm.events.first() })
    }

    @Test
    fun `save while loading is ignored then prefill completes`() = runTest {
        repo.seedItem(existing)
        val gate = CompletableDeferred<Unit>()
        repo.getByIdGate = gate
        val vm = editVm()
        assertTrue(vm.uiState.value.isLoading)
        vm.onNameChange("Changed")
        vm.onExpiryDateChange(today.plusDays(1))
        vm.save()
        assertFalse(vm.uiState.value.isSaving)
        assertEquals("Thịt bò", repo.snapshot.single().name)
        assertNull(withTimeoutOrNull(100) { vm.events.first() })

        gate.complete(Unit)
        val s = vm.uiState.value
        assertFalse(s.isLoading)
        assertEquals("Thịt bò", s.name)
        assertEquals("0,5", s.quantityText)
    }

    @Test
    fun `prefill args fill the new item form`() {
        val handle = SavedStateHandle(
            mapOf("name" to "sữa chua", "qty" to "2.0", "unit" to "BOX", "expiry" to "2026-12-20", "storage" to "FREEZER"),
        )
        val s = FoodFormViewModel(repo, clock, null, handle).uiState.value
        assertEquals("sữa chua", s.name)
        assertEquals("2", s.quantityText)
        assertEquals(FoodUnit.BOX, s.unit)
        assertEquals(LocalDate.of(2026, 12, 20), s.expiryDate)
        assertEquals(StorageLocation.FREEZER, s.storage)
    }

    @Test
    fun `missing or invalid prefill args keep the defaults`() {
        val empty = FoodFormViewModel(repo, clock, null, SavedStateHandle()).uiState.value
        assertEquals("", empty.name)
        assertEquals("1", empty.quantityText)
        val bad = FoodFormViewModel(
            repo, clock, null,
            SavedStateHandle(mapOf("name" to "cá", "qty" to "abc", "unit" to "XYZ", "expiry" to "nope")),
        ).uiState.value
        assertEquals("cá", bad.name)
        assertEquals("1", bad.quantityText)
        assertEquals(FoodUnit.PIECE, bad.unit)
        assertNull(bad.expiryDate)
    }
}
