package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FoodFormValidatorTest {

    private val purchase = LocalDate.of(2026, 12, 7)

    private fun input(
        name: String = "Milk",
        quantity: String = "1",
        expiry: LocalDate? = purchase.plusDays(3),
        price: String = "",
    ) = FoodFormInput(
        name = name,
        quantityText = quantity,
        unit = FoodUnit.PIECE,
        purchaseDate = purchase,
        expiryDate = expiry,
        storage = StorageLocation.FRIDGE,
        priceText = price,
    )

    // --- name ---

    @Test
    fun `blank name is NAME_REQUIRED`() {
        assertEquals(FormError.NAME_REQUIRED, FoodFormValidator.validate(input(name = "")).name)
    }

    @Test
    fun `whitespace name is NAME_REQUIRED`() {
        assertEquals(FormError.NAME_REQUIRED, FoodFormValidator.validate(input(name = "   ")).name)
    }

    @Test
    fun `valid input has no errors`() {
        assertTrue(FoodFormValidator.validate(input()).isValid)
    }

    // --- quantity ---

    @Test
    fun `invalid quantities are QUANTITY_INVALID`() {
        listOf("", "0", "-1", "abc", "NaN", "Infinity", "1.000", "2f", "1e3", "1.234", "0.00").forEach {
            assertEquals("quantity '$it'", FormError.QUANTITY_INVALID, FoodFormValidator.validate(input(quantity = it)).quantity)
            assertNull("quantity '$it'", FoodFormValidator.parseQuantity(it))
        }
    }

    @Test
    fun `valid quantities parse`() {
        assertEquals(1.0, FoodFormValidator.parseQuantity("1")!!, 0.0)
        assertEquals(0.5, FoodFormValidator.parseQuantity("0,5")!!, 0.0)
        assertEquals(0.5, FoodFormValidator.parseQuantity("0.5")!!, 0.0)
        assertEquals(2.0, FoodFormValidator.parseQuantity(" 2 ")!!, 0.0)
        assertEquals(1.25, FoodFormValidator.parseQuantity("1.25")!!, 0.0)
        assertEquals(2.0, FoodFormValidator.parseQuantity("2")!!, 0.0)
        assertNull(FoodFormValidator.validate(input(quantity = " 2 ")).quantity)
    }

    // --- expiry ---

    @Test
    fun `null expiry is EXPIRY_REQUIRED`() {
        assertEquals(FormError.EXPIRY_REQUIRED, FoodFormValidator.validate(input(expiry = null)).expiry)
    }

    @Test
    fun `expiry before purchase is EXPIRY_BEFORE_PURCHASE`() {
        assertEquals(
            FormError.EXPIRY_BEFORE_PURCHASE,
            FoodFormValidator.validate(input(expiry = purchase.minusDays(1))).expiry,
        )
    }

    @Test
    fun `expiry equal to purchase is valid`() {
        assertNull(FoodFormValidator.validate(input(expiry = purchase)).expiry)
    }

    // --- price ---

    @Test
    fun `empty price is valid and null`() {
        assertNull(FoodFormValidator.validate(input(price = "")).price)
        assertNull(FoodFormValidator.parsePrice(""))
    }

    @Test
    fun `price with separators parses to digits`() {
        listOf("32000", "32.000", "32,000", "32 000").forEach {
            assertEquals("price '$it'", 32000L, FoodFormValidator.parsePrice(it))
            assertNull("price '$it'", FoodFormValidator.validate(input(price = it)).price)
        }
    }

    @Test
    fun `invalid prices are PRICE_INVALID`() {
        listOf("-5", "abc", "1e3", "12.5x", "1.5", "1,2,3", "99999999999999999999").forEach {
            assertEquals("price '$it'", FormError.PRICE_INVALID, FoodFormValidator.validate(input(price = it)).price)
        }
    }

    // --- combined / mapping ---

    @Test
    fun `multiple errors are reported at once`() {
        val errors = FoodFormValidator.validate(
            input(name = " ", quantity = "0", expiry = null, price = "x"),
        )
        assertEquals(FormError.NAME_REQUIRED, errors.name)
        assertEquals(FormError.QUANTITY_INVALID, errors.quantity)
        assertEquals(FormError.EXPIRY_REQUIRED, errors.expiry)
        assertEquals(FormError.PRICE_INVALID, errors.price)
        assertTrue(!errors.isValid)
    }

    @Test
    fun `toFoodItem trims name and maps fields`() {
        val item = input(name = "  Milk  ", quantity = "0,5", price = "32.000").toFoodItem(createdAt = 99L)
        assertEquals(0L, item.id)
        assertEquals("Milk", item.name)
        assertEquals(0.5, item.quantity, 0.0)
        assertEquals(FoodUnit.PIECE, item.unit)
        assertEquals(purchase, item.purchaseDate)
        assertEquals(purchase.plusDays(3), item.expiryDate)
        assertEquals(StorageLocation.FRIDGE, item.storage)
        assertEquals(32000L, item.priceVnd)
        assertEquals(99L, item.createdAt)
    }

    @Test
    fun `toFoodItem maps empty price to null`() {
        assertNull(input(price = "").toFoodItem(createdAt = 1L).priceVnd)
    }
}
