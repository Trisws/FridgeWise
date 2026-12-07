package com.example.fridgewise.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.fridgewise.R
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme

/** Tonal card with a big count and a label, used for the 4 dashboard counters. */
@Composable
fun SummaryCard(
    count: Int,
    label: String,
    @DrawableRes icon: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.clearAndSetSemantics { contentDescription = "$count $label" },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.md),
            verticalArrangement = Arrangement.spacedBy(Dimens.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 2)
        }
    }
}

@PreviewLightDark
@Composable
private fun SummaryCardPreview() {
    FridgeWiseTheme {
        val c = FridgeWiseTheme.expiryColors
        Surface {
            Column(Modifier.padding(Dimens.md), verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                    SummaryCard(
                        count = 12,
                        label = "Còn trong tủ",
                        icon = R.drawable.ic_fridge,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryCard(2, "Dùng hôm nay", R.drawable.ic_today, c.today.container, c.today.content, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                    SummaryCard(3, "Sắp hết hạn", R.drawable.ic_schedule, c.soon.container, c.soon.content, Modifier.weight(1f))
                    SummaryCard(1, "Hết hạn / cần dọn", R.drawable.ic_warning, c.expired.container, c.expired.content, Modifier.weight(1f))
                }
            }
        }
    }
}
