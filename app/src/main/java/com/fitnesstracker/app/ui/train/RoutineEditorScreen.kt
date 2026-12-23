package com.fitnesstracker.app.ui.train

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.domain.model.Exercise
import com.fitnesstracker.app.domain.model.MuscleGroup
import com.fitnesstracker.app.ui.components.DangerButton
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.HairlineRow
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.theme.TelemetryTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
    routineId: Long?,
    onNavigateBack: () -> Unit,
) {
    val viewModel: RoutineEditorViewModel = hiltViewModel()
    LaunchedEffect(routineId) {
        viewModel.bindRoutine(routineId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPickerSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                RoutineEditorEvent.Saved,
                RoutineEditorEvent.Deleted,
                -> onNavigateBack()
            }
        }
    }

    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding(),
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(start = spacing.xs, end = spacing.md, top = spacing.sm, bottom = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = if (state.isExisting) "Edit routine" else "New routine",
                style = type.screenTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (state.isSaving) "Saving…" else "Save",
                style = type.bodyNumeric.copy(fontWeight = FontWeight.SemiBold),
                color = if (state.isSaving) colors.textMuted else colors.accent,
                modifier = Modifier
                    .clickable(enabled = !state.isSaving, onClick = viewModel::saveRoutine)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            )
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "Loading…", style = type.caption, color = colors.textMuted)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = spacing.xxl),
            ) {
                // Name & notes inputs
                item(key = "metadata") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.lg, vertical = spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = viewModel::updateName,
                            label = { Text("Routine name") },
                            placeholder = { Text("e.g. Upper A", color = colors.textMuted) },
                            singleLine = true,
                            textStyle = type.body,
                            shape = RoundedCornerShape(radii.sm),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.hairline,
                                focusedContainerColor = colors.surfaceRaised,
                                unfocusedContainerColor = colors.surfaceRaised,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedLabelColor = colors.accent,
                                unfocusedLabelColor = colors.textSecondary,
                                cursorColor = colors.accent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = state.notes,
                            onValueChange = viewModel::updateNotes,
                            label = { Text("Notes (optional)") },
                            placeholder = { Text("Progression cues or focus", color = colors.textMuted) },
                            minLines = 2,
                            maxLines = 4,
                            textStyle = type.body,
                            shape = RoundedCornerShape(radii.sm),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.hairline,
                                focusedContainerColor = colors.surfaceRaised,
                                unfocusedContainerColor = colors.surfaceRaised,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedLabelColor = colors.accent,
                                unfocusedLabelColor = colors.textSecondary,
                                cursorColor = colors.accent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Exercises section header
                item(key = "exercises_header") {
                    SectionHeader(
                        title = "Exercises (${state.exercises.size})",
                        actionLabel = "+ Add",
                        onActionClick = {
                            viewModel.resetPickerFilters()
                            showPickerSheet = true
                        },
                        modifier = Modifier.padding(horizontal = spacing.lg),
                    )
                }

                if (state.exercises.isEmpty()) {
                    item(key = "exercises_empty") {
                        EmptyState(
                            title = "No exercises added",
                            detail = "Add exercises and set target volume.",
                            actionLabel = "Add exercise",
                            onActionClick = {
                                viewModel.resetPickerFilters()
                                showPickerSheet = true
                            },
                            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = state.exercises,
                        key = { _, item -> item.draftId },
                    ) { index, item ->
                        RoutineExerciseEditorRow(
                            item = item,
                            canMoveUp = index > 0,
                            canMoveDown = index < state.exercises.lastIndex,
                            onMoveUp = { viewModel.moveExercise(item.draftId, -1) },
                            onMoveDown = { viewModel.moveExercise(item.draftId, 1) },
                            onDecrementSets = { viewModel.adjustSets(item.draftId, -1) },
                            onIncrementSets = { viewModel.adjustSets(item.draftId, 1) },
                            onDecrementReps = { viewModel.adjustReps(item.draftId, -1) },
                            onIncrementReps = { viewModel.adjustReps(item.draftId, 1) },
                            onRemove = { viewModel.removeExercise(item.draftId) },
                        )
                    }

                    item(key = "add_more_footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.lg, vertical = spacing.md),
                        ) {
                            SecondaryButton(
                                text = "+ Add exercise",
                                onClick = {
                                    viewModel.resetPickerFilters()
                                    showPickerSheet = true
                                },
                                fullWidth = true,
                            )
                        }
                    }
                }

                // Delete routine action (only when editing existing)
                if (state.isExisting) {
                    item(key = "delete_routine") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.lg, vertical = spacing.lg),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(onClick = { showDeleteConfirm = true }) {
                                Text(
                                    text = "Delete routine",
                                    style = type.body.copy(fontWeight = FontWeight.Medium),
                                    color = colors.danger,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Save bar
            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
            ) {
                PrimaryButton(
                    text = if (state.isSaving) "Saving…" else "Save routine",
                    enabled = !state.isSaving,
                    onClick = viewModel::saveRoutine,
                    fullWidth = true,
                )
            }
        }
    }

    // Inline Exercise Picker Bottom Sheet
    if (showPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPickerSheet = false },
            sheetState = sheetState,
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(topStart = radii.md, topEnd = radii.md),
        ) {
            ExercisePickerSheetContent(
                query = state.pickerQuery,
                selectedMuscleGroup = state.pickerMuscleGroup,
                exercises = state.pickerExercises,
                onQueryChange = viewModel::setPickerQuery,
                onSelectMuscleGroup = viewModel::selectPickerMuscleGroup,
                onPickExercise = { exercise ->
                    viewModel.addExercise(exercise)
                    showPickerSheet = false
                },
                onClose = { showPickerSheet = false },
            )
        }
    }

    // Delete routine confirmation
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = RoundedCornerShape(radii.md),
            tonalElevation = 0.dp,
            title = { Text(text = "Delete routine", style = type.screenTitle) },
            text = {
                Text(
                    text = "Remove \"${state.name.ifBlank { "this routine" }}\"? Past workout history is kept.",
                    style = type.body,
                )
            },
            confirmButton = {
                DangerButton(
                    text = "Delete",
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteRoutine()
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun RoutineExerciseEditorRow(
    item: RoutineExerciseDraft,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDecrementSets: () -> Unit,
    onIncrementSets: () -> Unit,
    onDecrementReps: () -> Unit,
    onIncrementReps: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background),
    ) {
        // Title + reorder/remove controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.lg, end = spacing.xs, top = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.exercise.name,
                    style = type.body.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.exercise.muscleGroup.label} · ${item.exercise.equipment.label}",
                    style = type.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }

            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "Move up",
                    tint = if (canMoveUp) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Move down",
                    tint = if (canMoveDown) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Remove exercise",
                    tint = colors.danger,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Target Sets & Reps steppers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TargetStepper(
                label = "SETS",
                value = item.targetSets,
                onDecrement = onDecrementSets,
                onIncrement = onIncrementSets,
            )
            TargetStepper(
                label = "REPS",
                value = item.targetReps,
                onDecrement = onDecrementReps,
                onIncrement = onIncrementReps,
            )
        }

        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
    }
}

@Composable
private fun TargetStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val shape = RoundedCornerShape(radii.sm)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Text(
            text = label,
            style = type.sectionLabel,
            color = colors.textSecondary,
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(colors.surfaceRaised, shape)
                .border(spacing.hairline, colors.hairline, shape)
                .clickable(onClick = onDecrement),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "−",
                style = type.bodyNumeric,
                color = colors.textPrimary,
            )
        }
        Text(
            text = value.toString(),
            style = type.bodyNumeric.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(colors.surfaceRaised, shape)
                .border(spacing.hairline, colors.hairline, shape)
                .clickable(onClick = onIncrement),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+",
                style = type.bodyNumeric,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun ExercisePickerSheetContent(
    query: String,
    selectedMuscleGroup: MuscleGroup?,
    exercises: List<Exercise>,
    onQueryChange: (String) -> Unit,
    onSelectMuscleGroup: (MuscleGroup?) -> Unit,
    onPickExercise: (Exercise) -> Unit,
    onClose: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.82f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Add exercise",
                style = type.screenTitle,
                color = colors.textPrimary,
            )
            TextButton(onClick = onClose) {
                Text(text = "Done", color = colors.textSecondary)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(text = "Search exercises", style = type.body, color = colors.textMuted)
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(radii.sm),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.hairline,
                focusedContainerColor = colors.surfaceRaised,
                unfocusedContainerColor = colors.surfaceRaised,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.accent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.sm),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            FilterChipFlat(
                label = "ALL",
                selected = selectedMuscleGroup == null,
                onClick = { onSelectMuscleGroup(null) },
            )
            MuscleGroup.entries.forEach { group ->
                FilterChipFlat(
                    label = group.label.uppercase(),
                    selected = selectedMuscleGroup == group,
                    onClick = { onSelectMuscleGroup(group) },
                )
            }
        }

        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        if (exercises.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(title = "No matching exercises")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = spacing.xl),
            ) {
                items(
                    items = exercises,
                    key = { it.id },
                ) { exercise ->
                    HairlineRow(
                        title = exercise.name,
                        subtitle = "${exercise.muscleGroup.label} · ${exercise.equipment.label}",
                        trailingText = "Add",
                        trailingColor = colors.accent,
                        onClick = { onPickExercise(exercise) },
                    )
                }
            }
        }
    }
}
