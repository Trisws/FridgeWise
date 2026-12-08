package com.example.fridgewise.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme

/**
 * One food item in the dashboard list: letter avatar on the status color, name, quantity + storage,
 * and [ExpiryBadge] (relative time + short expiry date). The whole row is one clickable, merged a11y node.
 *
 * @param expiryText short formatted date, e.g. "07/12".
 */
@Composable
fun FoodItemRow(
    name: String,
    quantityText: String,
    expiryText: String,
    storage: StorageLocation,
    status: ExpiryStatus,
    daysLeft: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FridgeWiseTheme.expiryColors.forStatus(status)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .heightIn(min = Dimens.minTouchTarget)
                .padding(horizontal = Dimens.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FoodAvatar(name = name, containerColor = colors.container, contentColor = colors.content)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.food_row_detail, quantityText, stringResource(storage.labelRes())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ExpiryBadge(status = status, daysLeft = daysLeft, expiryText = expiryText)
        }
    }
}

internal fun StorageLocation.iconRes(): Int = when (this) {
    StorageLocation.FRIDGE -> R.drawable.ic_fridge
    StorageLocation.FREEZER -> R.drawable.ic_freezer
}

internal fun StorageLocation.labelRes(): Int = when (this) {
    StorageLocation.FRIDGE -> R.string.storage_fridge
    StorageLocation.FREEZER -> R.string.storage_freezer
}

@PreviewLightDark
@Composable
private fun FoodItemRowPreview() {
    FridgeWiseTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(Dimens.md), verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                FoodItemRow("Sữa tươi", "1 chai", "07/12", StorageLocation.FRIDGE, ExpiryStatus.TODAY, 0, {})
                FoodItemRow("Thịt bò", "500 g", "09/12", StorageLocation.FREEZER, ExpiryStatus.SOON, 2, {})
                FoodItemRow("Trứng gà", "10 quả", "17/12", StorageLocation.FRIDGE, ExpiryStatus.FRESH, 10, {})
                FoodItemRow("Sữa chua dâu rất rất dài tên", "4 hộp", "04/12", StorageLocation.FRIDGE, ExpiryStatus.EXPIRED, -3, {})
            }
        }
    }
}
