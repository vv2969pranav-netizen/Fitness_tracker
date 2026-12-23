package com.fitnesstracker.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import kotlinx.coroutines.launch

@Composable
fun LongPressButton(
    text: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdText: String = "Keep holding…",
    holdDurationMs: Int = 1200,
    enabled: Boolean = true,
    fullWidth: Boolean = true,
    fillColor: Color = Color.Unspecified,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val resolvedFillColor = if (fillColor == Color.Unspecified) colors.danger else fillColor
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }

    val shape = androidx.compose.foundation.shape.CircleShape

    Box(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = spacing.touchTargetMin)
            .clip(shape)
            .background(if (enabled) colors.surface else colors.surfaceRaised)
            .border(
                width = spacing.hairline,
                color = if (enabled) resolvedFillColor.copy(alpha = 0.65f) else colors.hairline,
                shape = shape,
            )
            .pointerInput(enabled, holdDurationMs) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isHolding = true
                    var confirmed = false
                    val fillJob = scope.launch {
                        progress.snapTo(0f)
                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = holdDurationMs, easing = LinearEasing),
                        )
                        if (progress.value >= 1f) {
                            confirmed = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConfirmed()
                        }
                    }

                    waitForUpOrCancellation()
                    fillJob.cancel()
                    isHolding = false
                    scope.launch {
                        progress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = if (confirmed) 120 else 180),
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val fillWidth = size.width * progress.value
            if (fillWidth > 0f) {
                drawRect(
                    color = resolvedFillColor.copy(alpha = 0.24f),
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                )
                drawRect(
                    color = resolvedFillColor,
                    topLeft = Offset(0f, size.height - 2.dp.toPx()),
                    size = Size(fillWidth, 2.dp.toPx()),
                )
            }
        }
        Text(
            text = if (isHolding) holdText else text,
            style = type.body.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) colors.textPrimary else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
        )
    }
}
