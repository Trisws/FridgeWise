package com.example.fridgewise.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.data.repository.FoodRepository
import com.example.fridgewise.di.FridgeWiseApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.util.Locale

/** Quick expiry chips: expiry = today + the offset. */
enum class QuickExpiry {
    THREE_DAYS, ONE_WEEK, ONE_MONTH;

    fun expiryFrom(today: LocalDate): LocalDate = when (this) {
        THREE_DAYS -> today.plusDays(3)
        ONE_WEEK -> today.plusWeeks(1)
        ONE_MONTH -> today.plusMonths(1)
    }
}

data class FoodFormUiState(
    val name: String = "",
    val quantityText: String = "1",
    val unit: FoodUnit = FoodUnit.PIECE,
    val purchaseDate: LocalDate,
    val expiryDate: LocalDate? = null,
    val storage: StorageLocation = StorageLocation.FRIDGE,
    val priceText: String = "",
    val errors: FoodFormErrors = FoodFormErrors(),
    val isSaving: Boolean = false,
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val notFound: Boolean = false,
    val loadError: Boolean = false,
    /** Today per the injected clock; the base of the quick expiry chips. */
    val today: LocalDate = purchaseDate,
) {
    /** The quick expiry chip matching the current expiry date, if any. */
    val quickExpiry: QuickExpiry?
        get() = expiryDate?.let { date -> QuickExpiry.entries.firstOrNull { it.expiryFrom(today) == date } }

    /** The quantity stepper's minus button is enabled only while the quantity is above 1. */
    val canDecrementQuantity: Boolean
        get() = FoodFormValidator.parseQuantity(quantityText)?.let { it > 1.0 } == true
}

sealed interface FoodFormEvent {
    data object Saved : FoodFormEvent
    data object ShowError : FoodFormEvent
}

class FoodFormViewModel(
    private val repository: FoodRepository,
    private val clock: Clock,
    private val itemId: Long? = null,
    /** New-item mode only: optional pre-fill args (name, qty, unit, expiry, storage) from the assistant. */
    prefill: SavedStateHandle? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FoodFormUiState(
            purchaseDate = LocalDate.now(clock),
            today = LocalDate.now(clock),
            isEditing = itemId != null,
            isLoading = itemId != null,
        ),
    )

    /** Edit mode only: the item as loaded, kept so [FoodItem.createdAt] survives the update. */
    private var original: FoodItem? = null

    init {
        if (itemId != null) loadItem(itemId) else if (prefill != null) applyPrefill(prefill)
    }

    private fun applyPrefill(args: SavedStateHandle) {
        val name = args.get<String>(ARG_NAME)?.takeIf { it.isNotBlank() } ?: return
        _uiState.update { state ->
            state.copy(
                name = name,
                quantityText = args.get<String>(ARG_QTY)?.toDoubleOrNull()?.takeIf { it > 0 }?.let(::quantityToText)
                    ?: state.quantityText,
                unit = args.get<String>(ARG_UNIT)?.let { v -> FoodUnit.entries.firstOrNull { it.name == v } } ?: state.unit,
                expiryDate = args.get<String>(ARG_EXPIRY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                storage = args.get<String>(ARG_STORAGE)?.let { v -> StorageLocation.entries.firstOrNull { it.name == v } }
                    ?: state.storage,
            )
        }
    }

    private fun loadItem(id: Long) {
        viewModelScope.launch {
            try {
                val item = repository.getById(id)
                if (item == null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true) }
                    return@launch
                }
                original = item
                _uiState.update {
                    it.copy(
                        name = item.name,
                        quantityText = quantityToText(item.quantity),
                        unit = item.unit,
                        purchaseDate = item.purchaseDate,
                        expiryDate = item.expiryDate,
                        storage = item.storage,
                        priceText = item.priceVnd?.toString().orEmpty(),
                        isLoading = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }
    val uiState: StateFlow<FoodFormUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<FoodFormEvent>(Channel.BUFFERED)
    val events: Flow<FoodFormEvent> = eventChannel.receiveAsFlow()

    fun onNameChange(value: String) = _uiState.update {
        it.copy(name = value, errors = it.errors.copy(name = null))
    }

    fun onQuantityChange(value: String) = _uiState.update {
        it.copy(quantityText = value, errors = it.errors.copy(quantity = null))
    }

    /** Quantity stepper "+": adds 1 (an unreadable quantity counts as 0, so it becomes 1). */
    fun onQuantityIncrement() = stepQuantity(+1.0)

    /** Quantity stepper "-": subtracts 1, ignored unless the quantity is above 1 so it stays positive. */
    fun onQuantityDecrement() = stepQuantity(-1.0)

    private fun stepQuantity(delta: Double) = _uiState.update {
        val current = FoodFormValidator.parseQuantity(it.quantityText) ?: 0.0
        if (delta < 0 && current <= 1.0) return@update it
        it.copy(quantityText = quantityToText(current + delta), errors = it.errors.copy(quantity = null))
    }

    fun onQuickExpiry(option: QuickExpiry) = onExpiryDateChange(option.expiryFrom(_uiState.value.today))

    fun onUnitChange(value: FoodUnit) = _uiState.update { it.copy(unit = value) }

    fun onPurchaseDateChange(value: LocalDate) = _uiState.update {
        it.copy(purchaseDate = value, errors = it.errors.copy(expiry = null))
    }

    fun onExpiryDateChange(value: LocalDate) = _uiState.update {
        it.copy(expiryDate = value, errors = it.errors.copy(expiry = null))
    }

    fun onStorageChange(value: StorageLocation) = _uiState.update { it.copy(storage = value) }

    fun onPriceChange(value: String) = _uiState.update {
        it.copy(priceText = value, errors = it.errors.copy(price = null))
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.isLoading || current.notFound || current.loadError) return
        val input = current.toInput()
        val errors = FoodFormValidator.validate(input)
        if (!errors.isValid) {
            _uiState.update { it.copy(errors = errors) }
            return
        }
        _uiState.update { it.copy(isSaving = true, errors = errors) }
        viewModelScope.launch {
            try {
                val base = original
                if (itemId != null && base != null) {
                    repository.update(input.toFoodItem(id = itemId, createdAt = base.createdAt))
                } else {
                    repository.add(input.toFoodItem(createdAt = clock.millis()))
                }
                eventChannel.send(FoodFormEvent.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                eventChannel.send(FoodFormEvent.ShowError)
            }
        }
    }

    private fun FoodFormUiState.toInput() = FoodFormInput(
        name = name,
        quantityText = quantityText,
        unit = unit,
        purchaseDate = purchaseDate,
        expiryDate = expiryDate,
        storage = storage,
        priceText = priceText,
    )

    companion object {
        const val ARG_NAME = "name"
        const val ARG_QTY = "qty"
        const val ARG_UNIT = "unit"
        const val ARG_EXPIRY = "expiry"
        const val ARG_STORAGE = "storage"

        /** 1.0 -> "1", 0.5 -> "0,5": passes [FoodFormValidator.parseQuantity]. */
        private fun quantityToText(quantity: Double): String =
            DecimalFormat("0.##", DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"))).format(quantity)

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FridgeWiseApplication
                val handle = createSavedStateHandle()
                FoodFormViewModel(
                    app.container.foodRepository,
                    app.container.clock,
                    handle.get<Long>("id"),
                    handle,
                )
            }
        }
    }
}
