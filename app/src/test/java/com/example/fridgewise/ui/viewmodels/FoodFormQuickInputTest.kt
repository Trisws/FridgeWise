package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.testutil.FakeFoodRepository
import com.example.fridgewise.testutil.MainDispatcherRule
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

/** Quantity stepper and quick expiry chips of the redesigned add/edit form. */
class FoodFormQuickInputTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 2026-12-07T03:00Z == 2026-12-07 10:00 in Asia/Ho_Chi_Minh
    private val clock = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    private val today = LocalDate.of(2026, 12, 7)

    private fun newVm() = FoodFormViewModel(FakeFoodRepository(), clock)

    // --- quantity stepper ---

    @Test
    fun `increment adds one to the default quantity`() {
        val vm = newVm()
        vm.onQuantityIncrement()
        assertEquals("2", vm.uiState.value.quantityText)
    }

    @Test
    fun `decrement subtracts one while above one`() {
        val vm = newVm()
        vm.onQuantityChange("3")
        vm.onQuantityDecrement()
        assertEquals("2", vm.uiState.value.quantityText)
    }

    @Test
    fun `decrement is ignored at one`() {
        val vm = newVm()
        vm.onQuantityDecrement()
        assertEquals("1", vm.uiState.value.quantityText)
    }

    @Test
    fun `decrement is ignored below one`() {
        val vm = newVm()
        vm.onQuantityChange("0,5")
        vm.onQuantityDecrement()
        assertEquals("0,5", vm.uiState.value.quantityText)
    }

    @Test
    fun `canDecrementQuantity is false at or below one and for unreadable text`() {
        val vm = newVm()
        assertFalse(vm.uiState.value.canDecrementQuantity)
        vm.onQuantityChange("0,5")
        assertFalse(vm.uiState.value.canDecrementQuantity)
        vm.onQuantityChange("abc")
        assertFalse(vm.uiState.value.canDecrementQuantity)
        vm.onQuantityChange("")
        assertFalse(vm.uiState.value.canDecrementQuantity)
    }

    @Test
    fun `canDecrementQuantity is true above one`() {
        val vm = newVm()
        vm.onQuantityChange("1,5")
        assertTrue(vm.uiState.value.canDecrementQuantity)
        vm.onQuantityChange("2")
        assertTrue(vm.uiState.value.canDecrementQuantity)
    }

    @Test
    fun `decimal quantity steps by one and keeps the Vietnamese separator`() {
        val vm = newVm()
        vm.onQuantityChange("1,5")
        vm.onQuantityIncrement()
        assertEquals("2,5", vm.uiState.value.quantityText)
        vm.onQuantityDecrement()
        vm.onQuantityDecrement()
        assertEquals("0,5", vm.uiState.value.quantityText)
        assertFalse(vm.uiState.value.canDecrementQuantity)
    }

    @Test
    fun `increment accepts a dot decimal and an unreadable quantity restarts at one`() {
        val vm = newVm()
        vm.onQuantityChange("2.5")
        vm.onQuantityIncrement()
        assertEquals("3,5", vm.uiState.value.quantityText)

        vm.onQuantityChange("abc")
        vm.onQuantityIncrement()
        assertEquals("1", vm.uiState.value.quantityText)
    }

    @Test
    fun `stepping clears the quantity error`() {
        val vm = newVm()
        vm.onQuantityChange("0")
        vm.save()
        assertEquals(FormError.QUANTITY_INVALID, vm.uiState.value.errors.quantity)

        vm.onQuantityIncrement()

        assertNull(vm.uiState.value.errors.quantity)
        assertEquals("1", vm.uiState.value.quantityText)
    }

    // --- quick expiry chips ---

    @Test
    fun `no chip is selected before an expiry date is set`() {
        assertNull(newVm().uiState.value.quickExpiry)
    }

    @Test
    fun `chips set expiry to today plus the offset from the injected clock`() {
        val vm = newVm()

        vm.onQuickExpiry(QuickExpiry.THREE_DAYS)
        assertEquals(today.plusDays(3), vm.uiState.value.expiryDate)

        vm.onQuickExpiry(QuickExpiry.ONE_WEEK)
        assertEquals(today.plusDays(7), vm.uiState.value.expiryDate)

        vm.onQuickExpiry(QuickExpiry.ONE_MONTH)
        assertEquals(LocalDate.of(2027, 1, 7), vm.uiState.value.expiryDate)
    }

    @Test
    fun `the chip matching the expiry date is selected`() {
        val vm = newVm()

        vm.onQuickExpiry(QuickExpiry.ONE_WEEK)
        assertEquals(QuickExpiry.ONE_WEEK, vm.uiState.value.quickExpiry)

        vm.onQuickExpiry(QuickExpiry.THREE_DAYS)
        assertEquals(QuickExpiry.THREE_DAYS, vm.uiState.value.quickExpiry)
    }

    @Test
    fun `picking another date by hand deselects the chip`() {
        val vm = newVm()
        vm.onQuickExpiry(QuickExpiry.ONE_WEEK)

        vm.onExpiryDateChange(today.plusDays(8))

        assertNull(vm.uiState.value.quickExpiry)
    }

    @Test
    fun `typing a date equal to a chip date selects that chip`() {
        val vm = newVm()
        vm.onExpiryDateChange(today.plusDays(3))
        assertEquals(QuickExpiry.THREE_DAYS, vm.uiState.value.quickExpiry)
    }

    @Test
    fun `chips are based on today not on the purchase date`() {
        val vm = newVm()
        vm.onPurchaseDateChange(today.minusDays(10))

        vm.onQuickExpiry(QuickExpiry.THREE_DAYS)

        assertEquals(today.plusDays(3), vm.uiState.value.expiryDate)
        assertEquals(QuickExpiry.THREE_DAYS, vm.uiState.value.quickExpiry)
    }

    @Test
    fun `a chip clears the expiry error`() {
        val vm = newVm()
        vm.onNameChange("Sữa")
        vm.save()
        assertEquals(FormError.EXPIRY_REQUIRED, vm.uiState.value.errors.expiry)

        vm.onQuickExpiry(QuickExpiry.ONE_WEEK)

        assertNull(vm.uiState.value.errors.expiry)
    }

    @Test
    fun `initial state carries today from the clock`() {
        assertEquals(today, newVm().uiState.value.today)
    }
}
