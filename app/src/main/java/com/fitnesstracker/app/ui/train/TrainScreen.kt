package com.fitnesstracker.app.ui.train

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.fitnesstracker.app.domain.model.Routine
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WorkoutSession
import com.fitnesstracker.app.domain.model.WorkoutSessionDetail
import com.fitnesstracker.app.ui.components.DangerButton
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.HairlineRow
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.theme.TelemetryTheme

@Composable
fun TrainScreen(
    onOpenActiveWorkout: (Long) -> Unit,
    onOpenRoutineEditor: (Long?) -> Unit,
    onOpenExerciseLibrary: () -> Unit,
    onOpenExerciseTrend: (Long) -> Unit,
) {
    val viewModel: TrainViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleteConfirmSessionId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TrainEvent.OpenActiveWorkout -> onOpenActiveWorkout(event.sessionId)
            }
        }
    }

    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Screen Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Train",
                style = type.screenTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Exercises",
                style = type.caption.copy(fontWeight = FontWeight.Medium),
                color = colors.accent,
                modifier = Modifier
                    .clickable(onClick = onOpenExerciseLibrary)
                    .padding(horizontal = spacing.xs, vertical = spacing.xs),
            )
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = spacing.xxl),
        ) {
            // Active session banner or quick start CTA
            item(key = "quick_start") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    val active = state.activeSession
                    if (active != null) {
                        ActiveSessionBanner(
                            session = active,
                            onResume = { onOpenActiveWorkout(active.id) },
                        )
                    } else {
                        PrimaryButton(
                            text = "Start empty workout",
                            onClick = viewModel::startEmptyWorkout,
                            fullWidth = true,
                        )
                    }
                }
            }

            // Routines section
            item(key = "routines_header") {
                SectionHeader(
                    title = "Routines",
                    actionLabel = "+ New",
                    onActionClick = { onOpenRoutineEditor(null) },
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
            }

            if (state.isLoading) {
                item(key = "routines_loading") {
                    Text(
                        text = "Loading…",
                        style = type.caption,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.lg),
                    )
                }
            } else if (state.routines.isEmpty()) {
                item(key = "routines_empty") {
                    EmptyState(
                        title = "No routines saved",
                        detail = "Build a repeatable session template.",
                        actionLabel = "Create routine",
                        onActionClick = { onOpenRoutineEditor(null) },
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                    )
                }
            } else {
                items(
                    items = state.routines,
                    key = { "routine_${it.id}" },
                ) { routine ->
                    RoutineRow(
                        routine = routine,
                        onStart = { viewModel.onRoutineClicked(routine.id) },
                        onEdit = { onOpenRoutineEditor(routine.id) },
                    )
                }
            }

            // Exercise library hairline link
            item(key = "exercises_header") {
                Spacer(modifier = Modifier.height(spacing.lg))
                SectionHeader(
                    title = "Exercises",
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
            }

            item(key = "exercises_link") {
                HairlineRow(
                    title = "Exercise library",
                    subtitle = "Search, filter by muscle group, add custom",
                    showChevron = true,
                    onClick = onOpenExerciseLibrary,
                )
            }

            // Recent completed sessions
            item(key = "history_header") {
                Spacer(modifier = Modifier.height(spacing.lg))
                SectionHeader(
                    title = "Recent History",
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
            }

            if (!state.isLoading && state.recentSessions.isEmpty()) {
                item(key = "history_empty") {
                    EmptyState(
                        title = "No workouts logged",
                        detail = "Completed sessions appear here.",
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                    )
                }
            } else {
                items(
                    items = state.recentSessions,
                    key = { "session_${it.id}" },
                ) { session ->
                    HistorySessionRow(
                        session = session,
                        unitSystem = state.unitSystem,
                        onClick = { viewModel.openSessionSummary(session.id) },
                    )
                }
            }
        }
    }

    // Active workout conflict confirmation
    if (state.pendingRoutineId != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPendingRoutine,
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = RoundedCornerShape(TelemetryTheme.radii.md),
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "Workout in progress",
                    style = type.screenTitle,
                )
            },
            text = {
                Text(
                    text = "Resume \"${state.activeSession?.name.orEmpty()}\" or discard it to start the selected routine.",
                    style = type.body,
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = "Resume active",
                    onClick = viewModel::resumeActiveWorkout,
                )
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    TextButton(onClick = viewModel::dismissPendingRoutine) {
                        Text(text = "Cancel", color = colors.textSecondary)
                    }
                    TextButton(onClick = viewModel::discardAndStartPendingRoutine) {
                        Text(text = "Discard & start", color = colors.danger)
                    }
                }
            },
        )
    }

    // Completed workout summary dialog
    val summaryDetail = state.selectedSessionDetail
    if (summaryDetail != null) {
        SessionSummaryDialog(
            detail = summaryDetail,
            unitSystem = state.unitSystem,
            onDismiss = viewModel::closeSessionSummary,
            onExerciseClick = { exerciseId ->
                viewModel.closeSessionSummary()
                onOpenExerciseTrend(exerciseId)
            },
            onDeleteClick = {
                deleteConfirmSessionId = summaryDetail.session.id
            },
        )
    }

    // Delete workout confirmation
    val pendingDeleteId = deleteConfirmSessionId
    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmSessionId = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = RoundedCornerShape(TelemetryTheme.radii.md),
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "Delete workout",
                    style = type.screenTitle,
                )
            },
            text = {
                Text(
                    text = "This permanently removes the session and all logged sets.",
                    style = type.body,
                )
            },
            confirmButton = {
                DangerButton(
                    text = "Delete",
                    onClick = {
                        deleteConfirmSessionId = null
                        viewModel.deleteSession(pendingDeleteId)
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmSessionId = null }) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun ActiveSessionBanner(
    session: WorkoutSession,
    onResume: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(radii.md))
            .border(spacing.hairline, colors.accent, RoundedCornerShape(radii.md))
            .clickable(onClick = onResume)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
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
                text = session.name,
                style = type.body.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${TrainFormatters.plural(session.completedSetCount, "set")} done",
                style = type.caption,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.width(spacing.md))
        Text(
            text = "Resume",
            style = type.bodyNumeric.copy(fontWeight = FontWeight.SemiBold),
            color = colors.accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun RoutineRow(
    routine: Routine,
    onStart: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    val subtitle = buildString {
        append(TrainFormatters.plural(routine.exerciseCount, "exercise"))
        append(" · ")
        append(TrainFormatters.plural(routine.totalTargetSets, "set"))
        append(" · ")
        append(
            if (routine.lastUsedAt > 0L) {
                "Last ${TrainFormatters.formatDate(routine.lastUsedAt)}"
            } else {
                "Never"
            },
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = spacing.touchTargetMin)
                .clickable(onClick = onStart)
                .padding(start = spacing.lg, end = spacing.sm, top = spacing.md, bottom = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = routine.name,
                    style = type.body.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = type.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(spacing.sm))
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit ${routine.name}",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
    }
}

@Composable
private fun HistorySessionRow(
    session: WorkoutSession,
    unitSystem: UnitSystem,
    onClick: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val durationText = UnitConverter.formatDuration(session.durationMs())
    val subtitle = buildString {
        append(TrainFormatters.formatDate(session.startedAt))
        append(" · ")
        append(durationText)
        append(" · ")
        append(TrainFormatters.plural(session.completedSetCount, "set"))
    }
    val volumeText = TrainFormatters.formatVolume(session.totalVolumeKg, unitSystem)

    HairlineRow(
        title = session.name,
        subtitle = subtitle,
        onClick = onClick,
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (session.prCount > 0) {
                    Text(
                        text = if (session.prCount == 1) "PR" else "${session.prCount} PR",
                        style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                        modifier = Modifier
                            .border(
                                width = spacing.hairline,
                                color = colors.accent,
                                shape = RoundedCornerShape(radii.sm),
                            )
                            .padding(horizontal = spacing.xs + 2.dp, vertical = 1.dp),
                    )
                }
                Text(
                    text = volumeText,
                    style = type.bodyNumeric,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            }
        },
    )
}

@Composable
private fun SessionSummaryDialog(
    detail: WorkoutSessionDetail,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    onDeleteClick: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val session = detail.session

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        shape = RoundedCornerShape(radii.md),
        tonalElevation = 0.dp,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = session.name,
                    style = type.screenTitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${TrainFormatters.formatDate(session.startedAt)} · ${UnitConverter.formatDuration(session.durationMs())} · ${TrainFormatters.formatVolume(session.totalVolumeKg, unitSystem)}",
                    style = type.caption,
                    color = colors.textSecondary,
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (detail.exerciseGroups.isEmpty()) {
                    item {
                        Text(
                            text = "No sets recorded.",
                            style = type.caption,
                            color = colors.textMuted,
                        )
                    }
                } else {
                    items(
                        items = detail.exerciseGroups,
                        key = { it.exercise.id },
                    ) { group ->
                        val completedSets = group.sets.filter { it.isCompleted }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onExerciseClick(group.exercise.id) },
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = group.exercise.name,
                                    style = type.body.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "Trend",
                                    style = type.caption,
                                    color = colors.accent,
                                    modifier = Modifier.padding(start = spacing.sm),
                                )
                            }
                            if (completedSets.isEmpty()) {
                                Text(
                                    text = "No completed sets",
                                    style = type.caption,
                                    color = colors.textMuted,
                                )
                            } else {
                                completedSets.forEachIndexed { idx, set ->
                                    val prefix = if (set.isWarmup) "W" else "${idx + 1}"
                                    val weight = UnitConverter.formatWeight(set.weightKg, unitSystem)
                                    val prSuffix = if (set.isPr) " · PR" else ""
                                    Text(
                                        text = "$prefix  $weight × ${set.reps}$prSuffix",
                                        style = type.caption,
                                        color = if (set.isPr) colors.accent else colors.textSecondary,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(spacing.xs))
                            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
                        }
                    }
                }
                if (session.notes.isNotBlank()) {
                    item {
                        Box(modifier = Modifier.padding(top = spacing.xs)) {
                            Text(
                                text = session.notes,
                                style = type.caption,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            SecondaryButton(text = "Close", onClick = onDismiss)
        },
        dismissButton = {
            TextButton(onClick = onDeleteClick) {
                Text(text = "Delete", color = colors.danger)
            }
        },
    )
}
