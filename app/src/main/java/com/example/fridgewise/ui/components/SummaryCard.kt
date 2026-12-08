package com.example.fridgewise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus
import com.example.fridgewise.data.model.InventorySummary
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.theme.SummaryBarColors

/**
 * Dashboard summary: total in stock, items needing attention, a stacked status bar and three tappable
 * counts (today / soon / expired) that toggle the status filter. Every number keeps the
 * content description "<n> <label>" (labels from the summary_* strings).
 */
@Composable
fun SummaryCard(
    summary: InventorySummary,
    selectedStatus: ExpiryStatus?,
    onStatusClick: (ExpiryStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val attention = summary.today + summary.soon + summary.expired
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = summaryContainerColor(),
            contentColor = summaryContentColor(),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.md),
        ) {
            val totalDescription = "${summary.inStock} ${stringResource(R.string.summary_in_stock)}"
            Row(
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = totalDescription },
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = summary.inStock.toString(),
                    style = MaterialTheme.typography.displaySmall,
                )
                Text(
                    text = stringResource(R.string.summary_total_label),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(start = Dimens.sm, bottom = 6.dp),
                )
                if (attention > 0) {
                    Text(
                        text = stringResource(R.string.summary_attention, attention),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            StatusBar(summary)

            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                StatusCount(
                    status = ExpiryStatus.TODAY,
                    count = summary.today,
                    description = stringResource(R.string.summary_today),
                    label = stringResource(R.string.summary_today_short),
                    selected = selectedStatus == ExpiryStatus.TODAY,
                    onClick = { onStatusClick(ExpiryStatus.TODAY) },
                    modifier = Modifier.weight(1f),
                )
                StatusCount(
                    status = ExpiryStatus.SOON,
                    count = summary.soon,
                    description = stringResource(R.string.summary_soon),
                    label = stringResource(R.string.summary_soon),
                    selected = selectedStatus == ExpiryStatus.SOON,
                    onClick = { onStatusClick(ExpiryStatus.SOON) },
                    modifier = Modifier.weight(1f),
                )
                StatusCount(
                    status = ExpiryStatus.EXPIRED,
                    count = summary.expired,
                    description = stringResource(R.string.summary_expired),
                    label = stringResource(R.string.summary_expired_short),
                    selected = selectedStatus == ExpiryStatus.EXPIRED,
                    onClick = { onStatusClick(ExpiryStatus.EXPIRED) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Stacked bar of the four statuses, segment weight = count; hidden when there is nothing to show. */
@Composable
private fun StatusBar(summary: InventorySummary) {
    val fresh = summary.inStock - summary.today - summary.soon
    val segments = listOf(
        fresh to SummaryBarColors.fresh,
        summary.soon to SummaryBarColors.soon,
        summary.today to SummaryBarColors.today,
        summary.expired to SummaryBarColors.expired,
    ).filter { it.first > 0 }
    if (segments.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { (count, color) ->
            Box(Modifier.weight(count.toFloat()).height(8.dp).background(color))
        }
    }
}

// In dark mode `primary` is a light green that matches the "fresh" bar segment, so the card
// switches to the dark primary container there and keeps the deep green in light mode.
@Composable
private fun summaryContainerColor(): Color =
    if (isDarkSurface()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary

@Composable
private fun summaryContentColor(): Color =
    if (isDarkSurface()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary

@Composable
private fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
private fun StatusCount(
    status: ExpiryStatus,
    count: Int,
    description: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onPrimary = summaryContentColor()
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            // Selection is an outline, not a stronger fill: a brighter fill drops the label below 4.5:1.
            .background(onPrimary.copy(alpha = 0.12f))
            .then(
                if (selected) Modifier.border(2.dp, onPrimary, MaterialTheme.shapes.large) else Modifier,
            )
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = "$count $description"
                role = Role.Button
                this.selected = selected
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).background(SummaryBarColors.forStatus(status), CircleShape))
            Text(text = count.toString(), style = MaterialTheme.typography.titleLarge)
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@PreviewLightDark
@Composable
private fun SummaryCardPreview() {
    FridgeWiseTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(Dimens.md), verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
                SummaryCard(InventorySummary(inStock = 12, today = 2, soon = 3, expired = 1), null, {})
                SummaryCard(
                    InventorySummary(inStock = 12, today = 2, soon = 3, expired = 1),
                    ExpiryStatus.SOON,
                    {},
                )
                SummaryCard(InventorySummary(inStock = 0, today = 0, soon = 0, expired = 0), null, {})
            }
        }
    }
}
