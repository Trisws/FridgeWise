package com.example.fridgewise.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import kotlin.math.abs

/**
 * Trailing expiry info of a list row: status icon + relative time in the status color (never color
 * alone), and optionally the short expiry date under it.
 *
 * @param daysLeft expiry date minus today; negative when expired.
 * @param expiryText short formatted date, e.g. "09/12"; omitted when null.
 */
@Composable
fun ExpiryBadge(
    status: ExpiryStatus,
    daysLeft: Int,
    modifier: Modifier = Modifier,
    expiryText: String? = null,
) {
    val colors = FridgeWiseTheme.expiryColors.forStatus(status)
    val label = expiryLabel(status, daysLeft)
    val description = expiryContentDescription(status, daysLeft)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.xs),
        ) {
            Icon(
                painter = painterResource(status.iconRes()),
                contentDescription = null,
                tint = colors.content,
                modifier = Modifier.size(14.dp),
            )
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = colors.content, maxLines = 1)
        }
        if (expiryText != null) {
            Text(
                text = stringResource(R.string.food_expiry_date, expiryText),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun expiryLabel(status: ExpiryStatus, daysLeft: Int): String = when (status) {
    ExpiryStatus.FRESH -> stringResource(R.string.expiry_fresh, daysLeft)
    ExpiryStatus.SOON -> stringResource(R.string.expiry_soon, daysLeft)
    ExpiryStatus.TODAY -> stringResource(R.string.expiry_today)
    ExpiryStatus.EXPIRED -> stringResource(R.string.expiry_expired, abs(daysLeft))
}

/** Status and days for screen readers, e.g. "Sắp hết hạn, Còn 2 ngày". */
@Composable
internal fun expiryContentDescription(status: ExpiryStatus, daysLeft: Int): String =
    "${stringResource(status.descriptionRes())}, ${expiryLabel(status, daysLeft)}"

@DrawableRes
internal fun ExpiryStatus.iconRes(): Int = when (this) {
    ExpiryStatus.FRESH -> R.drawable.ic_check_circle
    ExpiryStatus.SOON -> R.drawable.ic_schedule
    ExpiryStatus.TODAY -> R.drawable.ic_today
    ExpiryStatus.EXPIRED -> R.drawable.ic_warning
}

internal fun ExpiryStatus.descriptionRes(): Int = when (this) {
    ExpiryStatus.FRESH -> R.string.cd_status_fresh
    ExpiryStatus.SOON -> R.string.cd_status_soon
    ExpiryStatus.TODAY -> R.string.cd_status_today
    ExpiryStatus.EXPIRED -> R.string.cd_status_expired
}

@PreviewLightDark
@Composable
private fun ExpiryBadgePreview() {
    FridgeWiseTheme {
        Surface {
            Column(Modifier.padding(Dimens.md), verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                ExpiryBadge(ExpiryStatus.FRESH, daysLeft = 10, expiryText = "17/12")
                ExpiryBadge(ExpiryStatus.SOON, daysLeft = 2, expiryText = "09/12")
                ExpiryBadge(ExpiryStatus.TODAY, daysLeft = 0, expiryText = "07/12")
                ExpiryBadge(ExpiryStatus.EXPIRED, daysLeft = -3, expiryText = "04/12")
            }
        }
    }
}
