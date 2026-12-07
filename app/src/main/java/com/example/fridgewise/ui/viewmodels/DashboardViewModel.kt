package com.example.fridgewise.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fridgewise.data.model.ExpiryCalculator
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.InventorySummary
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.data.model.TextNormalizer
import com.example.fridgewise.data.repository.FoodRepository
import com.example.fridgewise.di.FridgeWiseApplication
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class FoodItemUi(
    val id: Long,
    val name: String,
    val quantity: Double,
    val unit: FoodUnit,
    val expiryDate: LocalDate,
    val storage: StorageLocation,
    val status: ExpiryStatus,
    val daysLeft: Int,
)

data class DashboardUiState(
    val isLoading: Boolean = false,
    val summary: InventorySummary = InventorySummary(inStock = 0, today = 0, soon = 0, expired = 0),
    val items: List<FoodItemUi> = emptyList(),
    val query: String = "",
    val storageFilter: StorageLocation? = null,
    val statusFilter: ExpiryStatus? = null,
    val hasAnyItems: Boolean = false,
    val error: Boolean = false,
)

sealed interface DashboardEvent {
    data class ShowUndo(val itemName: String) : DashboardEvent
}

class DashboardViewModel(
    private val repository: FoodRepository,
    private val clock: Clock,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val storageFilter = MutableStateFlow<StorageLocation?>(null)
    private val statusFilter = MutableStateFlow<ExpiryStatus?>(null)

    private val eventChannel = Channel<DashboardEvent>(Channel.BUFFERED)
    val events: Flow<DashboardEvent> = eventChannel.receiveAsFlow()

    private var lastDeleted: FoodItem? = null

    val uiState: StateFlow<DashboardUiState> =
        combine(repository.observeAll(), query, storageFilter, statusFilter) { all, q, storage, status ->
            val today = LocalDate.now(clock)
            val normalizedQuery = TextNormalizer.normalize(q)
            val items = all
                .map { it.toUi(today) }
                .filter { normalizedQuery.isEmpty() || TextNormalizer.normalize(it.name).contains(normalizedQuery) }
                .filter { storage == null || it.storage == storage }
                .filter { status == null || it.status == status }
            DashboardUiState(
                summary = ExpiryCalculator.summary(all, today),
                items = items,
                query = q,
                storageFilter = storage,
                statusFilter = status,
                hasAnyItems = all.isNotEmpty(),
            )
        }
            .catch { emit(DashboardUiState(error = true)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState(isLoading = true))

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onStorageFilterChange(value: StorageLocation?) {
        storageFilter.value = value
    }

    fun onStatusFilterChange(value: ExpiryStatus?) {
        statusFilter.value = value
    }

    fun clearFilters() {
        query.value = ""
        storageFilter.value = null
        statusFilter.value = null
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            val item = repository.getById(id) ?: return@launch
            repository.delete(id)
            lastDeleted = item
            eventChannel.send(DashboardEvent.ShowUndo(item.name))
        }
    }

    fun undoDelete() {
        val item = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { repository.restore(item) }
    }

    private fun FoodItem.toUi(today: LocalDate) = FoodItemUi(
        id = id,
        name = name,
        quantity = quantity,
        unit = unit,
        expiryDate = expiryDate,
        storage = storage,
        status = ExpiryCalculator.status(expiryDate, today),
        daysLeft = ExpiryCalculator.daysLeft(expiryDate, today),
    )

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FridgeWiseApplication
                DashboardViewModel(app.container.foodRepository, app.container.clock)
            }
        }
    }
}
