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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.domain.calculator.PaceSplitCalculator
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.CardioSplit
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.ui.components.ChartPoint
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.LineChartCanvas
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.components.TelemetryMetric
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CardioDetailScreen(
    sessionId: Long,
    onNavigateBack: () -> Unit,
) {
    val viewModel: CardioDetailViewModel = hiltViewModel()
    LaunchedEffect(sessionId) {
        viewModel.bindSession(sessionId)
    }

    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
    val unitSystem by viewModel.unitSystem.collectAsStateWithLifecycle()

    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Flat top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(colors.surface, RoundedCornerShape(radii.sm))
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

                Column {
                    val session = detail?.session
                    Text(
                        text = session?.activityType?.label ?: "Session",
                        style = type.screenTitle,
                        color = colors.textPrimary
                    )
                    if (session != null) {
                        Text(
                            text = "${if (session.isGps) "GPS" else "MANUAL"} · ${formatSessionDate(session.startedAt)}",
                            style = type.caption,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (detail != null) {
                Text(
                    text = "Delete",
                    style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.danger,
                    modifier = Modifier
                        .clickable { showDeleteDialog = true }
                        .padding(horizontal = spacing.sm, vertical = spacing.xs)
                )
            }
        }

        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        when {
            !isLoaded -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading…",
                        style = type.caption,
                        color = colors.textMuted
                    )
                }
            }

            detail == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Session not found",
                        detail = "This cardio entry may have been deleted.",
                        actionLabel = "Go back",
                        onActionClick = onNavigateBack
                    )
                }
            }

            else -> {
                val loaded = detail!!
                val session = loaded.session
                val distUnit = UnitConverter.distanceUnit(unitSystem)
                val paceUnit = UnitConverter.paceUnit(unitSystem)
                val elevUnit = UnitConverter.elevationUnit(unitSystem)

                val avgPaceDisplay = UnitConverter.formatPace(session.avgPaceSecPerKm, unitSystem)
                    .removeSuffix(" $paceUnit")
                val elevationDisplay = UnitConverter.metersToDisplayElevation(
                    session.elevationGainMeters,
                    unitSystem
                ).roundToInt().toString()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = spacing.xxl)
                ) {
                    // Replay map for GPS sessions with recorded route points
                    if (session.isGps && loaded.points.isNotEmpty()) {
                        OsmMapView(
                            points = loaded.points,
                            followLatest = false,
                            fitToBounds = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .background(colors.surface)
                        )
                        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
                    }

                    // Summary 2x2 hairline grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = spacing.lg, vertical = spacing.md)
                        ) {
                            TelemetryMetric(
                                label = "Distance",
                                value = UnitConverter.formatDistance(
                                    session.distanceMeters,
                                    unitSystem,
                                    includeUnit = false
                                ),
                                unit = distUnit
                            )
                        }
                        VerticalDivider(
                            thickness = spacing.hairline,
                            color = colors.hairline,
                            modifier = Modifier.fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = spacing.lg, vertical = spacing.md)
                        ) {
                            TelemetryMetric(
                                label = "Duration",
                                value = UnitConverter.formatDuration(session.durationMs),
                                valueStyle = type.monoTimer.copy(
                                    fontSize = 26.sp,
                                    lineHeight = 30.sp
                                )
                            )
                        }
                    }

                    HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = spacing.lg, vertical = spacing.md)
                        ) {
                            TelemetryMetric(
                                label = "Avg pace",
                                value = avgPaceDisplay,
                                unit = paceUnit
                            )
                        }
                        VerticalDivider(
                            thickness = spacing.hairline,
                            color = colors.hairline,
                            modifier = Modifier.fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = spacing.lg, vertical = spacing.md)
                        ) {
                            TelemetryMetric(
                                label = "Elevation",
                                value = elevationDisplay,
                                unit = elevUnit
                            )
                        }
                    }

                    HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

                    // Splits table
                    if (loaded.splits.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.lg)
                                .padding(top = spacing.lg)
                        ) {
                            SectionHeader(
                                title = "Splits (${distUnit.uppercase()})"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = spacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SPLIT",
                                    style = type.sectionLabel,
                                    color = colors.textMuted,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = "DIST",
                                    style = type.sectionLabel,
                                    color = colors.textMuted,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.1f)
                                )
                                Text(
                                    text = "TIME",
                                    style = type.sectionLabel,
                                    color = colors.textMuted,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "PACE",
                                    style = type.sectionLabel,
                                    color = colors.textMuted,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

                            loaded.splits.forEach { split ->
                                SplitRow(split = split, unitSystem = unitSystem)
                            }
                        }

                        // Pace trend chart
                        val chartPoints = remember(loaded.splits, unitSystem) {
                            loaded.splits.map { split ->
                                val displayPaceSec = UnitConverter.paceSecPerKmToDisplay(
                                    split.paceSecPerKm,
                                    unitSystem
                                )
                                val isPartial = split.distanceMeters < PaceSplitCalculator.SPLIT_DISTANCE_METERS - 1.0
                                val label = if (isPartial) {
                                    "${split.splitIndex}*"
                                } else {
                                    "${split.splitIndex}"
                                }
                                ChartPoint(
                                    xLabel = label,
                                    value = displayPaceSec.toFloat(),
                                    tooltipTitle = "SPLIT ${split.splitIndex}",
                                    tooltipValue = UnitConverter.formatPace(split.paceSecPerKm, unitSystem)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.lg)
                                .padding(top = spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            SectionHeader(
                                title = "Pace trend",
                                showDivider = false
                            )
                            LineChartCanvas(
                                points = chartPoints,
                                height = 180.dp,
                                unitSuffix = " $paceUnit",
                                emptyMessage = "Log 2+ splits to plot pace trend",
                                formatYTick = { secondsFloat ->
                                    val sec = secondsFloat.roundToInt().coerceAtLeast(0)
                                    String.format(Locale.US, "%d:%02d", sec / 60, sec % 60)
                                }
                            )
                        }
                    }

                    if (session.notes.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.lg)
                                .padding(top = spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            SectionHeader(title = "Notes")
                            Text(
                                text = session.notes,
                                style = type.body,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(radii.md),
            title = {
                Text(
                    text = "Delete session?",
                    style = type.screenTitle
                )
            },
            text = {
                Text(
                    text = "This removes the session, route points, and split history permanently.",
                    style = type.body
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(
                        text = "Cancel",
                        style = type.body,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteSession(onDeleted = onNavigateBack)
                    }
                ) {
                    Text(
                        text = "Delete",
                        style = type.body.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.danger
                    )
                }
            }
        )
    }
}

@Composable
private fun SplitRow(
    split: CardioSplit,
    unitSystem: UnitSystem
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    val isPartial = split.distanceMeters < PaceSplitCalculator.SPLIT_DISTANCE_METERS - 1.0
    val splitLabel = if (isPartial) "${split.splitIndex}*" else "${split.splitIndex}"

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = splitLabel,
                style = type.bodyNumeric,
                color = colors.textPrimary,
                modifier = Modifier.weight(0.9f)
            )
            Text(
                text = UnitConverter.formatDistance(split.distanceMeters, unitSystem),
                style = type.bodyNumeric,
                color = colors.textSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.1f)
            )
            Text(
                text = UnitConverter.formatDuration(split.durationMs),
                style = type.bodyNumeric,
                color = colors.textSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = UnitConverter.formatPace(split.paceSecPerKm, unitSystem),
                style = type.bodyNumeric,
                color = colors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.3f)
            )
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
    }
}
