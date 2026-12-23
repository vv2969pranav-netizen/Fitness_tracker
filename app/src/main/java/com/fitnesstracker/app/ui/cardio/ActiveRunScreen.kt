package com.fitnesstracker.app.ui.cardio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.domain.calculator.PaceSplitCalculator
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.service.GpsTrackingService
import com.fitnesstracker.app.ui.components.LongPressButton
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.TelemetryMetric
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import kotlin.math.roundToInt

@Composable
fun ActiveRunScreen(
    onNavigateBack: () -> Unit,
    onFinished: (Long?) -> Unit,
) {
    val viewModel: ActiveRunViewModel = hiltViewModel()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val state by viewModel.trackingState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val lastSavedSessionId by viewModel.lastSavedSessionId.collectAsStateWithLifecycle()
    val unitSystem by viewModel.unitSystem.collectAsStateWithLifecycle()

    var followLatest by remember { mutableStateOf(true) }
    var recenterKey by remember { mutableIntStateOf(0) }
    var awaitingFinish by remember { mutableStateOf(false) }

    val completedSplitCount = remember(state.splits) {
        state.splits.count { it.distanceMeters >= PaceSplitCalculator.SPLIT_DISTANCE_METERS - 1.0 }
    }
    var lastSplitHapticCount by remember { mutableIntStateOf(completedSplitCount) }

    LaunchedEffect(completedSplitCount) {
        if (completedSplitCount > lastSplitHapticCount) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        lastSplitHapticCount = completedSplitCount
    }

    LaunchedEffect(awaitingFinish, state.isActive, isSaving, lastSavedSessionId) {
        if (awaitingFinish && !state.isActive && !isSaving) {
            awaitingFinish = false
            val savedId = lastSavedSessionId
            viewModel.clearLastSavedSessionId()
            onFinished(savedId)
        }
    }

    val isAcquiringGps = state.isActive && !state.isPaused && (
        state.currentAccuracyMeters == null ||
            (state.currentAccuracyMeters ?: Float.POSITIVE_INFINITY) > PaceSplitCalculator.MAX_ACCURACY_METERS
        )

    val distUnit = UnitConverter.distanceUnit(unitSystem)
    val elevUnit = UnitConverter.elevationUnit(unitSystem)
    val paceUnit = UnitConverter.paceUnit(unitSystem)

    val currentPaceNumber = UnitConverter.formatPace(state.currentPaceSecPerKm, unitSystem)
        .removeSuffix(" $paceUnit")
    val avgPaceNumber = UnitConverter.formatPace(state.avgPaceSecPerKm, unitSystem)
        .removeSuffix(" $paceUnit")
    val elevationValue = UnitConverter.metersToDisplayElevation(state.elevationGainMeters, unitSystem)
        .roundToInt()
        .toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top 50%: live osmdroid map
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(colors.surface)
        ) {
            OsmMapView(
                points = state.points,
                followLatest = followLatest,
                fitToBounds = false,
                recenterRequestKey = recenterKey,
                onUserPan = { followLatest = false },
                modifier = Modifier.fillMaxSize()
            )

            // Top overlay bar: Back + Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(colors.surface.copy(alpha = 0.94f), RoundedCornerShape(radii.sm))
                        .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
                        .clickable(onClick = onNavigateBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .background(colors.surface.copy(alpha = 0.94f), RoundedCornerShape(radii.sm))
                        .border(
                            width = spacing.hairline,
                            color = if (state.isPaused) colors.hairline else colors.accent.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(radii.sm)
                        )
                        .padding(horizontal = spacing.md, vertical = spacing.xs + 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.activityType.label.uppercase(),
                        style = type.sectionLabel,
                        color = colors.textPrimary
                    )
                    Text(
                        text = when {
                            isSaving -> "SAVING"
                            !state.isActive -> "IDLE"
                            state.isPaused -> "PAUSED"
                            else -> "LIVE"
                        },
                        style = type.sectionLabel,
                        color = if (state.isActive && !state.isPaused) colors.accent else colors.textMuted
                    )
                }
            }

            // Bottom map overlay: signal/error banner + recenter control
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val bannerText = when {
                    !state.lastError.isNullOrBlank() -> state.lastError
                    isAcquiringGps -> {
                        val acc = state.currentAccuracyMeters
                        if (acc != null && acc.isFinite()) {
                            "Acquiring GPS signal… (±${acc.roundToInt()}m)"
                        } else {
                            "Acquiring GPS signal…"
                        }
                    }
                    else -> null
                }

                if (bannerText != null) {
                    val isError = !state.lastError.isNullOrBlank()
                    Text(
                        text = bannerText,
                        style = type.caption.copy(fontWeight = FontWeight.Medium),
                        color = if (isError) colors.danger else colors.textPrimary,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .background(colors.surface.copy(alpha = 0.94f), RoundedCornerShape(radii.sm))
                            .border(
                                width = spacing.hairline,
                                color = if (isError) colors.danger.copy(alpha = 0.65f) else colors.hairline,
                                shape = RoundedCornerShape(radii.sm)
                            )
                            .padding(horizontal = spacing.md, vertical = spacing.xs + 2.dp)
                    )
                } else {
                    Box(modifier = Modifier.width(1.dp))
                }

                if (state.points.isNotEmpty() && !followLatest) {
                    Text(
                        text = "CENTER",
                        style = type.sectionLabel,
                        color = colors.accent,
                        modifier = Modifier
                            .background(colors.surface.copy(alpha = 0.94f), RoundedCornerShape(radii.sm))
                            .border(spacing.hairline, colors.accent.copy(alpha = 0.65f), RoundedCornerShape(radii.sm))
                            .clickable {
                                followLatest = true
                                recenterKey += 1
                            }
                            .padding(horizontal = spacing.md, vertical = spacing.sm)
                    )
                }
            }
        }

        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        // Bottom 50%: Hairline telemetry grid + controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(colors.background)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Distance | Duration
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    TelemetryCell(modifier = Modifier.weight(1f)) {
                        TelemetryMetric(
                            label = "Distance",
                            value = UnitConverter.formatDistance(state.distanceMeters, unitSystem, includeUnit = false),
                            unit = distUnit
                        )
                    }
                    VerticalDivider(
                        thickness = spacing.hairline,
                        color = colors.hairline,
                        modifier = Modifier.fillMaxHeight()
                    )
                    TelemetryCell(modifier = Modifier.weight(1f)) {
                        TelemetryMetric(
                            label = "Duration",
                            value = UnitConverter.formatDuration(state.elapsedMs),
                            valueStyle = type.monoTimer.copy(
                                fontSize = 26.sp,
                                lineHeight = 30.sp
                            )
                        )
                    }
                }

                HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

                // Row 2: Current Pace | Avg Pace
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    TelemetryCell(modifier = Modifier.weight(1f)) {
                        TelemetryMetric(
                            label = "Current pace",
                            value = currentPaceNumber,
                            unit = paceUnit,
                            valueColor = if (state.currentPaceSecPerKm > 0) colors.accent else colors.textMuted
                        )
                    }
                    VerticalDivider(
                        thickness = spacing.hairline,
                        color = colors.hairline,
                        modifier = Modifier.fillMaxHeight()
                    )
                    TelemetryCell(modifier = Modifier.weight(1f)) {
                        TelemetryMetric(
                            label = "Avg pace",
                            value = avgPaceNumber,
                            unit = paceUnit
                        )
                    }
                }

                HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

                // Row 3: Elevation Gain | Splits
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    TelemetryCell(modifier = Modifier.weight(1f)) {
                        TelemetryMetric(
                            label = "Elev gain",
                            value = elevationValue,
                            unit = elevUnit
                        )
                    }
                    VerticalDivider(
                        thickness = spacing.hairline,
                        color = colors.hairline,
                        modifier = Modifier.fillMaxHeight()
                    )
                    TelemetryCell(modifier = Modifier.weight(1f)) {
                        TelemetryMetric(
                            label = "Splits",
                            value = completedSplitCount.toString(),
                            unit = if (unitSystem == com.fitnesstracker.app.domain.model.UnitSystem.METRIC) "km" else "splits"
                        )
                    }
                }

                HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
            }

            // Bottom controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isPaused) {
                    PrimaryButton(
                        text = "Resume",
                        onClick = { GpsTrackingService.resumeTracking(context) },
                        enabled = !isSaving && state.isActive,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    SecondaryButton(
                        text = "Pause",
                        onClick = { GpsTrackingService.pauseTracking(context) },
                        enabled = !isSaving && state.isActive,
                        modifier = Modifier.weight(1f)
                    )
                }

                LongPressButton(
                    text = if (isSaving) "Saving…" else "Hold to finish",
                    holdText = "Keep holding…",
                    enabled = !isSaving,
                    fullWidth = false,
                    fillColor = colors.danger,
                    onConfirmed = {
                        if (!state.isActive && !isSaving) {
                            onFinished(null)
                        } else {
                            awaitingFinish = true
                            GpsTrackingService.stopTracking(context)
                        }
                    },
                    modifier = Modifier.weight(1.35f)
                )
            }
        }
    }
}

@Composable
private fun TelemetryCell(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val spacing = TelemetryTheme.spacing
    Box(
        modifier = modifier.padding(horizontal = spacing.lg, vertical = spacing.md)
    ) {
        content()
    }
}
