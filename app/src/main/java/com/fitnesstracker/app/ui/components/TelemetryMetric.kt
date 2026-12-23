package com.fitnesstracker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.fitnesstracker.app.ui.theme.TelemetryTheme

enum class TelemetryDeltaTone {
    NEUTRAL,
    POSITIVE,
    DANGER,
    ACCENT,
}

@Composable
fun TelemetryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    deltaText: String? = null,
    deltaTone: TelemetryDeltaTone = TelemetryDeltaTone.NEUTRAL,
    valueStyle: TextStyle? = null,
    valueColor: Color = Color.Unspecified,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val resolvedValueColor = if (valueColor == Color.Unspecified) colors.textPrimary else valueColor
    val resolvedValueStyle = valueStyle ?: type.displayMetric

    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = label.uppercase(),
            style = type.sectionLabel,
            color = colors.textSecondary,
            maxLines = 1,
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = value,
                style = resolvedValueStyle,
                color = resolvedValueColor,
                maxLines = 1,
            )
            if (!unit.isNullOrBlank()) {
                Text(
                    text = unit,
                    style = type.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                    maxLines = 1,
                )
            }
        }
        if (!deltaText.isNullOrBlank()) {
            val (fg, bg) = when (deltaTone) {
                TelemetryDeltaTone.POSITIVE -> colors.positive to colors.positive.copy(alpha = 0.12f)
                TelemetryDeltaTone.DANGER -> colors.danger to colors.danger.copy(alpha = 0.12f)
                TelemetryDeltaTone.ACCENT -> colors.accent to colors.accent.copy(alpha = 0.14f)
                TelemetryDeltaTone.NEUTRAL -> colors.textSecondary to colors.surfaceRaised
            }
            Text(
                text = deltaText,
                style = type.caption,
                color = fg,
                maxLines = 1,
                modifier = Modifier
                    .background(bg, RoundedCornerShape(radii.sm))
                    .border(
                        width = spacing.hairline,
                        color = fg.copy(alpha = if (deltaTone == TelemetryDeltaTone.NEUTRAL) 0f else 0.35f),
                        shape = RoundedCornerShape(radii.sm),
                    )
                    .padding(horizontal = spacing.sm, vertical = 2.dp),
            )
        }
    }
}
