package com.example.fridgewise.ui.theme

import androidx.compose.ui.unit.dp

/** Spacing and sizing tokens on an 8 dp grid. See docs/02-ux-ui.md §4.3. */
object Dimens {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp

    val screenPadding = md
    val minTouchTarget = 48.dp
    val listRowMinHeight = 72.dp
    val statusStripeWidth = 4.dp

    /** Extra bottom list padding so the FAB never covers the last row. */
    val fabClearance = 88.dp
}
