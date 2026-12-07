package com.example.fridgewise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.IntrinsicSize
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme

/**
 * One food item in the dashboard list: status stripe, name, quantity + expiry date, storage icon
 * and [ExpiryBadge]. The whole row is one clickable, merged a11y node.
 *
 * @param expiryText already formatted date, e.g. "07/12/2026".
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
    val stripe = FridgeWiseTheme.expiryColors.forStatus(status).container
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .heightIn(min = Dimens.listRowMinHeight)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(Dimens.statusStripeWidth)
                    .fillMaxHeight()
                    .background(stripe),
            )
            Icon(
                painter = painterResource(storage.iconRes()),
                contentDescription = stringResource(storage.labelRes()),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Dimens.md).size(24.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Dimens.md, vertical = Dimens.sm),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$quantityText · ${stringResource(R.string.food_expiry_date, expiryText)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            ExpiryBadge(status = status, daysLeft = daysLeft)
            Spacer(Modifier.width(Dimens.md))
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
        Surface {
            Column(Modifier.padding(Dimens.md), verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                FoodItemRow("Sữa tươi", "1 chai", "07/12/2026", StorageLocation.FRIDGE, ExpiryStatus.TODAY, 0, {})
                FoodItemRow("Thịt bò", "500 g", "09/12/2026", StorageLocation.FREEZER, ExpiryStatus.SOON, 2, {})
                FoodItemRow("Trứng gà", "10 quả", "17/12/2026", StorageLocation.FRIDGE, ExpiryStatus.FRESH, 10, {})
                FoodItemRow("Sữa chua dâu rất rất dài tên", "4 hộp", "04/12/2026", StorageLocation.FRIDGE, ExpiryStatus.EXPIRED, -3, {})
            }
        }
    }
}
