package com.example.fridgewise.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.fridgewise.R

/** Be Vietnam Pro (OFL, see docs/licenses), bundled as a resource: designed for Vietnamese diacritics. */
val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
)

private val Base = Typography()

private fun TextStyle.brand(weight: FontWeight? = null) =
    copy(fontFamily = BeVietnamPro, fontWeight = weight ?: fontWeight)

/** M3 default scale in Be Vietnam Pro with a few weights tuned. */
val FridgeWiseTypography = Typography(
    displayLarge = Base.displayLarge.brand(),
    displayMedium = Base.displayMedium.brand(),
    displaySmall = Base.displaySmall.brand(FontWeight.Bold),
    headlineLarge = Base.headlineLarge.brand(FontWeight.Bold),
    headlineMedium = Base.headlineMedium.brand(FontWeight.SemiBold),
    headlineSmall = Base.headlineSmall.brand(FontWeight.SemiBold),
    titleLarge = Base.titleLarge.brand(FontWeight.SemiBold),
    titleMedium = Base.titleMedium.brand(FontWeight.SemiBold),
    titleSmall = Base.titleSmall.brand(FontWeight.Medium),
    bodyLarge = Base.bodyLarge.brand(),
    bodyMedium = Base.bodyMedium.brand(),
    bodySmall = Base.bodySmall.brand(),
    labelLarge = Base.labelLarge.brand(FontWeight.Medium),
    labelMedium = Base.labelMedium.brand(FontWeight.SemiBold),
    labelSmall = Base.labelSmall.brand(FontWeight.Medium),
)
