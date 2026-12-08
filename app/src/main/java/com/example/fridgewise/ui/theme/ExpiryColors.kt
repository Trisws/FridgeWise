package com.example.fridgewise.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.fridgewise.data.model.ExpiryStatus

/** Container/content color pair for one expiry status. */
@Immutable
data class StatusColors(val container: Color, val content: Color)

/** Extended color scheme for expiry statuses. Read via [FridgeWiseTheme.expiryColors]. */
@Immutable
data class ExpiryColors(
    val fresh: StatusColors,
    val soon: StatusColors,
    val today: StatusColors,
    val expired: StatusColors,
) {
    fun forStatus(status: ExpiryStatus): StatusColors = when (status) {
        ExpiryStatus.FRESH -> fresh
        ExpiryStatus.SOON -> soon
        ExpiryStatus.TODAY -> today
        ExpiryStatus.EXPIRED -> expired
    }
}

internal val LightExpiryColors = ExpiryColors(
    fresh = StatusColors(Color(0xFFE2F1E6), Color(0xFF1F6B42)),
    soon = StatusColors(Color(0xFFFCEFC7), Color(0xFF8A5A00)),
    today = StatusColors(Color(0xFFFFE8D4), Color(0xFFA3400B)),
    expired = StatusColors(Color(0xFFFDE4E2), Color(0xFFA1251C)),
)

internal val DarkExpiryColors = ExpiryColors(
    fresh = StatusColors(Color(0xFF173A26), Color(0xFF8FD3A8)),
    soon = StatusColors(Color(0xFF43330B), Color(0xFFF6C453)),
    today = StatusColors(Color(0xFF4A2A12), Color(0xFFFFC08F)),
    expired = StatusColors(Color(0xFF4A1D1A), Color(0xFFFFB4AB)),
)

/** Segment colors of the stacked status bar in the summary card (same in light and dark). */
object SummaryBarColors {
    val fresh = Color(0xFF8FD3A8)
    val soon = Color(0xFFF6C453)
    val today = Color(0xFFFB923C)
    val expired = Color(0xFFF87171)

    fun forStatus(status: ExpiryStatus): Color = when (status) {
        ExpiryStatus.FRESH -> fresh
        ExpiryStatus.SOON -> soon
        ExpiryStatus.TODAY -> today
        ExpiryStatus.EXPIRED -> expired
    }
}

internal val LocalExpiryColors = staticCompositionLocalOf { LightExpiryColors }
