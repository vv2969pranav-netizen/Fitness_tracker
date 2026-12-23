package com.fitnesstracker.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@Immutable
data class TelemetryTypography(
    val displayMetric: TextStyle,
    val screenTitle: TextStyle,
    val sectionLabel: TextStyle,
    val body: TextStyle,
    val bodyNumeric: TextStyle,
    val caption: TextStyle,
    val monoTimer: TextStyle,
    val monoCompact: TextStyle,
)

private val SansFamily: FontFamily = FontFamily.SansSerif
private val MonoFamily: FontFamily = FontFamily.Monospace

val DefaultTelemetryTypography = TelemetryTypography(
    displayMetric = TextStyle(
        fontFamily = SansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = "tnum",
    ),
    screenTitle = TextStyle(
        fontFamily = SansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.01).em,
    ),
    sectionLabel = TextStyle(
        fontFamily = SansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.08.em,
    ),
    body = TextStyle(
        fontFamily = SansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyNumeric = TextStyle(
        fontFamily = SansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    caption = TextStyle(
        fontFamily = SansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
    monoTimer = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = "tnum",
    ),
    monoCompact = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
)

val LocalTelemetryTypography = staticCompositionLocalOf { DefaultTelemetryTypography }

val TelemetryMaterialTypography = Typography(
    displaySmall = DefaultTelemetryTypography.displayMetric,
    headlineMedium = DefaultTelemetryTypography.screenTitle,
    titleLarge = DefaultTelemetryTypography.screenTitle,
    titleMedium = DefaultTelemetryTypography.bodyNumeric,
    titleSmall = DefaultTelemetryTypography.bodyNumeric,
    bodyLarge = DefaultTelemetryTypography.body,
    bodyMedium = DefaultTelemetryTypography.body,
    bodySmall = DefaultTelemetryTypography.caption,
    labelLarge = DefaultTelemetryTypography.bodyNumeric,
    labelMedium = DefaultTelemetryTypography.caption,
    labelSmall = DefaultTelemetryTypography.sectionLabel,
)
