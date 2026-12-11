package com.example.fridgewise.assistant

import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import java.time.LocalDate

/** An item parsed from a sentence; only ever used to pre-fill the add form. */
data class ParsedItem(
    val name: String,
    val quantity: Double,
    val unit: FoodUnit,
    val expiry: LocalDate?,
    val storage: StorageLocation,
)

/** The only item fields that leave the device for a recipe prompt. */
data class PromptItem(
    val name: String,
    val quantity: Double,
    val unitLabel: String,
    val daysLeft: Int,
)

/** Something the UI should do after showing the reply. The assistant never writes data itself. */
sealed interface AssistantAction {
    data class OpenAddForm(val item: ParsedItem) : AssistantAction
}

data class AssistantReply(
    val text: String,
    /** True when the offline rule-based engine produced this reply. */
    val offline: Boolean = false,
    val action: AssistantAction? = null,
)

enum class UnavailableReason { NOT_CONFIGURED, OFFLINE, QUOTA, OTHER }

/** Thrown by a cloud [AssistantModel] when it cannot answer; the service then uses the fallback model. */
class AssistantUnavailableException(
    val reason: UnavailableReason,
    cause: Throwable? = null,
) : Exception("Assistant model unavailable: $reason", cause)

/** Language-model boundary. Implementations never see more than the arguments below. */
interface AssistantModel {
    suspend fun classify(message: String): AssistantIntent

    /** Null when the sentence does not describe a food item. */
    suspend fun parseItem(message: String, today: LocalDate): ParsedItem?

    suspend fun writeRecipe(question: String, items: List<PromptItem>): String

    suspend fun storageTip(question: String): String
}

/** Vietnamese unit labels for prompts and templated replies (pure Kotlin twin of the unit_* string resources). */
internal fun FoodUnit.vietnameseLabel(): String = when (this) {
    FoodUnit.PIECE -> "cái"
    FoodUnit.GRAM -> "g"
    FoodUnit.KILOGRAM -> "kg"
    FoodUnit.MILLILITER -> "ml"
    FoodUnit.LITER -> "l"
    FoodUnit.BOX -> "hộp"
    FoodUnit.PACK -> "gói"
    FoodUnit.BOTTLE -> "chai"
    FoodUnit.FRUIT -> "quả"
}
