package com.fitnesstracker.app.ui.today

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.AppTab
import com.fitnesstracker.app.domain.model.CardioSession
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WorkoutSession
import com.fitnesstracker.app.ui.components.BarChartCanvas
import com.fitnesstracker.app.ui.components.BarDatum
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.HairlineRow
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.components.TelemetryDeltaTone
import com.fitnesstracker.app.ui.components.TelemetryMetric
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    onOpenSettings: () -> Unit,
    onStartEmptyWorkout: (Long) -> Unit,
    onOpenActiveWorkout: (Long) -> Unit,
    onStartGpsRun: () -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onOpenCardioDetail: (Long) -> Unit,
    onOpenBody: () -> Unit,
) {
    val viewModel: TodayViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    TodayContent(
        state = state,
        onOpenSettings = onOpenSettings,
        onStartEmptyWorkout = { viewModel.startEmptyWorkout(onStartEmptyWorkout) },
        onOpenActiveWorkout = onOpenActiveWorkout,
        onStartGpsRun = onStartGpsRun,
        onNavigateTab = onNavigateTab,
        onOpenCardioDetail = onOpenCardioDetail,
        onOpenBody = onOpenBody,
        onDismissError = viewModel::clearError,
    )
}

@Composable
private fun TodayContent(
    state: TodayUiState,
    onOpenSettings: () -> Unit,
    onStartEmptyWorkout: () -> Unit,
    onOpenActiveWorkout: (Long) -> Unit,
    onStartGpsRun: () -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onOpenCardioDetail: (Long) -> Unit,
    onOpenBody: () -> Unit,
    onDismissError: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val todayLabel = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
            .uppercase(Locale.US)
    }

    val volumeBars = remember(state.weeklyVolume, state.unitSystem) {
        val unit = UnitConverter.weightUnit(state.unitSystem)
        state.weeklyVolume.mapIndexed { index, point ->
            val displayVal = UnitConverter.kgToDisplay(point.value, state.unitSystem)
            BarDatum(
                label = point.label,
                value = displayVal.toFloat(),
                formattedValue = "${formatCompactNumber(displayVal)} $unit",
                isHighlighted = index == state.weeklyVolume.lastIndex,
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.lg, end = spacing.sm, top = spacing.md, bottom = spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = todayLabel,
                    style = type.sectionLabel,
                    color = colors.textMuted,
                    maxLines = 1,
                )
                Text(
                    text = "Today",
                    style = type.screenTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = colors.textSecondary,
                )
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = spacing.lg,
                vertical = spacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            // Error banner
            state.errorMessage?.let { msg ->
                item(key = "error") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.danger.copy(alpha = 0.12f), RoundedCornerShape(radii.sm))
                            .border(spacing.hairline, colors.danger.copy(alpha = 0.5f), RoundedCornerShape(radii.sm))
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = msg,
                            style = type.caption,
                            color = colors.danger,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Dismiss",
                            style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            modifier = Modifier
                                .clickable(onClick = onDismissError)
                                .padding(start = spacing.md, top = spacing.xs, bottom = spacing.xs),
                        )
                    }
                }
            }

            // Single Quick Start strip
            item(key = "quick_start") {
                QuickStartStrip(
                    activeSession = state.activeSession,
                    isStartingWorkout = state.isStartingWorkout,
                    onResumeWorkout = { id -> onOpenActiveWorkout(id) },
                    onStartWorkout = onStartEmptyWorkout,
                    onRecordRun = onStartGpsRun,
                    onLogWeight = onOpenBody,
                )
            }

            if (!state.isLoading && !state.hasAnyData) {
                item(key = "empty_fresh") {
                    EmptyState(
                        title = "No logs yet",
                        detail = "Start a workout, record a run, or log weight.",
                    )
                }
            } else {
                // LAST SESSION
                item(key = "last_session") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        SectionHeader(
                            title = "Last session",
                            actionLabel = "Train",
                            onActionClick = { onNavigateTab(AppTab.TRAIN) },
                        )
                        LastSessionBlock(
                            session = state.lastSession,
                            unitSystem = state.unitSystem,
                            onClick = { onNavigateTab(AppTab.TRAIN) },
                        )
                    }
                }

                // WEEKLY VOLUME
                item(key = "weekly_volume") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        SectionHeader(
                            title = "Weekly volume",
                            actionLabel = "Metrics",
                            onActionClick = { onNavigateTab(AppTab.METRICS) },
                        )
                        BarChartCanvas(
                            bars = volumeBars,
                            height = 144.dp,
                            unitSuffix = " ${UnitConverter.weightUnit(state.unitSystem)}",
                            emptyMessage = "No completed sets yet",
                        )
                    }
                }

                // LATEST RUN
                item(key = "latest_run") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        SectionHeader(
                            title = "Latest run",
                            actionLabel = "Cardio",
                            onActionClick = { onNavigateTab(AppTab.CARDIO) },
                        )
                        LatestRunBlock(
                            run = state.latestRun,
                            unitSystem = state.unitSystem,
                            onOpenDetail = onOpenCardioDetail,
                        )
                    }
                }

                // LATEST WEIGHT
                item(key = "latest_weight") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        SectionHeader(
                            title = "Latest weight",
                            actionLabel = "Body",
                            onActionClick = onOpenBody,
                        )
                        LatestWeightBlock(
                            weightKg = state.latestWeightKg,
                            recordedAt = state.latestWeightRecordedAt,
                            deltaKg = state.weightDeltaKg,
                            unitSystem = state.unitSystem,
                            onClick = onOpenBody,
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(spacing.md))
            }
        }
    }
}

@Composable
private fun QuickStartStrip(
    activeSession: WorkoutSession?,
    isStartingWorkout: Boolean,
    onResumeWorkout: (Long) -> Unit,
    onStartWorkout: () -> Unit,
    onRecordRun: () -> Unit,
    onLogWeight: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        if (activeSession != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(radii.sm))
                    .border(spacing.hairline, colors.accent, RoundedCornerShape(radii.sm))
                    .clickable { onResumeWorkout(activeSession.id) }
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "IN PROGRESS",
                        style = type.sectionLabel,
                        color = colors.accent,
                        maxLines = 1,
                    )
                    Text(
                        text = activeSession.name,
                        style = type.bodyNumeric,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${activeSession.completedSetCount} sets · ${UnitConverter.formatDuration(activeSession.durationMs())}",
                        style = type.caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "Resume workout",
                    style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                    modifier = Modifier.padding(start = spacing.md),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SecondaryButton(
                    text = "Record run",
                    onClick = onRecordRun,
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    text = "Log weight",
                    onClick = onLogWeight,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            PrimaryButton(
                text = if (isStartingWorkout) "Starting…" else "Start workout",
                onClick = onStartWorkout,
                enabled = !isStartingWorkout,
                fullWidth = true,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SecondaryButton(
                    text = "Record run",
                    onClick = onRecordRun,
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    text = "Log weight",
                    onClick = onLogWeight,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LastSessionBlock(
    session: WorkoutSession?,
    unitSystem: UnitSystem,
    onClick: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    if (session == null) {
        Text(
            text = "No completed sessions",
            style = type.caption,
            color = colors.textMuted,
            modifier = Modifier.padding(vertical = spacing.xs),
        )
        return
    }

    val dateStr = formatDateShort(session.startedAt)
    val unit = UnitConverter.weightUnit(unitSystem)
    val volumeStr = "${formatCompactNumber(UnitConverter.kgToDisplay(session.totalVolumeKg, unitSystem))} $unit"
    val durationStr = UnitConverter.formatDuration(session.durationMs())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        HairlineRow(
            title = session.name,
            subtitle = "$dateStr · $durationStr · ${session.completedSetCount} sets",
            trailingText = volumeStr,
            trailingColor = colors.textPrimary,
            showChevron = true,
            showDivider = session.prCount > 0,
            modifier = Modifier.fillMaxWidth(),
        )
        if (session.prCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "PERSONAL RECORDS",
                    style = type.sectionLabel,
                    color = colors.textMuted,
                )
                Text(
                    text = "${session.prCount}",
                    style = type.bodyNumeric,
                    color = colors.accent,
                )
            }
            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
        }
    }
}

@Composable
private fun LatestRunBlock(
    run: CardioSession?,
    unitSystem: UnitSystem,
    onOpenDetail: (Long) -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    if (run == null) {
        Text(
            text = "No cardio logged",
            style = type.caption,
            color = colors.textMuted,
            modifier = Modifier.padding(vertical = spacing.xs),
        )
        return
    }

    val dateStr = formatDateShort(run.startedAt)
    val distStr = UnitConverter.formatDistance(run.distanceMeters, unitSystem)
    val paceStr = UnitConverter.formatPace(run.avgPaceSecPerKm, unitSystem)
    val durStr = UnitConverter.formatDuration(run.durationMs)

    HairlineRow(
        title = "${run.activityType.label} · $dateStr",
        subtitle = "$durStr · $paceStr",
        trailingText = distStr,
        showChevron = true,
        showDivider = true,
        onClick = { onOpenDetail(run.id) },
    )
}

@Composable
private fun LatestWeightBlock(
    weightKg: Double?,
    recordedAt: Long?,
    deltaKg: Double?,
    unitSystem: UnitSystem,
    onClick: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    if (weightKg == null) {
        Text(
            text = "No weigh-ins yet",
            style = type.caption,
            color = colors.textMuted,
            modifier = Modifier.padding(vertical = spacing.xs),
        )
        return
    }

    val unit = UnitConverter.weightUnit(unitSystem)
    val displayWeight = UnitConverter.formatWeight(weightKg, unitSystem, includeUnit = false)
    val deltaText = deltaKg?.let { d ->
        val displayDelta = UnitConverter.kgToDisplay(d, unitSystem)
        val sign = if (displayDelta > 0.05) "+" else ""
        String.format(Locale.US, "%s%.1f %s", sign, displayDelta, unit)
    }
    val deltaTone = when {
        deltaKg == null || abs(deltaKg) < 0.05 -> TelemetryDeltaTone.NEUTRAL
        deltaKg < 0 -> TelemetryDeltaTone.POSITIVE
        else -> TelemetryDeltaTone.ACCENT
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.touchTargetMin)
            .clickable(onClick = onClick)
            .padding(vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        TelemetryMetric(
            label = recordedAt?.let { formatDateShort(it) } ?: "WEIGHT",
            value = displayWeight,
            unit = unit,
            deltaText = deltaText,
            deltaTone = deltaTone,
        )
        Box(
            modifier = Modifier.padding(bottom = spacing.xs),
        ) {
            Text(
                text = "Log entry",
                style = type.caption,
                color = colors.accent,
            )
        }
    }
    HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
}

private fun formatDateShort(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
}

private fun formatCompactNumber(value: Double): String {
    val rounded = value.roundToInt()
    return if (abs(value) >= 1000.0) {
        String.format(Locale.US, "%,d", rounded)
    } else if (abs(value - rounded) < 0.05) {
        rounded.toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
