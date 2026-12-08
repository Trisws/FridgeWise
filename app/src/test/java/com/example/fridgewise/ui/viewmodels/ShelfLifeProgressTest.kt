package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.testutil.FakeFoodRepository
import com.example.fridgewise.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class ShelfLifeProgressTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val purchase = LocalDate.of(2026, 12, 1)
    private val expiry = LocalDate.of(2026, 12, 11) // 10-day shelf life

    @Test
    fun `progress is elapsed over total shelf life`() {
        assertEquals(0.5f, shelfLifeProgress(purchase, expiry, LocalDate.of(2026, 12, 6)), 0.0001f)
        assertEquals(0.2f, shelfLifeProgress(purchase, expiry, LocalDate.of(2026, 12, 3)), 0.0001f)
    }

    @Test
    fun `progress is zero on the purchase day`() {
        assertEquals(0f, shelfLifeProgress(purchase, expiry, purchase), 0f)
    }

    @Test
    fun `progress is one on the expiry day`() {
        assertEquals(1f, shelfLifeProgress(purchase, expiry, expiry), 0f)
    }

    @Test
    fun `progress is clamped to one after expiry`() {
        assertEquals(1f, shelfLifeProgress(purchase, expiry, expiry.plusDays(30)), 0f)
    }

    @Test
    fun `progress is clamped to zero before the purchase date`() {
        assertEquals(0f, shelfLifeProgress(purchase, expiry, purchase.minusDays(3)), 0f)
    }

    @Test
    fun `same day purchase and expiry is zero before and one from that day`() {
        val day = LocalDate.of(2026, 12, 7)
        assertEquals(0f, shelfLifeProgress(day, day, day.minusDays(1)), 0f)
        assertEquals(1f, shelfLifeProgress(day, day, day), 0f)
        assertEquals(1f, shelfLifeProgress(day, day, day.plusDays(1)), 0f)
    }

    @Test
    fun `expiry before purchase never goes out of range`() {
        val value = shelfLifeProgress(expiry, purchase, LocalDate.of(2026, 12, 5))
        assertEquals(1f, value, 0f)
    }

    @Test
    fun `detail state carries the progress computed from the clock`() = runTest {
        val clock = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
        val today = LocalDate.of(2026, 12, 7)
        val repo = FakeFoodRepository(
            listOf(
                FoodItem(
                    id = 1,
                    name = "Sữa",
                    quantity = 1.0,
                    unit = FoodUnit.PIECE,
                    purchaseDate = today.minusDays(2),
                    expiryDate = today.plusDays(8),
                    storage = StorageLocation.FRIDGE,
                    priceVnd = null,
                    createdAt = 0L,
                ),
            ),
        )
        val vm = FoodDetailViewModel(repo, clock, 1)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val content = vm.uiState.value as FoodDetailUiState.Content
        assertEquals(0.2f, content.shelfLifeProgress, 0.0001f)
    }
}
