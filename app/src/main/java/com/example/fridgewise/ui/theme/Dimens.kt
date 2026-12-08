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
    val avatarSize = 40.dp
    val iconButtonSize = 44.dp
    val searchHeight = 48.dp
    val buttonHeight = 52.dp

    /** Extra bottom list padding so the FAB never covers the last row. */
    val fabClearance = 88.dp
}
