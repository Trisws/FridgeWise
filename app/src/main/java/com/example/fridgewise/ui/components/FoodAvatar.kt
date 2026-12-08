package com.example.fridgewise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.fridgewise.ui.theme.Dimens

/** Rounded square showing the first letter of a food's name. Decorative: hidden from accessibility. */
@Composable
fun FoodAvatar(
    name: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.avatarSize,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(containerColor, MaterialTheme.shapes.medium)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = avatarInitial(name),
            style = if (size > 48.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            color = contentColor,
        )
    }
}
