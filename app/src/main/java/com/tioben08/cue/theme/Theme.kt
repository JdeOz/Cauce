package com.tioben08.cue.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Cauce usa **exclusivamente tema oscuro** (FR-039) con la **paleta verde
 * semilla del prototipo del producto** (ver `design/project/app/tokens.css`).
 *
 * Aunque el clarify Q3 mencionó "Material You dynamic color", el design
 * del producto Cauce tiene su propia identidad visual (verde calmado);
 * dynamic color del wallpaper romperia esa identidad. Mantenemos paleta fija.
 */
@Composable
fun CueTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CauceDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
