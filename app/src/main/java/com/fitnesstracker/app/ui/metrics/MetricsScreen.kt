package com.fitnesstracker.app.ui.metrics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.Exercise
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.ui.components.BarChartCanvas
import com.fitnesstracker.app.ui.components.BarDatum
import com.fitnesstracker.app.ui.components.ChartPoint
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.LineChartCanvas
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.components.SegmentedRangeSwitch
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MetricsScreen(
    onOpenExerciseTrend: (Long) -> Unit,
) {
    val viewModel: MetricsViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    MetricsContent(
        state = state,
        onSelectRange = viewModel::selectRange,
        onSelectExercise = viewModel::selectExercise,
        onOpenExerciseTrend = onOpenExerciseTrend,
    )
}

@Composable
private fun MetricsContent(
    state: MetricsUiState,
    onSelectRange: (TimeRange) -> Unit,
    onSelectExercise: (Long) -> Unit,
    onOpenExerciseTrend: (Long) -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val rangeOptions = remember { TimeRange.entries.map { it.label } }
    val selectedRangeIndex = TimeRange.entries.indexOf(state.selectedRange).coerceAtLeast(0)

    val weightUnit = UnitConverter.weightUnit(state.unitSystem)
    val distanceUnit = UnitConverter.distanceUnit(state.unitSystem)

    val volumeBars = remember(state.weeklyVolume, state.unitSystem) {
        state.weeklyVolume.mapIndexed { idx, pt ->
            val v = UnitConverter.kgToDisplay(pt.value, state.unitSystem)
            BarDatum(
                label = pt.label,
                value = v.toFloat(),
                formattedValue = "${formatCompactMetric(v)} $weightUnit",
                isHighlighted = idx == state.weeklyVolume.lastIndex,
            )
        }
    }

    val topLiftPoints = remember(state.topLiftSeries, state.unitSystem) {
        state.topLiftSeries.map { pt ->
            val v = UnitConverter.kgToDisplay(pt.value, state.unitSystem)
            ChartPoint(
                xLabel = pt.label,
                value = v.toFloat(),
                tooltipTitle = pt.label,
                tooltipValue = String.format(Locale.US, "%.1f %s", v, weightUnit),
            )
        }
    }

    val distanceBars = remember(state.weeklyDistance, state.unitSystem) {
        state.weeklyDistance.mapIndexed { idx, pt ->
            val d = UnitConverter.metersToDisplayDistance(pt.value, state.unitSystem)
            BarDatum(
                label = pt.label,
                value = d.toFloat(),
                formattedValue = String.format(Locale.US, "%.2f %s", d, distanceUnit),
                isHighlighted = idx == state.weeklyDistance.lastIndex,
            )
        }
    }

    val weightPoints = remember(state.weightSeries, state.unitSystem) {
        state.weightSeries.map { pt ->
            val w = UnitConverter.kgToDisplay(pt.value, state.unitSystem)
            ChartPoint(
                xLabel = pt.label,
                value = w.toFloat(),
                tooltipTitle = pt.label,
                tooltipValue = String.format(Locale.US, "%.1f %s", w, weightUnit),
            )
        }
    }

    var dropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "ANALYTICS",
                style = type.sectionLabel,
                color = colors.textMuted,
                maxLines = 1,
            )
            Text(
                text = "Metrics",
                style = type.screenTitle,
                color = colors.textPrimary,
                maxLines = 1,
            )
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
                    EmptyState(
                        title = "Unable to load metrics",
                        detail = msg,
                    )
                }
            }

            // Segmented range switch: 4W · 12W · 1Y · ALL
            item(key = "range_switch") {
                SegmentedRangeSwitch(
                    options = rangeOptions,
                    selectedIndex = selectedRangeIndex,
                    onSelect = { idx -> onSelectRange(TimeRange.entries[idx]) },
                )
            }

            // WEEKLY VOLUME
            item(key = "weekly_volume") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Weekly volume ($weightUnit)")
                    BarChartCanvas(
                        bars = volumeBars,
                        height = 160.dp,
                        unitSuffix = " $weightUnit",
                        emptyMessage = "No strength volume in range",
                    )
                }
            }

            // TOP LIFT EST. 1RM
            item(key = "top_lift") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    val selectedEx = state.selectedExercise
                    SectionHeader(
                        title = "Top lift est. 1RM ($weightUnit)",
                        actionLabel = if (selectedEx != null) "Full history" else null,
                        onActionClick = selectedEx?.let { ex -> { onOpenExerciseTrend(ex.id) } },
                    )

                    if (state.exercises.isNotEmpty()) {
                        ExerciseSelectorBar(
                            exercises = state.exercises,
                            selectedExercise = selectedEx,
                            dropdownExpanded = dropdownExpanded,
                            onToggleDropdown = { dropdownExpanded = it },
                            onSelectExercise = { exId ->
                                dropdownExpanded = false
                                onSelectExercise(exId)
                            },
                        )
                    }

                    LineChartCanvas(
                        points = topLiftPoints,
                        height = 176.dp,
                        unitSuffix = " $weightUnit",
                        emptyMessage = "Log 2+ working sessions for ${selectedEx?.name ?: "this lift"}",
                    )
                }
            }

            // WEEKLY DISTANCE
            item(key = "weekly_distance") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Weekly distance ($distanceUnit)")
                    BarChartCanvas(
                        bars = distanceBars,
                        height = 152.dp,
                        unitSuffix = " $distanceUnit",
                        emptyMessage = "No cardio distance in range",
                    )
                }
            }

            // BODY WEIGHT TREND
            item(key = "body_weight") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Body weight trend ($weightUnit)")
                    LineChartCanvas(
                        points = weightPoints,
                        height = 164.dp,
                        unitSuffix = " $weightUnit",
                        emptyMessage = "Log 2+ weigh-ins in range",
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(spacing.md))
            }
        }
    }
}

@Composable
private fun ExerciseSelectorBar(
    exercises: List<Exercise>,
    selectedExercise: Exercise?,
    dropdownExpanded: Boolean,
    onToggleDropdown: (Boolean) -> Unit,
    onSelectExercise: (Long) -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .background(colors.surface, RoundedCornerShape(radii.sm))
                    .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
                    .clickable { onToggleDropdown(true) }
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedExercise?.name ?: "Select exercise",
                    style = type.bodyNumeric,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "CHANGE",
                    style = type.sectionLabel,
                    color = colors.accent,
                    modifier = Modifier.padding(start = spacing.sm),
                )
            }

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { onToggleDropdown(false) },
                containerColor = colors.surface,
                modifier = Modifier.heightIn(max = 320.dp),
            ) {
                exercises.forEach { exercise ->
                    val isSelected = exercise.id == selectedExercise?.id
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = exercise.name,
                                    style = type.body.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${exercise.muscleGroup.label} · ${exercise.equipment.label}",
                                    style = type.caption,
                                    color = colors.textMuted,
                                )
                            }
                        },
                        onClick = { onSelectExercise(exercise.id) },
                    )
                }
            }
        }

        // Quick-access compound chips
        val quickPicks = remember(exercises, selectedExercise) {
            val compounds = exercises.filter { ex ->
                ex.name.contains("bench", true) ||
                    ex.name.contains("squat", true) ||
                    ex.name.contains("deadlift", true) ||
                    ex.name.contains("overhead press", true) ||
                    ex.name.contains("barbell row", true)
            }.take(6)
            val base = compounds.ifEmpty { exercises.take(6) }
            if (selectedExercise != null && base.none { it.id == selectedExercise.id }) {
                listOf(selectedExercise) + base
            } else {
                base
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            items(quickPicks, key = { it.id }) { ex ->
                val isSelected = ex.id == selectedExercise?.id
                Text(
                    text = ex.name,
                    style = type.caption.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (isSelected) colors.accentOn else colors.textSecondary,
                    maxLines = 1,
                    modifier = Modifier
                        .background(
                            if (isSelected) colors.accent else colors.surface,
                            RoundedCornerShape(radii.sm),
                        )
                        .border(
                            spacing.hairline,
                            if (isSelected) colors.accent else colors.hairline,
                            RoundedCornerShape(radii.sm),
                        )
                        .clickable { onSelectExercise(ex.id) }
                        .padding(horizontal = spacing.sm, vertical = 6.dp),
                )
            }
        }
    }
}

private fun formatCompactMetric(value: Double): String {
    val rounded = value.roundToInt()
    return if (abs(value) >= 1000.0) {
        String.format(Locale.US, "%,d", rounded)
    } else if (abs(value - rounded) < 0.05) {
        rounded.toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
