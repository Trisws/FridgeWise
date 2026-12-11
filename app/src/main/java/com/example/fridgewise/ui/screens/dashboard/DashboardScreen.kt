package com.example.fridgewise.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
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
import com.example.fridgewise.ui.components.StorageSegmentedControl
import com.example.fridgewise.ui.components.SummaryCard
import com.example.fridgewise.ui.components.formatDayMonth
import com.example.fridgewise.ui.components.iconRes
import com.example.fridgewise.ui.components.quantityText
import com.example.fridgewise.ui.components.weekdayName
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.viewmodels.DashboardEvent
import com.example.fridgewise.ui.viewmodels.DashboardUiState
import com.example.fridgewise.ui.viewmodels.DashboardViewModel
import com.example.fridgewise.ui.viewmodels.FoodItemUi
import com.example.fridgewise.ui.viewmodels.groupByStatus
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

/** Stateful dashboard: wires [DashboardViewModel] state and undo events to [DashboardContent]. */
@Composable
fun DashboardScreen(
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAssistantClick: () -> Unit,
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
        onStatusToggle = viewModel::onStatusToggle,
        onClearFilters = viewModel::clearFilters,
        onRetry = viewModel::retry,
        onDeleteItem = viewModel::deleteItem,
        onItemClick = onItemClick,
        onAddClick = onAddClick,
        onSettingsClick = onSettingsClick,
        onAssistantClick = onAssistantClick,
    )
}

/** Stateless dashboard UI (S1 in docs/02-ux-ui.md, redesigned in docs/07-redesign-research.md). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    state: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onStorageFilterChange: (StorageLocation?) -> Unit,
    onStatusToggle: (ExpiryStatus) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAssistantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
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
                onStatusToggle = onStatusToggle,
                onClearFilters = onClearFilters,
                onDeleteItem = onDeleteItem,
                onItemClick = onItemClick,
                onAddClick = onAddClick,
                onSettingsClick = onSettingsClick,
                onAssistantClick = onAssistantClick,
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
    onStatusToggle: (ExpiryStatus) -> Unit,
    onClearFilters: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAssistantClick: () -> Unit,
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
        item(key = "header") { DashboardHeader(state.today, onSettingsClick, onAssistantClick) }
        item(key = "summary") {
            SummaryCard(
                summary = state.summary,
                selectedStatus = state.statusFilter,
                onStatusClick = onStatusToggle,
                modifier = Modifier.padding(vertical = Dimens.sm),
            )
        }
        item(key = "search") { SearchField(query = state.query, onQueryChange = onQueryChange) }
        item(key = "storage_filter") {
            StorageSegmentedControl(selected = state.storageFilter, onSelect = onStorageFilterChange)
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

            else -> state.groups.forEach { group ->
                item(key = "header_${group.status}") { GroupHeader(group.status, Modifier.padding(top = Dimens.sm)) }
                items(group.items, key = { it.id }) { item ->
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
}

@Composable
private fun DashboardHeader(today: LocalDate?, onSettingsClick: () -> Unit, onAssistantClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            if (today != null) {
                Text(
                    text = stringResource(R.string.date_line, weekdayName(today), today.dayOfMonth, today.monthValue),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.dashboard_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        Surface(
            onClick = onAssistantClick,
            modifier = Modifier.size(Dimens.iconButtonSize),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_assistant),
                    contentDescription = stringResource(R.string.cd_assistant),
                )
            }
        }
        Spacer(Modifier.width(Dimens.sm))
        Surface(
            onClick = onSettingsClick,
            modifier = Modifier.size(Dimens.iconButtonSize),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.cd_settings),
                )
            }
        }
    }
}

/** Filled white, fully rounded, 48 dp search field. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(Dimens.searchHeight),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = stringResource(R.string.cd_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
    }
}

/** Section header: status icon + uppercase label in the status content color. */
@Composable
private fun GroupHeader(status: ExpiryStatus, modifier: Modifier = Modifier) {
    val color = FridgeWiseTheme.expiryColors.forStatus(status).content
    Row(
        modifier = modifier.semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(status.iconRes()),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(status.groupLabelRes()).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

private fun ExpiryStatus.groupLabelRes(): Int = when (this) {
    ExpiryStatus.EXPIRED -> R.string.group_expired
    ExpiryStatus.TODAY -> R.string.group_today
    ExpiryStatus.SOON -> R.string.group_soon
    ExpiryStatus.FRESH -> R.string.group_fresh
}

@OptIn(ExperimentalMaterial3Api::class)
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
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.large)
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
            expiryText = formatDayMonth(item.expiryDate),
            storage = item.storage,
            status = item.status,
            daysLeft = item.daysLeft,
            onClick = onClick,
        )
    }
}

private val previewItems = listOf(
    FoodItemUi(1, "Sữa tươi", 1.0, FoodUnit.BOTTLE, LocalDate.of(2026, 12, 8), StorageLocation.FRIDGE, ExpiryStatus.TODAY, 0),
    FoodItemUi(2, "Thịt bò", 500.0, FoodUnit.GRAM, LocalDate.of(2026, 12, 10), StorageLocation.FREEZER, ExpiryStatus.SOON, 2),
    FoodItemUi(3, "Trứng gà", 10.0, FoodUnit.FRUIT, LocalDate.of(2026, 12, 18), StorageLocation.FRIDGE, ExpiryStatus.FRESH, 10),
    FoodItemUi(4, "Sữa chua", 4.0, FoodUnit.BOX, LocalDate.of(2026, 12, 5), StorageLocation.FRIDGE, ExpiryStatus.EXPIRED, -3),
)

@PreviewLightDark
@Composable
private fun DashboardContentPreview() {
    FridgeWiseTheme {
        DashboardContent(
            state = DashboardUiState(
                today = LocalDate.of(2026, 12, 8),
                summary = InventorySummary(inStock = 3, today = 1, soon = 1, expired = 1),
                items = previewItems,
                groups = groupByStatus(previewItems),
                hasAnyItems = true,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onQueryChange = {},
            onStorageFilterChange = {},
            onStatusToggle = {},
            onClearFilters = {},
            onRetry = {},
            onDeleteItem = {},
            onItemClick = {},
            onAddClick = {},
            onSettingsClick = {},
            onAssistantClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun DashboardEmptyPreview() {
    FridgeWiseTheme {
        DashboardContent(
            state = DashboardUiState(today = LocalDate.of(2026, 12, 8)),
            snackbarHostState = remember { SnackbarHostState() },
            onQueryChange = {},
            onStorageFilterChange = {},
            onStatusToggle = {},
            onClearFilters = {},
            onRetry = {},
            onDeleteItem = {},
            onItemClick = {},
            onAddClick = {},
            onSettingsClick = {},
            onAssistantClick = {},
        )
    }
}
