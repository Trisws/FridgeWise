package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import java.time.LocalDate

enum class FormError { NAME_REQUIRED, QUANTITY_INVALID, EXPIRY_REQUIRED, EXPIRY_BEFORE_PURCHASE, PRICE_INVALID }

/** Raw, unparsed values of the add/edit food form. */
data class FoodFormInput(
    val name: String,
    val quantityText: String,
    val unit: FoodUnit,
    val purchaseDate: LocalDate,
    val expiryDate: LocalDate?,
    val storage: StorageLocation,
    val priceText: String,
)

data class FoodFormErrors(
    val name: FormError? = null,
    val quantity: FormError? = null,
    val expiry: FormError? = null,
    val price: FormError? = null,
) {
    val isValid: Boolean get() = name == null && quantity == null && expiry == null && price == null
}

/** Pure validation and parsing of the food form (AC 2.2 - 2.6). */
object FoodFormValidator {

    fun validate(input: FoodFormInput): FoodFormErrors = FoodFormErrors(
        name = if (input.name.isBlank()) FormError.NAME_REQUIRED else null,
        quantity = if (parseQuantity(input.quantityText) == null) FormError.QUANTITY_INVALID else null,
        expiry = when {
            input.expiryDate == null -> FormError.EXPIRY_REQUIRED
            input.expiryDate.isBefore(input.purchaseDate) -> FormError.EXPIRY_BEFORE_PURCHASE
            else -> null
        },
        price = if (input.priceText.isNotBlank() && parsePrice(input.priceText) == null) FormError.PRICE_INVALID else null,
    )

    private val quantityRegex = Regex("""^\d+([.,]\d{1,2})?$""")
    private val priceRegex = Regex("""^\d{1,3}([., ]\d{3})+$|^\d+$""")

    /** Accepts ',' or '.' as decimal separator (max 2 decimals); null unless the value is finite and > 0. */
    fun parseQuantity(text: String): Double? {
        val t = text.trim()
        if (!quantityRegex.matches(t)) return null
        return t.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    }

    /** Digits, optionally grouped by '.', ',' or space in thousands; null if invalid or overflowing. */
    fun parsePrice(text: String): Long? {
        val t = text.trim()
        if (!priceRegex.matches(t)) return null
        return t.filter { it in '0'..'9' }.toLongOrNull()
    }
}

/** Only call when [FoodFormValidator.validate] reports no errors. */
fun FoodFormInput.toFoodItem(id: Long = 0, createdAt: Long): FoodItem = FoodItem(
    id = id,
    name = name.trim(),
    quantity = requireNotNull(FoodFormValidator.parseQuantity(quantityText)),
    unit = unit,
    purchaseDate = purchaseDate,
    expiryDate = requireNotNull(expiryDate),
    storage = storage,
    priceVnd = FoodFormValidator.parsePrice(priceText),
    createdAt = createdAt,
)
