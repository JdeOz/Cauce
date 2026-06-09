package com.tioben08.cue.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Cauce usa **exclusivamente tema oscuro** (FR-039) y **Material You dynamic color
 * derivado del wallpaper** del usuario (FR-040). No hay versión clara ni switch
 * de tema. Cuando dynamic color no está disponible (no debería pasar en minSdk 34),
 * cae al `darkColorScheme` default de Material 3 como fallback inocuo.
 */
private val FallbackDarkScheme = darkColorScheme()

@Composable
fun CueTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    // minSdk 34 ⇒ dynamic color siempre disponible.
    val colorScheme = runCatching { dynamicDarkColorScheme(context) }.getOrDefault(FallbackDarkScheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
