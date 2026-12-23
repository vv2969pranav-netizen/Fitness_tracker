package com.fitnesstracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitnesstracker.app.ui.theme.TelemetryTheme

@Composable
fun HairlineRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingText: String? = null,
    trailingColor: Color = Color.Unspecified,
    showChevron: Boolean = false,
    showDivider: Boolean = true,
    backgroundColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type
    val resolvedTrailingColor = if (trailingColor == Color.Unspecified) colors.textPrimary else trailingColor

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = spacing.touchTargetMin)
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs / 2),
            ) {
                Text(
                    text = title,
                    style = type.body,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = type.caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailingContent != null || trailingText != null || showChevron) {
                Spacer(modifier = Modifier.width(spacing.md))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    if (trailingContent != null) {
                        trailingContent()
                    } else if (trailingText != null) {
                        Text(
                            text = trailingText,
                            style = type.bodyNumeric,
                            color = resolvedTrailingColor,
                            maxLines = 1,
                        )
                    }
                    if (showChevron) {
                        ChevronGlyph(color = colors.textMuted)
                    }
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = spacing.hairline,
                color = colors.hairline,
            )
        }
    }
}

@Composable
private fun ChevronGlyph(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(12.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.30f, h * 0.18f)
            lineTo(w * 0.72f, h * 0.50f)
            lineTo(w * 0.30f, h * 0.82f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = 1.5.dp.toPx(),
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter,
            ),
        )
    }
}
