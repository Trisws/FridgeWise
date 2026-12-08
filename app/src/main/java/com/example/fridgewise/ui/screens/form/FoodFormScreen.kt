package com.example.fridgewise.ui.screens.form

import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.R
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.components.EmptyState
import com.example.fridgewise.ui.components.ProvideVietnameseLocale
import com.example.fridgewise.ui.components.VIETNAMESE_LOCALE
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
        onUnitChange = viewModel::onUnitChange,
        onPurchaseDateChange = viewModel::onPurchaseDateChange,
        onExpiryDateChange = viewModel::onExpiryDateChange,
        onStorageChange = viewModel::onStorageChange,
        onPriceChange = viewModel::onPriceChange,
        onSave = viewModel::save,
    )
}

/** Stateless form UI (S2 in docs/02-ux-ui.md). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodFormContent(
    state: FoodFormUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onUnitChange: (FoodUnit) -> Unit,
    onPurchaseDateChange: (LocalDate) -> Unit,
    onExpiryDateChange: (LocalDate) -> Unit,
    onStorageChange: (StorageLocation) -> Unit,
    onPriceChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val focusManager = LocalFocusManager.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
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
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.isLoading || state.notFound || state.loadError) {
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
                .consumeWindowInsets(innerPadding)
                .imePadding()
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
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.field_quantity)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    isError = state.errors.quantity != null,
                    supportingText = errorText(state.errors.quantity),
                )
                UnitDropdown(
                    selected = state.unit,
                    onSelect = onUnitChange,
                    modifier = Modifier.weight(1f),
                )
            }

            DateField(
                label = stringResource(R.string.field_purchase_date),
                date = state.purchaseDate,
                onDateSelected = onPurchaseDateChange,
            )
            DateField(
                label = stringResource(R.string.field_expiry_date),
                date = state.expiryDate,
                onDateSelected = onExpiryDateChange,
                error = state.errors.expiry,
            )

            Text(
                text = stringResource(R.string.field_storage),
                style = MaterialTheme.typography.labelLarge,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = StorageLocation.entries
                options.forEachIndexed { index, location ->
                    SegmentedButton(
                        selected = state.storage == location,
                        onClick = { onStorageChange(location) },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        icon = {
                            SegmentedButtonDefaults.Icon(active = state.storage == location) {
                                Icon(
                                    painter = painterResource(location.iconRes()),
                                    contentDescription = null,
                                )
                            }
                        },
                        label = { Text(stringResource(location.labelRes())) },
                    )
                }
            }

            OutlinedTextField(
                value = state.priceText,
                onValueChange = onPriceChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.field_price)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                isError = state.errors.price != null,
                supportingText = errorText(state.errors.price),
            )

            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_save))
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
            isError = error != null,
            supportingText = errorText(error),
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
        val pickerState = rememberSaveable(saver = vietnameseDatePickerStateSaver()) {
            vietnameseDatePickerState(
                selectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
                displayedMonthMillis = null,
                inputMode = false,
            )
        }
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            onDateSelected(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showPicker = false
                    },
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            // A dialog is a separate window and re-provides the device locale, so the picker needs
            // the provider itself; its calendar locale comes from the state (see below).
            ProvideVietnameseLocale { DatePicker(state = pickerState) }
        }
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
            onUnitChange = {},
            onPurchaseDateChange = {},
            onExpiryDateChange = {},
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
            onUnitChange = {},
            onPurchaseDateChange = {},
            onExpiryDateChange = {},
            onStorageChange = {},
            onPriceChange = {},
            onSave = {},
        )
    }
}
