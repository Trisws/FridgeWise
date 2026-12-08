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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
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

/** Items of one expiry status, shown under one section header on the dashboard. */
data class FoodGroup(val status: ExpiryStatus, val items: List<FoodItemUi>)

private val GROUP_ORDER = listOf(ExpiryStatus.EXPIRED, ExpiryStatus.TODAY, ExpiryStatus.SOON, ExpiryStatus.FRESH)

/**
 * Pure grouping for the dashboard list: sections in urgency order (expired, today, soon, fresh),
 * items inside a section sorted by days left, empty sections omitted.
 */
fun groupByStatus(items: List<FoodItemUi>): List<FoodGroup> =
    GROUP_ORDER.mapNotNull { status ->
        items.filter { it.status == status }
            .sortedBy { it.daysLeft }
            .takeIf { it.isNotEmpty() }
            ?.let { FoodGroup(status, it) }
    }

data class DashboardUiState(
    val isLoading: Boolean = false,
    /** Today per the injected clock; null until the first load. */
    val today: LocalDate? = null,
    val summary: InventorySummary = InventorySummary(inStock = 0, today = 0, soon = 0, expired = 0),
    val items: List<FoodItemUi> = emptyList(),
    val groups: List<FoodGroup> = emptyList(),
    val query: String = "",
    val storageFilter: StorageLocation? = null,
    val statusFilter: ExpiryStatus? = null,
    val hasAnyItems: Boolean = false,
    val error: Boolean = false,
)

sealed interface DashboardEvent {
    data class ShowUndo(val itemName: String) : DashboardEvent
    data object ShowError : DashboardEvent
}

class DashboardViewModel(
    private val repository: FoodRepository,
    private val clock: Clock,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val storageFilter = MutableStateFlow<StorageLocation?>(null)
    private val statusFilter = MutableStateFlow<ExpiryStatus?>(null)

    private val eventChannel = Channel<DashboardEvent>(Channel.BUFFERED)
    val events: Flow<DashboardEvent> = eventChannel.receiveAsFlow()

    private var lastDeleted: FoodItem? = null

    /** Incremented by [retry] to restart the repository read after an error. */
    private val retryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DashboardUiState> = retryTrigger
        .flatMapLatest {
            combine(repository.observeAll(), query, storageFilter, statusFilter) { all, q, storage, status ->
                val today = LocalDate.now(clock)
                val normalizedQuery = TextNormalizer.normalize(q)
                val items = all
                    .map { it.toUi(today) }
                    .filter { normalizedQuery.isEmpty() || TextNormalizer.normalize(it.name).contains(normalizedQuery) }
                    .filter { storage == null || it.storage == storage }
                    .filter { status == null || it.status == status }
                DashboardUiState(
                    today = today,
                    summary = ExpiryCalculator.summary(all, today),
                    items = items,
                    groups = groupByStatus(items),
                    query = q,
                    storageFilter = storage,
                    statusFilter = status,
                    hasAnyItems = all.isNotEmpty(),
                )
            }.catch { emit(DashboardUiState(error = true)) }
        }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState(isLoading = true))

    fun retry() {
        retryTrigger.value++
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onStorageFilterChange(value: StorageLocation?) {
        storageFilter.value = value
    }

    fun onStatusFilterChange(value: ExpiryStatus?) {
        statusFilter.value = value
    }

    /** Tapping a summary count: selects that status, or clears the filter if it is already selected. */
    fun onStatusToggle(value: ExpiryStatus) {
        statusFilter.value = if (statusFilter.value == value) null else value
    }

    fun clearFilters() {
        query.value = ""
        storageFilter.value = null
        statusFilter.value = null
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            try {
                val item = repository.getById(id) ?: return@launch
                repository.delete(id)
                lastDeleted = item
                eventChannel.send(DashboardEvent.ShowUndo(item.name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.send(DashboardEvent.ShowError)
            }
        }
    }

    fun undoDelete() {
        val item = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch {
            try {
                repository.restore(item)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.send(DashboardEvent.ShowError)
            }
        }
    }

    /** Undo snackbar timed out or was dismissed: the deletion is final. */
    fun onUndoExpired() {
        lastDeleted = null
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
