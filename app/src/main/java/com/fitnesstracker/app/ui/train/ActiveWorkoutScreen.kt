package com.fitnesstracker.app.ui.train

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.FitnessTrackerApp
import com.fitnesstracker.app.R
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WorkoutExerciseGroup
import com.fitnesstracker.app.domain.model.WorkoutSet
import com.fitnesstracker.app.ui.components.DangerButton
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.RestTimerBanner
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import kotlinx.coroutines.delay

private const val REST_TIMER_NOTIFICATION_ID = 2001

@Composable
fun ActiveWorkoutScreen(
    sessionId: Long,
    onNavigateBack: () -> Unit,
    onOpenExerciseLibrary: (sessionId: Long) -> Unit,
    onFinished: () -> Unit,
) {
    val viewModel: ActiveWorkoutViewModel = hiltViewModel()
    LaunchedEffect(sessionId) {
        viewModel.bindSession(sessionId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val detail = state.sessionDetail
    val session = detail?.session
    val unitSystem = state.unitSystem
    val weightUnitLabel = UnitConverter.weightUnit(unitSystem).uppercase()

    // Live elapsed clock ticking every second anchored to startedAt
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session?.id, session?.endedAt) {
        if (session != null && session.isInProgress) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    // Editable title and notes drafts
    var titleDraft by remember(session?.id) { mutableStateOf(session?.name.orEmpty()) }
    var notesDraft by remember(session?.id) { mutableStateOf(session?.notes.orEmpty()) }
    LaunchedEffect(session?.id, session?.name) {
        if (session != null && titleDraft.isEmpty()) {
            titleDraft = session.name
        }
    }
    LaunchedEffect(session?.id, session?.notes) {
        if (session != null && notesDraft.isEmpty() && session.notes.isNotEmpty()) {
            notesDraft = session.notes
        }
    }

    // Per-set drafts keyed by set.id; tracks whether weight was edited for lossless SI conversion
    val weightDrafts = remember { mutableStateMapOf<Long, String>() }
    val repsDrafts = remember { mutableStateMapOf<Long, String>() }
    val weightEditedFlags = remember { mutableStateMapOf<Long, Boolean>() }
    var lastUnitSystem by remember { mutableStateOf(unitSystem) }

    LaunchedEffect(unitSystem, detail?.exerciseGroups) {
        val unitChanged = lastUnitSystem != unitSystem
        if (unitChanged) {
            lastUnitSystem = unitSystem
            weightDrafts.clear()
            weightEditedFlags.clear()
        }
        val sets = detail?.exerciseGroups?.flatMap { it.sets }.orEmpty()
        val validIds = sets.map { it.id }.toSet()
        weightDrafts.keys.filter { it !in validIds }.forEach { weightDrafts.remove(it) }
        repsDrafts.keys.filter { it !in validIds }.forEach { repsDrafts.remove(it) }
        weightEditedFlags.keys.filter { it !in validIds }.forEach { weightEditedFlags.remove(it) }

        sets.forEach { set ->
            if (!weightDrafts.containsKey(set.id)) {
                weightDrafts[set.id] = TrainFormatters.formatWeightInput(set.weightKg, unitSystem)
            }
            if (!repsDrafts.containsKey(set.id)) {
                repsDrafts[set.id] = if (set.reps > 0) set.reps.toString() else ""
            }
        }
    }

    var overflowExpanded by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var removeExerciseConfirm by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var prToastText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prToastText) {
        if (prToastText != null) {
            delay(3_000L)
            prToastText = null
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ActiveWorkoutEvent.SetCompleted -> {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                is ActiveWorkoutEvent.PrAchieved -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val est1Rm = UnitConverter.formatWeight(event.estOneRepMaxKg, state.unitSystem)
                    prToastText = "PR · ${event.exerciseName} · Est. 1RM $est1Rm"
                }
                ActiveWorkoutEvent.RestTimerFinished -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    postRestTimerNotification(context)
                }
                ActiveWorkoutEvent.Finished -> onFinished()
                ActiveWorkoutEvent.Discarded -> onNavigateBack()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding(),
    ) {
        // Sticky header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = spacing.xs, end = spacing.sm, top = spacing.sm, bottom = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    if (session != null) {
                        viewModel.updateMetadata(titleDraft.ifBlank { session.name }, notesDraft)
                    }
                    onNavigateBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = spacing.xs),
                ) {
                    BasicTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        singleLine = true,
                        textStyle = type.screenTitle.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focus ->
                                if (!focus.isFocused && session != null && titleDraft != session.name) {
                                    viewModel.updateMetadata(titleDraft.ifBlank { session.name }, notesDraft)
                                }
                            },
                        decorationBox = { innerTextField ->
                            if (titleDraft.isEmpty()) {
                                Text(
                                    text = "Workout",
                                    style = type.screenTitle,
                                    color = colors.textMuted,
                                )
                            }
                            innerTextField()
                        },
                    )
                    Text(
                        text = TrainFormatters.formatElapsedTimer(session?.durationMs(nowMillis) ?: 0L),
                        style = type.monoTimer.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                        ),
                        color = colors.accent,
                        maxLines = 1,
                    )
                }

                Spacer(modifier = Modifier.width(spacing.sm))

                PrimaryButton(
                    text = "Finish",
                    enabled = session != null && !state.isBusy,
                    onClick = {
                        val allSets = detail?.exerciseGroups?.flatMap { it.sets }.orEmpty()
                        val pendingEdits = allSets.map { set ->
                            Triple(
                                set,
                                weightDrafts[set.id] ?: TrainFormatters.formatWeightInput(set.weightKg, unitSystem),
                                repsDrafts[set.id] ?: set.reps.toString(),
                            )
                        }
                        val editedIds = weightEditedFlags.filterValues { it }.keys.toSet()
                        viewModel.finishWorkout(
                            titleDraft = titleDraft.ifBlank { session?.name ?: "Workout" },
                            notesDraft = notesDraft,
                            pendingEdits = pendingEdits,
                            editedWeightSetIds = editedIds,
                        )
                    },
                )

                Box {
                    IconButton(onClick = { overflowExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More options",
                            tint = colors.textSecondary,
                        )
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        containerColor = colors.surfaceRaised,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Workout notes",
                                    style = type.body,
                                    color = colors.textPrimary,
                                )
                            },
                            onClick = {
                                overflowExpanded = false
                                showNotesDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Start rest timer (${state.defaultRestSeconds}s)",
                                    style = type.body,
                                    color = colors.textPrimary,
                                )
                            },
                            onClick = {
                                overflowExpanded = false
                                viewModel.startRestTimer(state.defaultRestSeconds)
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Discard workout",
                                    style = type.body,
                                    color = colors.danger,
                                )
                            },
                            onClick = {
                                overflowExpanded = false
                                showDiscardDialog = true
                            },
                        )
                    }
                }
            }
            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
        }

        // Inline PR confirmation banner
        val activePrBanner = prToastText
        if (activePrBanner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.accent.copy(alpha = 0.14f))
                    .clickable { prToastText = null }
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = activePrBanner,
                    style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(thickness = spacing.hairline, color = colors.accent.copy(alpha = 0.4f))
        }

        // Inline Rest Timer Banner
        if (state.restTimer.isRunning) {
            RestTimerBanner(
                remainingSeconds = state.restTimer.remainingSeconds,
                totalSeconds = state.restTimer.totalSeconds,
                onSubtract15s = { viewModel.adjustRestTimer(-15) },
                onAdd15s = { viewModel.adjustRestTimer(15) },
                onSkip = viewModel::skipRestTimer,
            )
        }

        // Body
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "Loading…", style = type.caption, color = colors.textMuted)
                }
            }
            detail == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "Workout not found",
                        detail = "Session may have been discarded.",
                        actionLabel = "Back",
                        onActionClick = onNavigateBack,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = spacing.xxl),
                ) {
                    if (detail.exerciseGroups.isEmpty()) {
                        item(key = "empty_exercises") {
                            EmptyState(
                                title = "No exercises added",
                                detail = "Add movements to log sets.",
                                actionLabel = "Add exercise",
                                onActionClick = { onOpenExerciseLibrary(sessionId) },
                                modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.xl),
                            )
                        }
                    } else {
                        items(
                            items = detail.exerciseGroups,
                            key = { "group_${it.exercise.id}" },
                        ) { group ->
                            ExerciseBlock(
                                group = group,
                                weightUnitLabel = weightUnitLabel,
                                unitSystem = unitSystem,
                                weightDraftFor = { set ->
                                    weightDrafts[set.id]
                                        ?: TrainFormatters.formatWeightInput(set.weightKg, unitSystem)
                                },
                                repsDraftFor = { set ->
                                    repsDrafts[set.id]
                                        ?: if (set.reps > 0) set.reps.toString() else ""
                                },
                                onWeightChange = { set, value ->
                                    weightDrafts[set.id] = value
                                    weightEditedFlags[set.id] = true
                                },
                                onRepsChange = { set, value ->
                                    repsDrafts[set.id] = value.filter { it.isDigit() }
                                },
                                onFlushDraft = { set ->
                                    viewModel.saveSetDraft(
                                        set = set,
                                        weightInput = weightDrafts[set.id]
                                            ?: TrainFormatters.formatWeightInput(set.weightKg, unitSystem),
                                        repsInput = repsDrafts[set.id] ?: set.reps.toString(),
                                        weightEdited = weightEditedFlags[set.id] == true,
                                        unitSystem = unitSystem,
                                    )
                                },
                                onApplyPrev = { set, prev ->
                                    weightDrafts[set.id] = TrainFormatters.formatWeightInput(prev.weightKg, unitSystem)
                                    weightEditedFlags[set.id] = true
                                    repsDrafts[set.id] = prev.reps.toString()
                                    viewModel.saveSetDraft(
                                        set = set,
                                        weightInput = weightDrafts[set.id].orEmpty(),
                                        repsInput = repsDrafts[set.id].orEmpty(),
                                        weightEdited = true,
                                        unitSystem = unitSystem,
                                    )
                                },
                                onToggleWarmup = { set ->
                                    viewModel.toggleWarmup(
                                        set = set,
                                        weightInput = weightDrafts[set.id]
                                            ?: TrainFormatters.formatWeightInput(set.weightKg, unitSystem),
                                        repsInput = repsDrafts[set.id] ?: set.reps.toString(),
                                        weightEdited = weightEditedFlags[set.id] == true,
                                        unitSystem = unitSystem,
                                    )
                                },
                                onToggleComplete = { set ->
                                    viewModel.toggleCompleteSet(
                                        exerciseName = group.exercise.name,
                                        set = set,
                                        weightInput = weightDrafts[set.id]
                                            ?: TrainFormatters.formatWeightInput(set.weightKg, unitSystem),
                                        repsInput = repsDrafts[set.id] ?: set.reps.toString(),
                                        weightEdited = weightEditedFlags[set.id] == true,
                                        unitSystem = unitSystem,
                                    )
                                },
                                onDeleteSet = { set ->
                                    viewModel.deleteSet(set.id)
                                },
                                onAddSet = {
                                    viewModel.addSet(group.exercise.id)
                                },
                                onRemoveExercise = {
                                    removeExerciseConfirm = group.exercise.id to group.exercise.name
                                },
                            )
                        }

                        item(key = "add_exercise_footer") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.lg, vertical = spacing.lg),
                            ) {
                                SecondaryButton(
                                    text = "Add exercise",
                                    onClick = { onOpenExerciseLibrary(sessionId) },
                                    fullWidth = true,
                                )
                            }
                        }
                    }

                    if (notesDraft.isNotBlank()) {
                        item(key = "notes_preview") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showNotesDialog = true }
                                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                SectionHeader(title = "Notes", showDivider = false)
                                Text(
                                    text = notesDraft,
                                    style = type.caption,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Discard confirmation dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = RoundedCornerShape(radii.md),
            tonalElevation = 0.dp,
            title = { Text(text = "Discard workout", style = type.screenTitle) },
            text = {
                Text(
                    text = "All sets logged in this session will be deleted.",
                    style = type.body,
                )
            },
            confirmButton = {
                DangerButton(
                    text = "Discard",
                    onClick = {
                        showDiscardDialog = false
                        viewModel.discardWorkout()
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            },
        )
    }

    // Remove exercise confirmation
    val pendingRemove = removeExerciseConfirm
    if (pendingRemove != null) {
        AlertDialog(
            onDismissRequest = { removeExerciseConfirm = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = RoundedCornerShape(radii.md),
            tonalElevation = 0.dp,
            title = { Text(text = "Remove exercise", style = type.screenTitle) },
            text = {
                Text(
                    text = "Remove ${pendingRemove.second} and its sets from this workout?",
                    style = type.body,
                )
            },
            confirmButton = {
                DangerButton(
                    text = "Remove",
                    onClick = {
                        removeExerciseConfirm = null
                        viewModel.removeExercise(pendingRemove.first)
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { removeExerciseConfirm = null }) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            },
        )
    }

    // Notes dialog
    if (showNotesDialog) {
        var tempNotes by remember(notesDraft) { mutableStateOf(notesDraft) }
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textPrimary,
            shape = RoundedCornerShape(radii.md),
            tonalElevation = 0.dp,
            title = { Text(text = "Workout notes", style = type.screenTitle) },
            text = {
                OutlinedTextField(
                    value = tempNotes,
                    onValueChange = { tempNotes = it },
                    placeholder = { Text("Session notes", color = colors.textMuted) },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        focusedContainerColor = colors.surfaceRaised,
                        unfocusedContainerColor = colors.surfaceRaised,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent,
                    ),
                    shape = RoundedCornerShape(radii.sm),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = "Save",
                    onClick = {
                        notesDraft = tempNotes
                        showNotesDialog = false
                        viewModel.updateMetadata(titleDraft.ifBlank { session?.name ?: "Workout" }, notesDraft)
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun ExerciseBlock(
    group: WorkoutExerciseGroup,
    weightUnitLabel: String,
    unitSystem: UnitSystem,
    weightDraftFor: (WorkoutSet) -> String,
    repsDraftFor: (WorkoutSet) -> String,
    onWeightChange: (WorkoutSet, String) -> Unit,
    onRepsChange: (WorkoutSet, String) -> Unit,
    onFlushDraft: (WorkoutSet) -> Unit,
    onApplyPrev: (WorkoutSet, WorkoutSet) -> Unit,
    onToggleWarmup: (WorkoutSet) -> Unit,
    onToggleComplete: (WorkoutSet) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    onAddSet: () -> Unit,
    onRemoveExercise: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background),
    ) {
        // Exercise header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.lg, end = spacing.sm, top = spacing.lg, bottom = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.exercise.name,
                    style = type.body.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${group.exercise.muscleGroup.label} · ${group.exercise.equipment.label}",
                    style = type.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            TextButton(onClick = onRemoveExercise) {
                Text(
                    text = "Remove",
                    style = type.caption,
                    color = colors.textMuted,
                )
            }
        }

        // Tabular column labels: SET · PREV · KG/LB · REPS · ✓
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = "SET",
                style = type.sectionLabel,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(34.dp),
            )
            Text(
                text = "PREV",
                style = type.sectionLabel,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(64.dp),
            )
            Text(
                text = weightUnitLabel,
                style = type.sectionLabel,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "REPS",
                style = type.sectionLabel,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.8f),
            )
            Box(modifier = Modifier.width(40.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(modifier = Modifier.width(28.dp))
        }

        // Set rows with working-set numbering (warm-up sets display "W")
        var workingIndex = 0
        group.sets.forEachIndexed { idx, set ->
            val setLabel = if (set.isWarmup) {
                "W"
            } else {
                workingIndex += 1
                workingIndex.toString()
            }
            val prevSet = group.previousSets.getOrNull(idx)
            SetRow(
                set = set,
                setLabel = setLabel,
                prevSet = prevSet,
                unitSystem = unitSystem,
                weightText = weightDraftFor(set),
                repsText = repsDraftFor(set),
                onWeightChange = { onWeightChange(set, it) },
                onRepsChange = { onRepsChange(set, it) },
                onFlushDraft = { onFlushDraft(set) },
                onApplyPrev = { if (prevSet != null) onApplyPrev(set, prevSet) },
                onToggleWarmup = { onToggleWarmup(set) },
                onToggleComplete = { onToggleComplete(set) },
                onDeleteSet = { onDeleteSet(set) },
            )
        }

        // Inline Add set action
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAddSet)
                .heightIn(min = spacing.touchTargetMin)
                .padding(horizontal = spacing.lg),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = "+ Add set",
                style = type.caption.copy(fontWeight = FontWeight.Medium),
                color = colors.textSecondary,
            )
        }

        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
    }
}

@Composable
private fun SetRow(
    set: WorkoutSet,
    setLabel: String,
    prevSet: WorkoutSet?,
    unitSystem: UnitSystem,
    weightText: String,
    repsText: String,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onFlushDraft: () -> Unit,
    onApplyPrev: () -> Unit,
    onToggleWarmup: () -> Unit,
    onToggleComplete: () -> Unit,
    onDeleteSet: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val rowBg = if (set.isCompleted) colors.positive.copy(alpha = 0.08f) else colors.background
    val prevText = prevSet?.let { TrainFormatters.formatPrevSet(it.weightKg, it.reps, unitSystem) } ?: "--"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .padding(horizontal = spacing.lg, vertical = spacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            // SET / Warm-up (W) toggle
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(36.dp)
                    .background(
                        color = if (set.isWarmup) colors.accent.copy(alpha = 0.16f) else colors.surfaceRaised,
                        shape = RoundedCornerShape(radii.sm),
                    )
                    .border(
                        width = spacing.hairline,
                        color = if (set.isWarmup) colors.accent else colors.hairline,
                        shape = RoundedCornerShape(radii.sm),
                    )
                    .clickable(onClick = onToggleWarmup),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = setLabel,
                    style = type.bodyNumeric.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = if (set.isWarmup) colors.accent else colors.textPrimary,
                    maxLines = 1,
                )
            }

            // PREV ghost value (tap to copy into current inputs)
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(36.dp)
                    .then(if (prevSet != null) Modifier.clickable(onClick = onApplyPrev) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = prevText,
                    style = type.caption,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Weight input
            NumericCellInput(
                value = weightText,
                onValueChange = onWeightChange,
                onBlur = onFlushDraft,
                placeholder = "0",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f),
            )

            // Reps input
            NumericCellInput(
                value = repsText,
                onValueChange = onRepsChange,
                onBlur = onFlushDraft,
                placeholder = "0",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(0.8f),
            )

            // Complete checkbox button
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(36.dp)
                    .background(
                        color = if (set.isCompleted) colors.accent else colors.surfaceRaised,
                        shape = RoundedCornerShape(radii.sm),
                    )
                    .border(
                        width = spacing.hairline,
                        color = if (set.isCompleted) colors.accent else colors.hairline,
                        shape = RoundedCornerShape(radii.sm),
                    )
                    .clickable(onClick = onToggleComplete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = if (set.isCompleted) "Mark set incomplete" else "Complete set",
                    tint = if (set.isCompleted) colors.accentOn else colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }

            // Delete set icon
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(36.dp)
                    .clickable(onClick = onDeleteSet),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Delete set",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // PR indicator tag row when Epley 1RM PR is achieved
        if (set.isCompleted && set.isPr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, start = 38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = "PR",
                    style = type.sectionLabel,
                    color = colors.accent,
                    modifier = Modifier
                        .background(colors.accent.copy(alpha = 0.14f), RoundedCornerShape(radii.sm))
                        .border(spacing.hairline, colors.accent, RoundedCornerShape(radii.sm))
                        .padding(horizontal = spacing.xs + 2.dp, vertical = 1.dp),
                )
                Text(
                    text = "Est. 1RM ${UnitConverter.formatWeight(set.estimatedOneRepMaxKg, unitSystem)}",
                    style = type.caption,
                    color = colors.accent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NumericCellInput(
    value: String,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    var hasFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(36.dp)
            .background(colors.surfaceRaised, RoundedCornerShape(radii.sm))
            .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
            .padding(horizontal = spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = type.bodyNumeric.copy(
                fontSize = 14.sp,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focus ->
                    if (focus.isFocused) {
                        hasFocused = true
                    } else if (hasFocused) {
                        hasFocused = false
                        onBlur()
                    }
                },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = type.bodyNumeric.copy(
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                            ),
                            color = colors.textMuted,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

private fun postRestTimerNotification(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
    }
    val notification = NotificationCompat.Builder(context, FitnessTrackerApp.CHANNEL_REST_TIMER)
        .setSmallIcon(R.drawable.ic_stat_telemetry)
        .setContentTitle("Rest timer complete")
        .setContentText("Ready for next set.")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .build()

    runCatching {
        NotificationManagerCompat.from(context).notify(REST_TIMER_NOTIFICATION_ID, notification)
    }
}
