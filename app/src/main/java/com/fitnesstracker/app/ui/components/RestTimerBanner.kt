package com.fitnesstracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import kotlin.math.max

@Composable
fun RestTimerBanner(
    remainingSeconds: Int,
    totalSeconds: Int,
    onSubtract15s: () -> Unit,
    onAdd15s: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "REST",
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    val safeRemaining = max(0, remainingSeconds)
    val safeTotal = max(1, totalSeconds)
    val progress = (safeRemaining.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val minutes = safeRemaining / 60
    val seconds = safeRemaining % 60
    val formattedTime = "%d:%02d".format(minutes, seconds)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface),
    ) {
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        // Flat linear hairline progress indicator
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
        ) {
            drawRect(
                color = colors.hairline,
                topLeft = Offset.Zero,
                size = size,
            )
            drawRect(
                color = colors.accent,
                topLeft = Offset.Zero,
                size = Size(width = size.width * progress, height = size.height),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label.uppercase(),
                    style = type.sectionLabel,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
                Text(
                    text = formattedTime,
                    style = type.monoCompact.copy(
                        fontSize = type.screenTitle.fontSize,
                        lineHeight = type.screenTitle.lineHeight,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.accent,
                    maxLines = 1,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimerChip(text = "-15s", onClick = onSubtract15s)
                TimerChip(text = "+15s", onClick = onAdd15s)
                TimerChip(text = "Skip", onClick = onSkip, highlight = false)
            }
        }

        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
    }
}

@Composable
private fun TimerChip(
    text: String,
    onClick: () -> Unit,
    highlight: Boolean = false,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val shape = RoundedCornerShape(radii.sm)

    Box(
        modifier = Modifier
            .background(if (highlight) colors.accent else colors.surfaceRaised, shape)
            .border(
                width = spacing.hairline,
                color = if (highlight) colors.accent else colors.hairline,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = type.caption.copy(fontWeight = FontWeight.Medium),
            color = if (highlight) colors.accentOn else colors.textPrimary,
            maxLines = 1,
        )
    }
}
