package com.fitnesstracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class BarDatum(
    val label: String,
    val value: Float,
    val formattedValue: String? = null,
    val isHighlighted: Boolean = false,
)

@Composable
fun BarChartCanvas(
    bars: List<BarDatum>,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    highlightColor: Color = Color.Unspecified,
    unitSuffix: String = "",
    emptyMessage: String = "No data logged",
    showHeaderReadout: Boolean = true,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val resolvedHighlight = if (highlightColor == Color.Unspecified) colors.accent else highlightColor

    val textMeasurer = rememberTextMeasurer()
    var selectedIndex by remember(bars) { mutableStateOf<Int?>(null) }
    var chartWidthPx by remember { mutableStateOf(0f) }

    val maxVal = remember(bars) { bars.maxOfOrNull { it.value } ?: 0f }
    val hasData = bars.isNotEmpty() && maxVal > 0f
    val defaultHighlightIdx = remember(bars) {
        val explicit = bars.indexOfLast { it.isHighlighted }
        if (explicit >= 0) explicit else bars.indices.maxByOrNull { bars[it].value }
    }
    val readoutIdx = selectedIndex ?: defaultHighlightIdx
    val readoutBar = readoutIdx?.let { bars.getOrNull(it) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(radii.sm))
            .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        if (showHeaderReadout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasData && readoutBar != null) {
                    Text(
                        text = readoutBar.label.uppercase(),
                        style = type.sectionLabel,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val formatted = readoutBar.formattedValue ?: formatBarValue(readoutBar.value) + unitSuffix
                    Text(
                        text = formatted,
                        style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (readoutBar.isHighlighted || selectedIndex == readoutIdx) resolvedHighlight else colors.textPrimary,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = "NO ENTRIES",
                        style = type.sectionLabel,
                        color = colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .onSizeChanged { chartWidthPx = it.width.toFloat() }
                .then(
                    if (hasData) {
                        Modifier.pointerInput(bars) {
                            detectTapGestures { offset ->
                                if (chartWidthPx > 0f) {
                                    val slot = (offset.x / (chartWidthPx / bars.size)).toInt()
                                        .coerceIn(0, bars.lastIndex)
                                    selectedIndex = if (selectedIndex == slot) null else slot
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 10.dp.toPx()
                val bottomPad = 22.dp.toPx()
                val plotTop = topPad
                val plotBottom = (size.height - bottomPad).coerceAtLeast(plotTop + 1f)
                val plotHeight = plotBottom - plotTop

                // Top & mid hairline guides
                drawLine(
                    color = colors.hairline,
                    start = Offset(0f, plotTop),
                    end = Offset(size.width, plotTop),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = colors.hairline.copy(alpha = 0.6f),
                    start = Offset(0f, plotTop + plotHeight / 2f),
                    end = Offset(size.width, plotTop + plotHeight / 2f),
                    strokeWidth = 1.dp.toPx(),
                )
                // Baseline
                drawLine(
                    color = colors.hairline,
                    start = Offset(0f, plotBottom),
                    end = Offset(size.width, plotBottom),
                    strokeWidth = 1.dp.toPx(),
                )

                if (!hasData) return@Canvas

                val slotWidth = size.width / bars.size.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceIn(6.dp.toPx(), 36.dp.toPx())
                val labelStyle = type.caption.copy(color = colors.textMuted)
                val selectedLabelStyle = type.caption.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium)

                val skipStep = when {
                    bars.size > 14 -> 3
                    bars.size > 9 -> 2
                    else -> 1
                }

                bars.forEachIndexed { index, bar ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val fraction = (bar.value / maxVal).coerceIn(0f, 1f)
                    val barHeight = (plotHeight * fraction).coerceAtLeast(if (bar.value > 0f) 2.dp.toPx() else 0f)

                    val isActive = selectedIndex == index || (selectedIndex == null && (bar.isHighlighted || index == defaultHighlightIdx))
                    val barColor = if (isActive) resolvedHighlight else colors.textMuted.copy(alpha = 0.55f)

                    if (barHeight > 0f) {
                        drawRect(
                            color = barColor,
                            topLeft = Offset(x = centerX - barWidth / 2f, y = plotBottom - barHeight),
                            size = Size(width = barWidth, height = barHeight),
                        )
                    }

                    val shouldLabel = index % skipStep == 0 || index == bars.lastIndex || selectedIndex == index
                    if (shouldLabel) {
                        val measured = textMeasurer.measure(
                            text = bar.label,
                            style = if (isActive) selectedLabelStyle else labelStyle,
                            maxLines = 1,
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (centerX - measured.size.width / 2f).coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f)),
                                y = plotBottom + 6.dp.toPx(),
                            ),
                        )
                    }
                }
            }

            if (!hasData) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = emptyMessage,
                        style = type.caption,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .background(colors.surface.copy(alpha = 0.92f), RoundedCornerShape(radii.sm))
                            .padding(horizontal = spacing.sm, vertical = spacing.xs),
                    )
                }
            }
        }
    }
}

private fun formatBarValue(value: Float): String {
    return if (abs(value - value.roundToInt()) < 0.05f) {
        "${value.roundToInt()}"
    } else {
        "%.1f".format(value)
    }
}
