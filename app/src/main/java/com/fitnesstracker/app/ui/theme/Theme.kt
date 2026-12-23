package com.fitnesstracker.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object TelemetryTheme {
    val colors: TelemetryColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTelemetryColors.current

    val type: TelemetryTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalTelemetryTypography.current

    val spacing: TelemetrySpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalTelemetrySpacing.current

    val radii: TelemetryRadii
        @Composable
        @ReadOnlyComposable
        get() = LocalTelemetryRadii.current
}

@Composable
fun FitnessTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val telemetryColors = if (darkTheme) DarkTelemetryPalette else LightUtilitarianPalette
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalTelemetryColors provides telemetryColors,
        LocalTelemetryTypography provides DefaultTelemetryTypography,
        LocalTelemetrySpacing provides TelemetrySpacing(),
        LocalTelemetryRadii provides TelemetryRadii(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TelemetryMaterialTypography,
            shapes = TelemetryShapes,
            content = content,
        )
    }
}
