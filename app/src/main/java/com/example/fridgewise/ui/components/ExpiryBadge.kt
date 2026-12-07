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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import kotlin.math.abs

/**
 * Pill showing an item's expiry status as icon + text + color (never color alone).
 *
 * @param daysLeft expiry date minus today; negative when expired.
 */
@Composable
fun ExpiryBadge(
    status: ExpiryStatus,
    daysLeft: Int,
    modifier: Modifier = Modifier,
) {
    val colors = FridgeWiseTheme.expiryColors.forStatus(status)
    val label = expiryLabel(status, daysLeft)
    val statusDescription = stringResource(status.descriptionRes())
    Surface(
        modifier = modifier.semantics { contentDescription = "$statusDescription, $label" },
        shape = MaterialTheme.shapes.small,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.sm, vertical = Dimens.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.xs),
        ) {
            Icon(
                painter = painterResource(status.iconRes()),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium)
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
                ExpiryBadge(ExpiryStatus.FRESH, daysLeft = 10)
                ExpiryBadge(ExpiryStatus.SOON, daysLeft = 2)
                ExpiryBadge(ExpiryStatus.TODAY, daysLeft = 0)
                ExpiryBadge(ExpiryStatus.EXPIRED, daysLeft = -3)
            }
        }
    }
}
