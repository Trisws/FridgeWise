package com.example.fridgewise.ui.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import java.util.Locale

val VIETNAMESE_LOCALE: Locale = Locale.forLanguageTag("vi-VN")

/**
 * Renders [content] with Vietnamese resources and locale, whatever the device language is.
 *
 * Material components such as the date picker take their labels, weekday and month names from the
 * device locale, which made the picker English on non-Vietnamese devices (NFR-2). Wrap only the
 * components that need it; the rest of the app already has fixed Vietnamese strings.
 */
@Composable
fun ProvideVietnameseLocale(content: @Composable () -> Unit) {
    val base = LocalContext.current
    val deviceConfig = LocalConfiguration.current
    val localized = remember(base, deviceConfig) {
        val config = Configuration(deviceConfig).apply { setLocale(VIETNAMESE_LOCALE) }
        base.createConfigurationContext(config)
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalResources provides localized.resources,
        LocalConfiguration provides localized.resources.configuration,
        content = content,
    )
}
