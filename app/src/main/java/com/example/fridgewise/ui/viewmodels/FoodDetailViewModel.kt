package com.example.fridgewise.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fridgewise.data.model.ExpiryCalculator
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.repository.FoodRepository
import com.example.fridgewise.di.FridgeWiseApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit

sealed interface FoodDetailUiState {
    data object Loading : FoodDetailUiState
    data object NotFound : FoodDetailUiState
    data object Error : FoodDetailUiState
    data class Content(
        val item: FoodItem,
        val status: ExpiryStatus,
        val daysLeft: Int,
        /** Share of the shelf life already used, 0..1 (purchase date to expiry date). */
        val shelfLifeProgress: Float,
    ) : FoodDetailUiState
}

/**
 * (today - purchase) / (expiry - purchase), clamped to 0..1. When purchase and expiry are the same day
 * the shelf life is zero days: 0 before that day, 1 from then on.
 */
fun shelfLifeProgress(purchase: LocalDate, expiry: LocalDate, today: LocalDate): Float {
    val total = ChronoUnit.DAYS.between(purchase, expiry)
    if (total <= 0) return if (today.isBefore(expiry)) 0f else 1f
    val elapsed = ChronoUnit.DAYS.between(purchase, today)
    return (elapsed.toFloat() / total).coerceIn(0f, 1f)
}

sealed interface FoodDetailEvent {
    data object Deleted : FoodDetailEvent
    data object ShowError : FoodDetailEvent
}

class FoodDetailViewModel(
    private val repository: FoodRepository,
    private val clock: Clock,
    private val itemId: Long,
) : ViewModel() {

    /** Set before the delete call so the resulting null emission does not flash "not found". */
    @Volatile
    private var isDeleted = false

    val uiState: StateFlow<FoodDetailUiState> = repository.observeById(itemId)
        .map<FoodItem?, FoodDetailUiState> { item ->
            when {
                item != null -> {
                    val today = LocalDate.now(clock)
                    FoodDetailUiState.Content(
                        item = item,
                        status = ExpiryCalculator.status(item.expiryDate, today),
                        daysLeft = ExpiryCalculator.daysLeft(item.expiryDate, today),
                        shelfLifeProgress = shelfLifeProgress(item.purchaseDate, item.expiryDate, today),
                    )
                }
                isDeleted -> FoodDetailUiState.Loading
                else -> FoodDetailUiState.NotFound
            }
        }
        .catch { emit(FoodDetailUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoodDetailUiState.Loading)

    private val _showDeleteConfirm = MutableStateFlow(false)
    val showDeleteConfirm: StateFlow<Boolean> = _showDeleteConfirm.asStateFlow()

    private val eventChannel = Channel<FoodDetailEvent>(Channel.BUFFERED)
    val events: Flow<FoodDetailEvent> = eventChannel.receiveAsFlow()

    fun requestDelete() {
        _showDeleteConfirm.value = true
    }

    fun dismissDelete() {
        _showDeleteConfirm.value = false
    }

    fun confirmDelete() {
        _showDeleteConfirm.value = false
        if (isDeleted) return
        isDeleted = true
        viewModelScope.launch {
            try {
                repository.delete(itemId)
                eventChannel.send(FoodDetailEvent.Deleted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                isDeleted = false
                eventChannel.send(FoodDetailEvent.ShowError)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FridgeWiseApplication
                val id = requireNotNull(createSavedStateHandle().get<Long>("id")) { "Missing food id" }
                FoodDetailViewModel(app.container.foodRepository, app.container.clock, id)
            }
        }
    }
}
