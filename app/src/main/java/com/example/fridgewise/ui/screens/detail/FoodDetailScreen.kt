package com.example.fridgewise.ui.screens.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.components.ConfirmDialog
import com.example.fridgewise.ui.components.EmptyState
import com.example.fridgewise.ui.components.FoodAvatar
import com.example.fridgewise.ui.components.descriptionRes
import com.example.fridgewise.ui.components.expiryContentDescription
import com.example.fridgewise.ui.components.formatDate
import com.example.fridgewise.ui.components.iconRes
import com.example.fridgewise.ui.components.labelRes
import com.example.fridgewise.ui.components.priceText
import com.example.fridgewise.ui.components.quantityText
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.viewmodels.FoodDetailEvent
import com.example.fridgewise.ui.viewmodels.FoodDetailUiState
import com.example.fridgewise.ui.viewmodels.FoodDetailViewModel
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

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

/** Stateless detail UI (S3 in docs/02-ux-ui.md, redesigned in docs/07-redesign-research.md). */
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
        containerColor = MaterialTheme.colorScheme.background,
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (state is FoodDetailUiState.Content) ActionBar(onEdit = onEdit, onUsedUp = onDeleteClick)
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

/** "Sửa" (outlined) and "Đã dùng hết" (filled, opens the delete confirmation). */
@Composable
private fun ActionBar(onEdit: () -> Unit, onUsedUp: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            ),
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).height(Dimens.buttonHeight),
                ) {
                    Icon(painterResource(R.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.action_edit),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = Dimens.sm),
                    )
                }
                Button(
                    onClick = onUsedUp,
                    modifier = Modifier.weight(1f).height(Dimens.buttonHeight),
                ) {
                    Text(stringResource(R.string.action_used_up), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun DetailBody(state: FoodDetailUiState.Content) {
    HeroCard(state)
    InfoCard(state.item)
}

/** Status-colored card: avatar, name, status, days left, expiry date and shelf-life progress. */
@Composable
private fun HeroCard(state: FoodDetailUiState.Content) {
    val item = state.item
    val colors = FridgeWiseTheme.expiryColors.forStatus(state.status)
    val overlay = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FoodAvatar(
                    name = item.name,
                    containerColor = overlay,
                    contentColor = colors.content,
                    size = 56.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(
                            R.string.food_row_detail,
                            quantityText(item.quantity, item.unit),
                            stringResource(item.storage.labelRes()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            val description = expiryContentDescription(state.status, state.daysLeft)
            Row(
                modifier = Modifier
                    .background(overlay, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clearAndSetSemantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(state.status.iconRes()), contentDescription = null, modifier = Modifier.size(16.dp))
                Text(stringResource(state.status.descriptionRes()), style = MaterialTheme.typography.labelLarge)
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = heroDaysText(state.status, state.daysLeft), style = MaterialTheme.typography.displaySmall)
                Text(
                    text = stringResource(R.string.detail_expiry_hero, formatDate(item.expiryDate)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(colors.content.copy(alpha = 0.2f))
                        .clearAndSetSemantics {},
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(state.shelfLifeProgress)
                            .height(8.dp)
                            .background(colors.content, CircleShape),
                    )
                }
                Text(
                    text = stringResource(R.string.detail_shelf_life, (state.shelfLifeProgress * 100).roundToInt()),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun heroDaysText(status: ExpiryStatus, daysLeft: Int): String = when (status) {
    ExpiryStatus.FRESH, ExpiryStatus.SOON -> stringResource(R.string.detail_days_left_hero, daysLeft)
    ExpiryStatus.TODAY -> stringResource(R.string.expiry_today)
    ExpiryStatus.EXPIRED -> stringResource(R.string.expiry_expired, abs(daysLeft))
}

/** Quantity, dates, storage and price as label/value rows in one white card. */
@Composable
private fun InfoCard(item: FoodItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = Dimens.md)) {
            DetailRow(stringResource(R.string.detail_quantity), quantityText(item.quantity, item.unit))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DetailRow(stringResource(R.string.detail_purchase_date), formatDate(item.purchaseDate))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DetailRow(stringResource(R.string.detail_expiry_date), formatDate(item.expiryDate))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DetailRow(stringResource(R.string.detail_storage), stringResource(item.storage.labelRes()))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DetailRow(
                stringResource(R.string.detail_price),
                item.priceVnd?.let { priceText(it) } ?: stringResource(R.string.detail_no_price),
            )
        }
    }
}

/** Label/value pair merged into one TalkBack node. */
@Composable
private fun DetailRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 14.dp),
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
            style = MaterialTheme.typography.titleSmall,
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
                state = FoodDetailUiState.Content(previewItem, ExpiryStatus.SOON, daysLeft = 2, shelfLifeProgress = 0.5f),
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
private fun FoodDetailExpiredPreview() {
    FridgeWiseTheme {
        Surface {
            FoodDetailContent(
                state = FoodDetailUiState.Content(previewItem, ExpiryStatus.EXPIRED, daysLeft = -1, shelfLifeProgress = 1f),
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
