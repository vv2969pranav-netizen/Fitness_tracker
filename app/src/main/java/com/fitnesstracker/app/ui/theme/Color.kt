package com.fitnesstracker.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TelemetryColorPalette(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentOn: Color,
    val positive: Color,
    val danger: Color,
    val isDark: Boolean,
)

val DarkTelemetryPalette = TelemetryColorPalette(
    background = Color(0xFF0F1115),
    surface = Color(0xFF161920),
    surfaceRaised = Color(0xFF1E222B),
    hairline = Color(0xFF282D38),
    textPrimary = Color(0xFFECEFF4),
    textSecondary = Color(0xFF9AA3B2),
    textMuted = Color(0xFF697386),
    accent = Color(0xFFA34E18),
    accentOn = Color(0xFFF7F8FA),
    positive = Color(0xFF3E9E6E),
    danger = Color(0xFFC94A4A),
    isDark = true,
)

val LightUtilitarianPalette = TelemetryColorPalette(
    background = Color(0xFFF4F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFE9ECF0),
    hairline = Color(0xFFD5DAE2),
    textPrimary = Color(0xFF14171D),
    textSecondary = Color(0xFF4E5766),
    textMuted = Color(0xFF7A8496),
    accent = Color(0xFF8A3F12),
    accentOn = Color(0xFFFFFFFF),
    positive = Color(0xFF247A4E),
    danger = Color(0xFFC43C3C),
    isDark = false,
)

val LocalTelemetryColors = staticCompositionLocalOf { DarkTelemetryPalette }

val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkTelemetryPalette.accent,
    onPrimary = DarkTelemetryPalette.accentOn,
    primaryContainer = DarkTelemetryPalette.surfaceRaised,
    onPrimaryContainer = DarkTelemetryPalette.accent,
    secondary = DarkTelemetryPalette.textSecondary,
    onSecondary = DarkTelemetryPalette.background,
    secondaryContainer = DarkTelemetryPalette.surfaceRaised,
    onSecondaryContainer = DarkTelemetryPalette.textPrimary,
    tertiary = DarkTelemetryPalette.positive,
    onTertiary = DarkTelemetryPalette.accentOn,
    background = DarkTelemetryPalette.background,
    onBackground = DarkTelemetryPalette.textPrimary,
    surface = DarkTelemetryPalette.surface,
    onSurface = DarkTelemetryPalette.textPrimary,
    surfaceVariant = DarkTelemetryPalette.surfaceRaised,
    onSurfaceVariant = DarkTelemetryPalette.textSecondary,
    surfaceContainerLowest = DarkTelemetryPalette.background,
    surfaceContainerLow = DarkTelemetryPalette.surface,
    surfaceContainer = DarkTelemetryPalette.surface,
    surfaceContainerHigh = DarkTelemetryPalette.surfaceRaised,
    surfaceContainerHighest = DarkTelemetryPalette.surfaceRaised,
    outline = DarkTelemetryPalette.hairline,
    outlineVariant = DarkTelemetryPalette.hairline,
    error = DarkTelemetryPalette.danger,
    onError = DarkTelemetryPalette.textPrimary,
)

val LightColorScheme: ColorScheme = lightColorScheme(
    primary = LightUtilitarianPalette.accent,
    onPrimary = LightUtilitarianPalette.accentOn,
    primaryContainer = LightUtilitarianPalette.surfaceRaised,
    onPrimaryContainer = LightUtilitarianPalette.accent,
    secondary = LightUtilitarianPalette.textSecondary,
    onSecondary = LightUtilitarianPalette.surface,
    secondaryContainer = LightUtilitarianPalette.surfaceRaised,
    onSecondaryContainer = LightUtilitarianPalette.textPrimary,
    tertiary = LightUtilitarianPalette.positive,
    onTertiary = LightUtilitarianPalette.accentOn,
    background = LightUtilitarianPalette.background,
    onBackground = LightUtilitarianPalette.textPrimary,
    surface = LightUtilitarianPalette.surface,
    onSurface = LightUtilitarianPalette.textPrimary,
    surfaceVariant = LightUtilitarianPalette.surfaceRaised,
    onSurfaceVariant = LightUtilitarianPalette.textSecondary,
    surfaceContainerLowest = LightUtilitarianPalette.surface,
    surfaceContainerLow = LightUtilitarianPalette.background,
    surfaceContainer = LightUtilitarianPalette.surface,
    surfaceContainerHigh = LightUtilitarianPalette.surfaceRaised,
    surfaceContainerHighest = LightUtilitarianPalette.surfaceRaised,
    outline = LightUtilitarianPalette.hairline,
    outlineVariant = LightUtilitarianPalette.hairline,
    error = LightUtilitarianPalette.danger,
    onError = Color.White,
)
