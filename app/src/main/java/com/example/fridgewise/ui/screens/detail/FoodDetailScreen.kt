package com.example.fridgewise.ui.screens.detail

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.components.EmptyState
import com.example.fridgewise.ui.components.ConfirmDialog
import com.example.fridgewise.ui.components.ExpiryBadge
import com.example.fridgewise.ui.components.expiryLabel
import com.example.fridgewise.ui.components.formatDate
import com.example.fridgewise.ui.components.priceText
import com.example.fridgewise.ui.components.labelRes
import com.example.fridgewise.ui.components.quantityText
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.viewmodels.FoodDetailEvent
import com.example.fridgewise.ui.viewmodels.FoodDetailUiState
import com.example.fridgewise.ui.viewmodels.FoodDetailViewModel
import java.time.LocalDate

/** Stateful detail screen: wires [FoodDetailViewModel] state and events to [FoodDetailContent]. */
@Composable
fun FoodDetailScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: FoodDetailViewModel = viewModel(factory = FoodDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showDeleteConfirm by viewModel.showDeleteConfirm.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                FoodDetailEvent.Deleted -> onDeleted()
                FoodDetailEvent.ShowError ->
                    snackbarHostState.showSnackbar(resources.getString(R.string.action_failed))
            }
        }
    }

    FoodDetailContent(
        state = state,
        showDeleteConfirm = showDeleteConfirm,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onEdit = onEdit,
        onDeleteClick = viewModel::requestDelete,
        onDeleteConfirm = viewModel::confirmDelete,
        onDeleteDismiss = viewModel::dismissDelete,
    )
}

/** Stateless detail UI (S3 in docs/02-ux-ui.md). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailContent(
    state: FoodDetailUiState,
    showDeleteConfirm: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    if (state is FoodDetailUiState.Content) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.cd_edit),
                            )
                        }
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.cd_delete),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when (state) {
            FoodDetailUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            FoodDetailUiState.NotFound -> Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = R.drawable.ic_warning,
                    title = stringResource(R.string.detail_not_found),
                    message = "",
                    actionLabel = stringResource(R.string.action_back_to_list),
                    onAction = onBack,
                )
            }

            FoodDetailUiState.Error -> Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = R.drawable.ic_warning,
                    title = stringResource(R.string.load_error_title),
                    message = stringResource(R.string.load_error_message),
                    actionLabel = stringResource(R.string.action_back_to_list),
                    onAction = onBack,
                )
            }

            is FoodDetailUiState.Content -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection) + Dimens.screenPadding,
                            top = innerPadding.calculateTopPadding() + Dimens.sm,
                            end = innerPadding.calculateEndPadding(layoutDirection) + Dimens.screenPadding,
                            bottom = innerPadding.calculateBottomPadding() + Dimens.md,
                        ),
                    ),
                verticalArrangement = Arrangement.spacedBy(Dimens.md),
            ) {
                DetailBody(state)
            }
        }
    }

    if (showDeleteConfirm && state is FoodDetailUiState.Content) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm_title, state.item.name),
            message = stringResource(R.string.delete_confirm_message),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = onDeleteConfirm,
            onDismiss = onDeleteDismiss,
        )
    }
}

@Composable
private fun DetailBody(state: FoodDetailUiState.Content) {
    val item = state.item
    Text(
        text = item.name,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
    ExpiryBadge(status = state.status, daysLeft = state.daysLeft)

    DetailRow(stringResource(R.string.detail_quantity), quantityText(item.quantity, item.unit))
    DetailRow(stringResource(R.string.detail_purchase_date), formatDate(item.purchaseDate))
    DetailRow(stringResource(R.string.detail_expiry_date), formatDate(item.expiryDate))
    DetailRow(stringResource(R.string.detail_days_left), expiryLabel(state.status, state.daysLeft))
    DetailRow(stringResource(R.string.detail_storage), stringResource(item.storage.labelRes()))
    DetailRow(
        stringResource(R.string.detail_price),
        item.priceVnd?.let { priceText(it) } ?: stringResource(R.string.detail_no_price),
    )
}

/** Label/value pair merged into one TalkBack node. */
@Composable
private fun DetailRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = Dimens.md),
        )
    }
}

private val previewItem = FoodItem(
    id = 1,
    name = "Sữa tươi",
    quantity = 1.0,
    unit = FoodUnit.BOTTLE,
    purchaseDate = LocalDate.of(2026, 12, 5),
    expiryDate = LocalDate.of(2026, 12, 9),
    storage = StorageLocation.FRIDGE,
    priceVnd = 32_000,
    createdAt = 0,
)

@PreviewLightDark
@Composable
private fun FoodDetailContentPreview() {
    FridgeWiseTheme {
        Surface {
            FoodDetailContent(
                state = FoodDetailUiState.Content(previewItem, ExpiryStatus.SOON, daysLeft = 2),
                showDeleteConfirm = false,
                snackbarHostState = remember { SnackbarHostState() },
                onBack = {},
                onEdit = {},
                onDeleteClick = {},
                onDeleteConfirm = {},
                onDeleteDismiss = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun FoodDetailNotFoundPreview() {
    FridgeWiseTheme {
        Surface {
            FoodDetailContent(
                state = FoodDetailUiState.NotFound,
                showDeleteConfirm = false,
                snackbarHostState = remember { SnackbarHostState() },
                onBack = {},
                onEdit = {},
                onDeleteClick = {},
                onDeleteConfirm = {},
                onDeleteDismiss = {},
            )
        }
    }
}
