package com.example.fridgewise.ui.screens.form

import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryCalculator
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.components.EmptyState
import com.example.fridgewise.ui.components.ProvideVietnameseLocale
import com.example.fridgewise.ui.components.VIETNAMESE_LOCALE
import com.example.fridgewise.ui.components.expiryLabel
import com.example.fridgewise.ui.components.formatDate
import com.example.fridgewise.ui.components.iconRes
import com.example.fridgewise.ui.components.labelRes
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.viewmodels.FoodFormErrors
import com.example.fridgewise.ui.viewmodels.FoodFormEvent
import com.example.fridgewise.ui.viewmodels.FoodFormUiState
import com.example.fridgewise.ui.viewmodels.FoodFormViewModel
import com.example.fridgewise.ui.viewmodels.FormError
import com.example.fridgewise.ui.viewmodels.QuickExpiry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Stateful add/edit-food screen: wires [FoodFormViewModel] state and events to [FoodFormContent]. */
@Composable
fun FoodFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: FoodFormViewModel = viewModel(factory = FoodFormViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                FoodFormEvent.Saved -> onSaved()
                FoodFormEvent.ShowError ->
                    snackbarHostState.showSnackbar(resources.getString(R.string.save_failed))
            }
        }
    }

    FoodFormContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onQuantityChange = viewModel::onQuantityChange,
        onQuantityDecrement = viewModel::onQuantityDecrement,
        onQuantityIncrement = viewModel::onQuantityIncrement,
        onUnitChange = viewModel::onUnitChange,
        onPurchaseDateChange = viewModel::onPurchaseDateChange,
        onExpiryDateChange = viewModel::onExpiryDateChange,
        onQuickExpiry = viewModel::onQuickExpiry,
        onStorageChange = viewModel::onStorageChange,
        onPriceChange = viewModel::onPriceChange,
        onSave = viewModel::save,
    )
}

/** Stateless form UI (S2 in docs/02-ux-ui.md, redesigned in docs/07-redesign-research.md). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodFormContent(
    state: FoodFormUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onQuantityDecrement: () -> Unit,
    onQuantityIncrement: () -> Unit,
    onUnitChange: (FoodUnit) -> Unit,
    onPurchaseDateChange: (LocalDate) -> Unit,
    onExpiryDateChange: (LocalDate) -> Unit,
    onQuickExpiry: (QuickExpiry) -> Unit,
    onStorageChange: (StorageLocation) -> Unit,
    onPriceChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val focusManager = LocalFocusManager.current
    val showForm = !(state.isLoading || state.notFound || state.loadError)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isEditing) R.string.form_title_edit else R.string.form_title_add))
                },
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
        bottomBar = { if (showForm) SaveBar(enabled = !state.isSaving, onSave = onSave) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (!showForm) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator()
                } else {
                    EmptyState(
                        icon = R.drawable.ic_warning,
                        title = stringResource(if (state.loadError) R.string.load_error_title else R.string.detail_not_found),
                        message = if (state.loadError) stringResource(R.string.load_error_message) else "",
                        actionLabel = stringResource(R.string.action_back_to_list),
                        onAction = onBack,
                    )
                }
            }
            return@Scaffold
        }
        Column(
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormCard {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    label = { Text(stringResource(R.string.field_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    isError = state.errors.name != null,
                    supportingText = errorText(state.errors.name),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                    OutlinedTextField(
                        value = state.quantityText,
                        onValueChange = onQuantityChange,
                        modifier = Modifier.weight(3f),
                        shape = MaterialTheme.shapes.medium,
                        label = { Text(stringResource(R.string.field_quantity)) },
                        leadingIcon = {
                            IconButton(onClick = onQuantityDecrement, enabled = state.canDecrementQuantity) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_remove),
                                    contentDescription = stringResource(R.string.cd_quantity_decrease),
                                )
                            }
                        },
                        trailingIcon = {
                            IconButton(onClick = onQuantityIncrement) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_add),
                                    contentDescription = stringResource(R.string.cd_quantity_increase),
                                )
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        isError = state.errors.quantity != null,
                        supportingText = errorText(state.errors.quantity),
                    )
                    UnitDropdown(
                        selected = state.unit,
                        onSelect = onUnitChange,
                        modifier = Modifier.weight(2f),
                    )
                }
            }

            FormCard {
                QuickExpiryChips(selected = state.quickExpiry, onSelect = onQuickExpiry)
                DateField(
                    label = stringResource(R.string.field_expiry_date),
                    date = state.expiryDate,
                    onDateSelected = onExpiryDateChange,
                    error = state.errors.expiry,
                    hint = state.expiryDate?.let {
                        expiryLabel(ExpiryCalculator.status(it, state.today), ExpiryCalculator.daysLeft(it, state.today))
                    },
                )
                PurchaseDateLine(date = state.purchaseDate, onDateSelected = onPurchaseDateChange)
            }

            FormCard {
                Text(
                    text = stringResource(R.string.field_storage),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StorageTiles(selected = state.storage, onSelect = onStorageChange)
            }

            FormCard {
                OutlinedTextField(
                    value = state.priceText,
                    onValueChange = onPriceChange,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    label = { Text(stringResource(R.string.field_price)) },
                    suffix = { Text(stringResource(R.string.price_suffix)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    isError = state.errors.price != null,
                    supportingText = errorText(state.errors.price),
                )
            }
        }
    }
}

/** White rounded group of related fields. */
@Composable
private fun FormCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.md),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}

/** Full-width save button pinned to the bottom, above the keyboard and the system bars. */
@Composable
private fun SaveBar(enabled: Boolean, onSave: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            ),
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Button(
                onClick = onSave,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.screenPadding, vertical = 12.dp)
                    .height(Dimens.buttonHeight),
            ) {
                Text(stringResource(R.string.action_save), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private val quickExpiryOptions = listOf(
    QuickExpiry.THREE_DAYS to R.string.quick_expiry_3_days,
    QuickExpiry.ONE_WEEK to R.string.quick_expiry_1_week,
    QuickExpiry.ONE_MONTH to R.string.quick_expiry_1_month,
)

/** "+3 ngày / +1 tuần / +1 tháng": sets expiry = today + offset; the matching chip is filled. */
@Composable
private fun QuickExpiryChips(selected: QuickExpiry?, onSelect: (QuickExpiry) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        quickExpiryOptions.forEach { (option, labelRes) ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(stringResource(labelRes)) },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

/** "Ngày mua: dd/MM/yyyy · Đổi": the button opens the purchase-date picker. */
@Composable
private fun PurchaseDateLine(date: LocalDate, onDateSelected: (LocalDate) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.purchase_date_line, formatDate(date)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { showPicker = true }) { Text(stringResource(R.string.action_change)) }
    }
    if (showPicker) {
        VietnameseDatePickerDialog(
            date = date,
            onDateSelected = onDateSelected,
            onDismiss = { showPicker = false },
        )
    }
}

/** Two large radio tiles (icon + label) for the storage location. */
@Composable
private fun StorageTiles(selected: StorageLocation, onSelect: (StorageLocation) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StorageLocation.entries.forEach { location ->
            val isSelected = selected == location
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(location) }),
                shape = MaterialTheme.shapes.medium,
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    if (isSelected) 2.dp else 1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.xs),
                ) {
                    Icon(painter = painterResource(location.iconRes()), contentDescription = null)
                    Text(text = stringResource(location.labelRes()), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(
    selected: FoodUnit,
    onSelect: (FoodUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = stringResource(selected.labelRes()),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            label = { Text(stringResource(R.string.field_unit)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FoodUnit.entries.forEach { unit ->
                DropdownMenuItem(
                    text = { Text(stringResource(unit.labelRes())) },
                    onClick = {
                        onSelect(unit)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Read-only field that opens a Material 3 date picker; the whole field is the click target. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    label: String,
    date: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    error: FormError? = null,
    hint: String? = null,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val pickDateLabel = stringResource(R.string.cd_pick_date)

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = date?.let { formatDate(it) }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.date_placeholder)) },
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar),
                        contentDescription = pickDateLabel,
                    )
                }
            },
            shape = MaterialTheme.shapes.medium,
            isError = error != null,
            supportingText = errorText(error) ?: hint?.let { { Text(it) } },
            // The inner text field consumes taps even when read-only, so observe them on the Initial pass.
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(pass = PointerEventPass.Initial)
                        val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                        if (up != null) showPicker = true
                    }
                },
        )
    }

    if (showPicker) {
        VietnameseDatePickerDialog(
            date = date,
            onDateSelected = onDateSelected,
            onDismiss = { showPicker = false },
        )
    }
}

/** Material 3 date picker dialog with the Vietnamese calendar locale (see #13). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VietnameseDatePickerDialog(
    date: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberSaveable(saver = vietnameseDatePickerStateSaver()) {
        vietnameseDatePickerState(
            selectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            displayedMonthMillis = null,
            inputMode = false,
        )
    }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        onDateSelected(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    onDismiss()
                },
            ) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    ) {
        // A dialog is a separate window and re-provides the device locale, so the picker needs
        // the provider itself; its calendar locale comes from the state (see below).
        ProvideVietnameseLocale { DatePicker(state = pickerState) }
    }
}

// `rememberDatePickerState` has no locale parameter and takes the device's, so the state is built
// with the public factory instead and saved by hand to survive rotation and process death.
private fun vietnameseDatePickerState(
    selectedDateMillis: Long?,
    displayedMonthMillis: Long?,
    inputMode: Boolean,
) = DatePickerState(
    locale = VIETNAMESE_LOCALE,
    initialSelectedDateMillis = selectedDateMillis,
    initialDisplayedMonthMillis = displayedMonthMillis,
    yearRange = DatePickerDefaults.YearRange,
    initialDisplayMode = if (inputMode) DisplayMode.Input else DisplayMode.Picker,
)

private fun vietnameseDatePickerStateSaver(): Saver<DatePickerState, Any> = listSaver(
    save = { listOf(it.selectedDateMillis, it.displayedMonthMillis, it.displayMode == DisplayMode.Input) },
    restore = {
        vietnameseDatePickerState(
            selectedDateMillis = it[0] as Long?,
            displayedMonthMillis = it[1] as Long?,
            inputMode = it[2] as Boolean,
        )
    },
)

@StringRes
private fun FormError.messageRes(): Int = when (this) {
    FormError.NAME_REQUIRED -> R.string.error_name_required
    FormError.QUANTITY_INVALID -> R.string.error_quantity_invalid
    FormError.EXPIRY_REQUIRED -> R.string.error_expiry_required
    FormError.EXPIRY_BEFORE_PURCHASE -> R.string.error_expiry_before_purchase
    FormError.PRICE_INVALID -> R.string.error_price_invalid
}

@Composable
private fun errorText(error: FormError?): (@Composable () -> Unit)? =
    error?.let { { Text(stringResource(it.messageRes())) } }

@PreviewLightDark
@Composable
private fun FoodFormEmptyPreview() {
    FridgeWiseTheme {
        FoodFormContent(
            state = FoodFormUiState(purchaseDate = LocalDate.of(2026, 12, 7)),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onNameChange = {},
            onQuantityChange = {},
            onQuantityDecrement = {},
            onQuantityIncrement = {},
            onUnitChange = {},
            onPurchaseDateChange = {},
            onExpiryDateChange = {},
            onQuickExpiry = {},
            onStorageChange = {},
            onPriceChange = {},
            onSave = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun FoodFormErrorsPreview() {
    FridgeWiseTheme {
        FoodFormContent(
            state = FoodFormUiState(
                quantityText = "0",
                priceText = "abc",
                purchaseDate = LocalDate.of(2026, 12, 7),
                errors = FoodFormErrors(
                    name = FormError.NAME_REQUIRED,
                    quantity = FormError.QUANTITY_INVALID,
                    expiry = FormError.EXPIRY_REQUIRED,
                    price = FormError.PRICE_INVALID,
                ),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onNameChange = {},
            onQuantityChange = {},
            onQuantityDecrement = {},
            onQuantityIncrement = {},
            onUnitChange = {},
            onPurchaseDateChange = {},
            onExpiryDateChange = {},
            onQuickExpiry = {},
            onStorageChange = {},
            onPriceChange = {},
            onSave = {},
        )
    }
}
