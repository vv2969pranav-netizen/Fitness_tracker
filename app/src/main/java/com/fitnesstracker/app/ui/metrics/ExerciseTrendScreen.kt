package com.fitnesstracker.app.ui.metrics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.ui.components.BarChartCanvas
import com.fitnesstracker.app.ui.components.BarDatum
import com.fitnesstracker.app.ui.components.ChartPoint
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.LineChartCanvas
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.components.SegmentedRangeSwitch
import com.fitnesstracker.app.ui.components.TelemetryMetric
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ExerciseTrendScreen(
    exerciseId: Long,
    onNavigateBack: () -> Unit,
) {
    val viewModel: ExerciseTrendViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(exerciseId) {
        viewModel.loadExercise(exerciseId)
    }

    ExerciseTrendContent(
        state = state,
        onSelectRange = viewModel::selectRange,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
private fun ExerciseTrendContent(
    state: ExerciseTrendUiState,
    onSelectRange: (TimeRange) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    val rangeOptions = remember { TimeRange.entries.map { it.label } }
    val selectedRangeIndex = TimeRange.entries.indexOf(state.selectedRange).coerceAtLeast(0)
    val weightUnit = UnitConverter.weightUnit(state.unitSystem)

    val ormPoints = remember(state.oneRepMaxSeries, state.unitSystem) {
        state.oneRepMaxSeries.map { pt ->
            val v = UnitConverter.kgToDisplay(pt.value, state.unitSystem)
            ChartPoint(
                xLabel = pt.label,
                value = v.toFloat(),
                tooltipTitle = pt.label,
                tooltipValue = String.format(Locale.US, "%.1f %s", v, weightUnit),
            )
        }
    }

    val volumeBars = remember(state.volumeSeries, state.unitSystem) {
        state.volumeSeries.mapIndexed { idx, pt ->
            val v = UnitConverter.kgToDisplay(pt.value, state.unitSystem)
            BarDatum(
                label = pt.label,
                value = v.toFloat(),
                formattedValue = "${formatVolume(v)} $weightUnit",
                isHighlighted = idx == state.volumeSeries.lastIndex,
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.xs, end = spacing.lg, top = spacing.xs, bottom = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = state.exercise?.name ?: "Exercise Trend",
                    style = type.screenTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                state.exercise?.let { ex ->
                    Text(
                        text = "${ex.muscleGroup.label.uppercase(Locale.US)} · ${ex.equipment.label.uppercase(Locale.US)}",
                        style = type.sectionLabel,
                        color = colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        if (state.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = colors.accent,
                trackColor = colors.surfaceRaised,
            )
        }

        if (!state.isLoading && state.exerciseMissing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = "Exercise not found",
                    detail = "This exercise may have been removed.",
                    actionLabel = "Go back",
                    onActionClick = onNavigateBack,
                )
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = spacing.lg,
                vertical = spacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            state.errorMessage?.let { msg ->
                item(key = "error") {
                    EmptyState(title = "Unable to load trend", detail = msg)
                }
            }

            item(key = "range_switch") {
                SegmentedRangeSwitch(
                    options = rangeOptions,
                    selectedIndex = selectedRangeIndex,
                    onSelect = { idx -> onSelectRange(TimeRange.entries[idx]) },
                )
            }

            // Best est. 1RM & max weight metrics
            item(key = "metrics_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                ) {
                    TelemetryMetric(
                        label = "Best est. 1RM",
                        value = state.bestOneRepMaxKg?.let {
                            UnitConverter.formatWeight(it, state.unitSystem, includeUnit = false)
                        } ?: "--",
                        unit = if (state.bestOneRepMaxKg != null) weightUnit else null,
                        valueColor = colors.accent,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryMetric(
                        label = "Max weight",
                        value = state.maxWeightKg?.let {
                            UnitConverter.formatWeight(it, state.unitSystem, includeUnit = false)
                        } ?: "--",
                        unit = if (state.maxWeightKg != null) weightUnit else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // EST. 1RM chart
            item(key = "orm_chart") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Est. 1RM ($weightUnit)")
                    LineChartCanvas(
                        points = ormPoints,
                        height = 176.dp,
                        unitSuffix = " $weightUnit",
                        emptyMessage = "Log 2+ working sessions to plot 1RM",
                    )
                }
            }

            // SESSION VOLUME chart
            item(key = "volume_chart") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Session volume ($weightUnit)")
                    BarChartCanvas(
                        bars = volumeBars,
                        height = 152.dp,
                        unitSuffix = " $weightUnit",
                        emptyMessage = "No completed working sets in range",
                    )
                }
            }

            // RECENT SETS hairline list
            item(key = "recent_header") {
                SectionHeader(title = "Recent sets")
            }

            if (state.recentSets.isEmpty()) {
                item(key = "recent_empty") {
                    Text(
                        text = "No completed working sets logged in this range.",
                        style = type.caption,
                        color = colors.textMuted,
                    )
                }
            } else {
                itemsIndexed(
                    items = state.recentSets,
                    key = { idx, item -> "set_${item.sessionId}_${item.sessionStartedAt}_$idx" },
                ) { _, set ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = spacing.touchTargetMin),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${UnitConverter.formatWeight(set.weightKg, state.unitSystem)} × ${set.reps}",
                                style = type.bodyNumeric,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = formatTrendDate(set.sessionStartedAt),
                                style = type.caption,
                                color = colors.textSecondary,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "EST. 1RM",
                                style = type.sectionLabel,
                                color = colors.textMuted,
                            )
                            Text(
                                text = UnitConverter.formatWeight(set.estimatedOneRepMaxKg, state.unitSystem),
                                style = type.bodyNumeric,
                                color = colors.accent,
                            )
                        }
                    }
                    HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(spacing.md))
            }
        }
    }
}

private fun formatTrendDate(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
}

private fun formatVolume(value: Double): String {
    val rounded = value.roundToInt()
    return if (abs(value) >= 1000.0) {
        String.format(Locale.US, "%,d", rounded)
    } else if (abs(value - rounded) < 0.05) {
        rounded.toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
