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
    fresh = StatusColors(Color(0xFFC8F0CC), Color(0xFF0B3D17)),
    soon = StatusColors(Color(0xFFFFE08A), Color(0xFF3D2E00)),
    today = StatusColors(Color(0xFFFFD0B0), Color(0xFF4A1F00)),
    expired = StatusColors(Color(0xFFFFDAD6), Color(0xFF410002)),
)

internal val DarkExpiryColors = ExpiryColors(
    fresh = StatusColors(Color(0xFF1E4D2A), Color(0xFFB7F0BF)),
    soon = StatusColors(Color(0xFF574400), Color(0xFFFFE08A)),
    today = StatusColors(Color(0xFF6E3A12), Color(0xFFFFD0B0)),
    expired = StatusColors(Color(0xFF93000A), Color(0xFFFFDAD6)),
)

internal val LocalExpiryColors = staticCompositionLocalOf { LightExpiryColors }
