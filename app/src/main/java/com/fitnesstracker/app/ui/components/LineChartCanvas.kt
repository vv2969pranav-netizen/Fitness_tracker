package com.fitnesstracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
data class ChartPoint(
    val xLabel: String,
    val value: Float,
    val tooltipTitle: String = xLabel,
    val tooltipValue: String? = null,
)

@Composable
fun LineChartCanvas(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    lineColor: Color = Color.Unspecified,
    unitSuffix: String = "",
    emptyMessage: String = "Log 2+ entries to plot trend",
    formatYTick: (Float) -> String = { value ->
        if (abs(value - value.roundToInt()) < 0.05f) {
            "${value.roundToInt()}"
        } else {
            "%.1f".format(value)
        }
    },
    showFill: Boolean = true,
    showXAxisLabels: Boolean = true,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val resolvedLineColor = if (lineColor == Color.Unspecified) colors.accent else lineColor

    val textMeasurer = rememberTextMeasurer()
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    var chartWidthPx by remember { mutableStateOf(0f) }

    val activePoint = selectedIndex?.let { idx -> points.getOrNull(idx) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(radii.sm))
            .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        // Stable-height scrubber readout row so dragging never causes layout jitter.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (activePoint != null) {
                Text(
                    text = activePoint.tooltipTitle,
                    style = type.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = activePoint.tooltipValue ?: "${formatYTick(activePoint.value)}$unitSuffix",
                    style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = resolvedLineColor,
                    maxLines = 1,
                )
            } else if (points.size >= 2) {
                val latest = points.last()
                Text(
                    text = "LATEST · ${latest.xLabel}",
                    style = type.caption,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = latest.tooltipValue ?: "${formatYTick(latest.value)}$unitSuffix",
                    style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = "INSUFFICIENT DATA",
                    style = type.sectionLabel,
                    color = colors.textMuted,
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .onSizeChanged { chartWidthPx = it.width.toFloat() }
                .then(
                    if (points.size >= 2) {
                        Modifier
                            .pointerInput(points) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        selectedIndex = resolveNearestPointIndex(
                                            x = offset.x,
                                            totalWidth = chartWidthPx,
                                            pointCount = points.size,
                                            leftInsetPx = 44.dp.toPx(),
                                            rightInsetPx = 8.dp.toPx(),
                                        )
                                    },
                                )
                            }
                            .pointerInput(points) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        selectedIndex = resolveNearestPointIndex(
                                            x = change.position.x,
                                            totalWidth = chartWidthPx,
                                            pointCount = points.size,
                                            leftInsetPx = 44.dp.toPx(),
                                            rightInsetPx = 8.dp.toPx(),
                                        )
                                    },
                                    onDragEnd = { selectedIndex = null },
                                    onDragCancel = { selectedIndex = null },
                                )
                            }
                    } else {
                        Modifier
                    }
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val leftPad = 44.dp.toPx()
                val rightPad = 8.dp.toPx()
                val topPad = 8.dp.toPx()
                val bottomPad = if (showXAxisLabels) 22.dp.toPx() else 8.dp.toPx()

                val plotLeft = leftPad
                val plotRight = (size.width - rightPad).coerceAtLeast(plotLeft + 1f)
                val plotTop = topPad
                val plotBottom = (size.height - bottomPad).coerceAtLeast(plotTop + 1f)
                val plotWidth = plotRight - plotLeft
                val plotHeight = plotBottom - plotTop

                // Draw hairline horizontal gridlines
                val gridSteps = 2
                for (i in 0..gridSteps) {
                    val y = plotTop + plotHeight * (i.toFloat() / gridSteps.toFloat())
                    drawLine(
                        color = colors.hairline,
                        start = Offset(plotLeft, y),
                        end = Offset(plotRight, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                if (points.size < 2) {
                    return@Canvas
                }

                val rawMin = points.minOf { it.value }
                val rawMax = points.maxOf { it.value }
                val rawSpan = rawMax - rawMin
                val padSpan = if (rawSpan < 1e-4f) 1f else rawSpan * 0.12f
                val minVal = rawMin - padSpan
                val maxVal = rawMax + padSpan
                val valueSpan = (maxVal - minVal).coerceAtLeast(1e-4f)

                val tickStyle = type.caption.copy(color = colors.textMuted)
                for (i in 0..gridSteps) {
                    val fraction = i.toFloat() / gridSteps.toFloat()
                    val y = plotTop + plotHeight * fraction
                    val tickValue = maxVal - (valueSpan * fraction)
                    val measured = textMeasurer.measure(
                        text = formatYTick(tickValue),
                        style = tickStyle,
                        maxLines = 1,
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (plotLeft - measured.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                            y = (y - measured.size.height / 2f).coerceIn(0f, size.height - measured.size.height),
                        ),
                    )
                }

                val coords = points.mapIndexed { index, point ->
                    val x = plotLeft + plotWidth * (index.toFloat() / (points.size - 1).toFloat())
                    val normY = ((point.value - minVal) / valueSpan).coerceIn(0f, 1f)
                    val y = plotBottom - plotHeight * normY
                    Offset(x, y)
                }

                // Subtle flat low-alpha area fill (no gradients)
                if (showFill) {
                    val fillPath = Path().apply {
                        moveTo(coords.first().x, plotBottom)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, plotBottom)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        color = resolvedLineColor.copy(alpha = 0.08f),
                    )
                }

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = resolvedLineColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Latest marker dot
                val lastCoord = coords.last()
                drawCircle(
                    color = colors.surface,
                    radius = 4.dp.toPx(),
                    center = lastCoord,
                )
                drawCircle(
                    color = resolvedLineColor,
                    radius = 3.dp.toPx(),
                    center = lastCoord,
                )

                // Crosshair scrubber overlay
                selectedIndex?.let { idx ->
                    val target = coords.getOrNull(idx) ?: return@let
                    drawLine(
                        color = colors.textMuted,
                        start = Offset(target.x, plotTop),
                        end = Offset(target.x, plotBottom),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawCircle(
                        color = colors.surface,
                        radius = 6.dp.toPx(),
                        center = target,
                    )
                    drawCircle(
                        color = resolvedLineColor,
                        radius = 4.dp.toPx(),
                        center = target,
                    )
                }

                if (showXAxisLabels) {
                    val indicesToLabel = if (points.size <= 3) {
                        listOf(0, points.lastIndex)
                    } else {
                        listOf(0, points.size / 2, points.lastIndex)
                    }
                    indicesToLabel.distinct().forEach { idx ->
                        val label = points[idx].xLabel
                        val measured = textMeasurer.measure(
                            text = label,
                            style = tickStyle,
                            maxLines = 1,
                        )
                        val anchorX = coords[idx].x
                        val drawX = when (idx) {
                            0 -> anchorX
                            points.lastIndex -> (anchorX - measured.size.width).coerceAtLeast(plotLeft)
                            else -> (anchorX - measured.size.width / 2f).coerceIn(plotLeft, plotRight - measured.size.width)
                        }
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(x = drawX, y = plotBottom + 6.dp.toPx()),
                        )
                    }
                }
            }

            if (points.size < 2) {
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

private fun resolveNearestPointIndex(
    x: Float,
    totalWidth: Float,
    pointCount: Int,
    leftInsetPx: Float,
    rightInsetPx: Float,
): Int {
    if (pointCount <= 1 || totalWidth <= leftInsetPx + rightInsetPx) return 0
    val usableWidth = totalWidth - leftInsetPx - rightInsetPx
    val fraction = ((x - leftInsetPx) / usableWidth).coerceIn(0f, 1f)
    return (fraction * (pointCount - 1)).roundToInt().coerceIn(0, pointCount - 1)
}
