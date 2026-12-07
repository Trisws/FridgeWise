package com.example.fridgewise.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.InventorySummary
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.components.EmptyState
import com.example.fridgewise.ui.components.FoodItemRow
import com.example.fridgewise.ui.components.NotificationPermissionOnFirstRun
import com.example.fridgewise.ui.components.StorageFilterChips
import com.example.fridgewise.ui.components.SummaryCard
import com.example.fridgewise.ui.components.formatDate
import com.example.fridgewise.ui.components.quantityText
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.viewmodels.DashboardEvent
import com.example.fridgewise.ui.viewmodels.DashboardUiState
import com.example.fridgewise.ui.viewmodels.DashboardViewModel
import com.example.fridgewise.ui.viewmodels.FoodItemUi
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

/** Stateful dashboard: wires [DashboardViewModel] state and undo events to [DashboardContent]. */
@Composable
fun DashboardScreen(
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    NotificationPermissionOnFirstRun()

    LaunchedEffect(viewModel) {
        // collectLatest: a new delete replaces the previous snackbar, so "Hoàn tác" always targets the last item.
        viewModel.events.collectLatest { event ->
            when (event) {
                is DashboardEvent.ShowUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = resources.getString(R.string.item_deleted, event.itemName),
                        actionLabel = resources.getString(R.string.action_undo),
                        duration = SnackbarDuration.Long,
                    )
                    when (result) {
                        SnackbarResult.ActionPerformed -> viewModel.undoDelete()
                        SnackbarResult.Dismissed -> viewModel.onUndoExpired()
                    }
                }

                DashboardEvent.ShowError ->
                    snackbarHostState.showSnackbar(resources.getString(R.string.action_failed))
            }
        }
    }

    DashboardContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onQueryChange = viewModel::onQueryChange,
        onStorageFilterChange = viewModel::onStorageFilterChange,
        onStatusFilterChange = viewModel::onStatusFilterChange,
        onClearFilters = viewModel::clearFilters,
        onRetry = viewModel::retry,
        onDeleteItem = viewModel::deleteItem,
        onItemClick = onItemClick,
        onAddClick = onAddClick,
        onSettingsClick = onSettingsClick,
    )
}

/** Stateless dashboard UI (S1 in docs/02-ux-ui.md). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    state: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onStorageFilterChange: (StorageLocation?) -> Unit,
    onStatusFilterChange: (ExpiryStatus?) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dashboard_title)) },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.cd_settings),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = { Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(R.string.action_add_food)) },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            state.error -> Box(Modifier.fillMaxSize().padding(innerPadding)) {
                EmptyState(
                    icon = R.drawable.ic_warning,
                    title = stringResource(R.string.load_error_title),
                    message = stringResource(R.string.load_error_message),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = onRetry,
                )
            }

            else -> DashboardList(
                state = state,
                contentPadding = innerPadding,
                onQueryChange = onQueryChange,
                onStorageFilterChange = onStorageFilterChange,
                onStatusFilterChange = onStatusFilterChange,
                onClearFilters = onClearFilters,
                onDeleteItem = onDeleteItem,
                onItemClick = onItemClick,
                onAddClick = onAddClick,
            )
        }
    }
}

@Composable
private fun DashboardList(
    state: DashboardUiState,
    contentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onStorageFilterChange: (StorageLocation?) -> Unit,
    onStatusFilterChange: (ExpiryStatus?) -> Unit,
    onClearFilters: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Merge Scaffold insets into the list padding so content scrolls edge-to-edge behind the bars.
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) + Dimens.screenPadding,
            top = contentPadding.calculateTopPadding() + Dimens.sm,
            end = contentPadding.calculateEndPadding(layoutDirection) + Dimens.screenPadding,
            bottom = contentPadding.calculateBottomPadding() + Dimens.fabClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        item(key = "summary") { SummaryGrid(state.summary) }
        item(key = "search") {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = stringResource(R.string.cd_search),
                    )
                },
                singleLine = true,
            )
        }
        item(key = "storage_filter") {
            StorageFilterChips(selected = state.storageFilter, onSelect = onStorageFilterChange)
        }
        item(key = "status_filter") {
            StatusFilterChips(selected = state.statusFilter, onSelect = onStatusFilterChange)
        }

        when {
            !state.hasAnyItems -> item(key = "empty") {
                EmptyState(
                    icon = R.drawable.ic_fridge,
                    title = stringResource(R.string.empty_fridge_title),
                    message = stringResource(R.string.empty_fridge_message),
                    actionLabel = stringResource(R.string.action_add_food),
                    onAction = onAddClick,
                )
            }

            state.items.isEmpty() -> item(key = "no_results") {
                EmptyState(
                    icon = R.drawable.ic_search,
                    title = stringResource(R.string.no_results_title),
                    message = "",
                    actionLabel = stringResource(R.string.action_clear_filters),
                    onAction = onClearFilters,
                )
            }

            else -> items(state.items, key = { it.id }) { item ->
                SwipeToDeleteRow(
                    item = item,
                    onDelete = { onDeleteItem(item.id) },
                    onClick = { onItemClick(item.id) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun SummaryGrid(summary: InventorySummary) {
    val colors = FridgeWiseTheme.expiryColors
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
            SummaryCard(
                count = summary.inStock,
                label = stringResource(R.string.summary_in_stock),
                icon = R.drawable.ic_fridge,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            SummaryCard(
                count = summary.today,
                label = stringResource(R.string.summary_today),
                icon = R.drawable.ic_today,
                containerColor = colors.today.container,
                contentColor = colors.today.content,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
            SummaryCard(
                count = summary.soon,
                label = stringResource(R.string.summary_soon),
                icon = R.drawable.ic_schedule,
                containerColor = colors.soon.container,
                contentColor = colors.soon.content,
                modifier = Modifier.weight(1f),
            )
            SummaryCard(
                count = summary.expired,
                label = stringResource(R.string.summary_expired),
                icon = R.drawable.ic_warning,
                containerColor = colors.expired.container,
                contentColor = colors.expired.content,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val statusFilterOptions = listOf(
    null to R.string.status_filter_all,
    ExpiryStatus.TODAY to R.string.status_filter_today,
    ExpiryStatus.SOON to R.string.status_filter_soon,
    ExpiryStatus.EXPIRED to R.string.status_filter_expired,
    ExpiryStatus.FRESH to R.string.status_filter_fresh,
)

@Composable
private fun StatusFilterChips(selected: ExpiryStatus?, onSelect: (ExpiryStatus?) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        statusFilterOptions.forEach { (status, labelRes) ->
            FilterChip(
                selected = selected == status,
                onClick = { onSelect(status) },
                label = { Text(stringResource(labelRes)) },
            )
        }
    }
}

@Composable
private fun SwipeToDeleteRow(
    item: FoodItemUi,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val deleteLabel = stringResource(R.string.cd_delete_item)
    SwipeToDismissBox(
        state = dismissState,
        // Swipe is not accessible to TalkBack/switch users: expose delete as a custom action.
        modifier = modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(label = deleteLabel) { onDelete(); true })
        },
        enableDismissFromStartToEnd = false,
        onDismiss = { onDelete() },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                    .padding(horizontal = Dimens.lg),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) {
        FoodItemRow(
            name = item.name,
            quantityText = quantityText(item.quantity, item.unit),
            expiryText = formatDate(item.expiryDate),
            storage = item.storage,
            status = item.status,
            daysLeft = item.daysLeft,
            onClick = onClick,
        )
    }
}

private val previewItems = listOf(
    FoodItemUi(1, "Sữa tươi", 1.0, FoodUnit.BOTTLE, LocalDate.of(2026, 12, 7), StorageLocation.FRIDGE, ExpiryStatus.TODAY, 0),
    FoodItemUi(2, "Thịt bò", 500.0, FoodUnit.GRAM, LocalDate.of(2026, 12, 9), StorageLocation.FREEZER, ExpiryStatus.SOON, 2),
    FoodItemUi(3, "Trứng gà", 10.0, FoodUnit.FRUIT, LocalDate.of(2026, 12, 17), StorageLocation.FRIDGE, ExpiryStatus.FRESH, 10),
    FoodItemUi(4, "Sữa chua", 4.0, FoodUnit.BOX, LocalDate.of(2026, 12, 4), StorageLocation.FRIDGE, ExpiryStatus.EXPIRED, -3),
)

@PreviewLightDark
@Composable
private fun DashboardContentPreview() {
    FridgeWiseTheme {
        DashboardContent(
            state = DashboardUiState(
                summary = InventorySummary(inStock = 3, today = 1, soon = 1, expired = 1),
                items = previewItems,
                hasAnyItems = true,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onQueryChange = {},
            onStorageFilterChange = {},
            onStatusFilterChange = {},
            onClearFilters = {},
            onRetry = {},
            onDeleteItem = {},
            onItemClick = {},
            onAddClick = {},
            onSettingsClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun DashboardEmptyPreview() {
    FridgeWiseTheme {
        DashboardContent(
            state = DashboardUiState(),
            snackbarHostState = remember { SnackbarHostState() },
            onQueryChange = {},
            onStorageFilterChange = {},
            onStatusFilterChange = {},
            onClearFilters = {},
            onRetry = {},
            onDeleteItem = {},
            onItemClick = {},
            onAddClick = {},
            onSettingsClick = {},
        )
    }
}
