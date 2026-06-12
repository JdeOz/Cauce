package com.tioben08.cue.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Paleta del prototipo Cauce — semilla verde, esquema oscuro.
 *
 * Valores extraídos de `design/project/app/tokens.css`. Los IDs nominales son
 * Material 3 (colorScheme.*) — la app **no** usa `dynamicDarkColorScheme`
 * para respetar la identidad visual del producto.
 */
private val CauceGreen80 = Color(0xFF84DB9A)
private val CauceGreen20 = Color(0xFF00391F)
private val CauceGreen30 = Color(0xFF00522F)
private val CauceGreen90 = Color(0xFFA0F7B5)

private val CauceSecondary80 = Color(0xFFB8CCB7)
private val CauceSecondary20 = Color(0xFF233425)
private val CauceSecondary30 = Color(0xFF394B3A)
private val CauceSecondary90 = Color(0xFFD4E8D2)

private val CauceTeal80 = Color(0xFFA0CED8)
private val CauceTeal20 = Color(0xFF00363E)
private val CauceTeal30 = Color(0xFF1E4D55)
private val CauceTeal90 = Color(0xFFBCEBF4)

private val CauceError80 = Color(0xFFFFB4AB)
private val CauceError20 = Color(0xFF690005)
private val CauceError30 = Color(0xFF93000A)
private val CauceError90 = Color(0xFFFFDAD6)

private val CauceSurface = Color(0xFF0F140F)
private val CauceOnSurface = Color(0xFFE0E4DB)
private val CauceOnSurfaceVariant = Color(0xFFBFC9BD)
private val CauceOutline = Color(0xFF899489)
private val CauceOutlineVariant = Color(0xFF404A40)

private val CauceSurfaceDim = Color(0xFF0F140F)
private val CauceSurfaceBright = Color(0xFF353A33)
private val CauceSurfaceContainerLowest = Color(0xFF090F0A)
private val CauceSurfaceContainerLow = Color(0xFF171D17)
private val CauceSurfaceContainer = Color(0xFF1B211B)
private val CauceSurfaceContainerHigh = Color(0xFF262C25)
private val CauceSurfaceContainerHighest = Color(0xFF303630)

private val CauceInverseSurface = Color(0xFFE0E4DB)
private val CauceInverseOnSurface = Color(0xFF2D322C)

val CauceDarkColorScheme = darkColorScheme(
    primary = CauceGreen80,
    onPrimary = CauceGreen20,
    primaryContainer = CauceGreen30,
    onPrimaryContainer = CauceGreen90,
    secondary = CauceSecondary80,
    onSecondary = CauceSecondary20,
    secondaryContainer = CauceSecondary30,
    onSecondaryContainer = CauceSecondary90,
    tertiary = CauceTeal80,
    onTertiary = CauceTeal20,
    tertiaryContainer = CauceTeal30,
    onTertiaryContainer = CauceTeal90,
    error = CauceError80,
    onError = CauceError20,
    errorContainer = CauceError30,
    onErrorContainer = CauceError90,
    background = CauceSurface,
    onBackground = CauceOnSurface,
    surface = CauceSurface,
    onSurface = CauceOnSurface,
    surfaceVariant = CauceSurfaceContainerHigh,
    onSurfaceVariant = CauceOnSurfaceVariant,
    surfaceTint = CauceGreen80,
    inverseSurface = CauceInverseSurface,
    inverseOnSurface = CauceInverseOnSurface,
    outline = CauceOutline,
    outlineVariant = CauceOutlineVariant,
    surfaceDim = CauceSurfaceDim,
    surfaceBright = CauceSurfaceBright,
    surfaceContainerLowest = CauceSurfaceContainerLowest,
    surfaceContainerLow = CauceSurfaceContainerLow,
    surfaceContainer = CauceSurfaceContainer,
    surfaceContainerHigh = CauceSurfaceContainerHigh,
    surfaceContainerHighest = CauceSurfaceContainerHighest,
)
