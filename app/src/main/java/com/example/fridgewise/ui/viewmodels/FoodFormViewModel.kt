package com.example.fridgewise.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.data.repository.FoodRepository
import com.example.fridgewise.di.FridgeWiseApplication
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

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
)

sealed interface FoodFormEvent {
    data object Saved : FoodFormEvent
    data object ShowError : FoodFormEvent
}

class FoodFormViewModel(
    private val repository: FoodRepository,
    private val clock: Clock,
    @Suppress("unused") private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FoodFormUiState(purchaseDate = LocalDate.now(clock)))
    val uiState: StateFlow<FoodFormUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<FoodFormEvent>(Channel.BUFFERED)
    val events: Flow<FoodFormEvent> = eventChannel.receiveAsFlow()

    fun onNameChange(value: String) = _uiState.update {
        it.copy(name = value, errors = it.errors.copy(name = null))
    }

    fun onQuantityChange(value: String) = _uiState.update {
        it.copy(quantityText = value, errors = it.errors.copy(quantity = null))
    }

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
        if (current.isSaving) return
        val input = current.toInput()
        val errors = FoodFormValidator.validate(input)
        if (!errors.isValid) {
            _uiState.update { it.copy(errors = errors) }
            return
        }
        _uiState.update { it.copy(isSaving = true, errors = errors) }
        viewModelScope.launch {
            runCatching { repository.add(input.toFoodItem(createdAt = clock.millis())) }
                .onSuccess { eventChannel.send(FoodFormEvent.Saved) }
                .onFailure {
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
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FridgeWiseApplication
                FoodFormViewModel(app.container.foodRepository, app.container.clock)
            }
        }
    }
}
