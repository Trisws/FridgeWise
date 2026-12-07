package com.example.fridgewise.ui.viewmodels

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
}
