package com.example.fridgewise.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.example.fridgewise.R
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme

/** Single-select storage filter: Tất cả / Ngăn mát / Ngăn đông. `null` = all. */
@Composable
fun StorageFilterChips(
    selected: StorageLocation?,
    onSelect: (StorageLocation?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.storage_all)) },
        )
        StorageLocation.entries.forEach { location ->
            FilterChip(
                selected = selected == location,
                onClick = { onSelect(location) },
                label = { Text(stringResource(location.labelRes())) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(location.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun StorageFilterChipsPreview() {
    FridgeWiseTheme {
        Surface {
            var selected by remember { mutableStateOf<StorageLocation?>(StorageLocation.FRIDGE) }
            StorageFilterChips(selected, { selected = it }, Modifier.padding(Dimens.md))
        }
    }
}
