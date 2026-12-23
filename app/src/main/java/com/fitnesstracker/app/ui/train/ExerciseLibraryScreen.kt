package com.fitnesstracker.app.ui.train

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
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
import com.fitnesstracker.app.domain.model.Equipment
import com.fitnesstracker.app.domain.model.Exercise
import com.fitnesstracker.app.domain.model.MuscleGroup
import com.fitnesstracker.app.ui.components.DangerButton
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.HairlineRow
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.theme.TelemetryTheme

@Composable
fun ExerciseLibraryScreen(
    selectForSessionId: Long?,
    onNavigateBack: () -> Unit,
    onOpenExerciseTrend: (Long) -> Unit,
) {
    val viewModel: ExerciseLibraryViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteConfirmExercise by remember { mutableStateOf<Exercise?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ExerciseLibraryEvent.ExerciseAddedToSession -> onNavigateBack()
                ExerciseLibraryEvent.CustomExerciseCreated -> showCreateDialog = false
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
            .background(colors.background),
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
                text = if (selectForSessionId != null) "Add exercise" else "Exercises",
                style = type.screenTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "+ New",
                style = type.bodyNumeric.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent,
                modifier = Modifier
                    .clickable {
                        viewModel.clearCreateError()
                        showCreateDialog = true
                    }
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            )
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        // Flat search input
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            placeholder = {
                Text(
                    text = "Search exercises",
                    style = type.body,
                    color = colors.textMuted,
                )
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
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setQuery("") }) {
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
            textStyle = type.body,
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
                .padding(horizontal = spacing.lg, vertical = spacing.md),
        )

        // Horizontal muscle-group filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            FilterChipFlat(
                label = "ALL",
                selected = state.selectedMuscleGroup == null,
                onClick = { viewModel.selectMuscleGroup(null) },
            )
            MuscleGroup.entries.forEach { group ->
                FilterChipFlat(
                    label = group.label.uppercase(),
                    selected = state.selectedMuscleGroup == group,
                    onClick = { viewModel.selectMuscleGroup(group) },
                )
            }
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        // Exercise list
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "Loading…", style = type.caption, color = colors.textMuted)
                }
            }
            state.exercises.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.lg),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    EmptyState(
                        title = "No matching exercises",
                        detail = "Adjust filters or create a custom exercise.",
                        actionLabel = "+ New exercise",
                        onActionClick = {
                            viewModel.clearCreateError()
                            showCreateDialog = true
                        },
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = spacing.xxl),
                ) {
                    items(
                        items = state.exercises,
                        key = { it.id },
                    ) { exercise ->
                        HairlineRow(
                            title = exercise.name,
                            subtitle = buildString {
                                append(exercise.muscleGroup.label)
                                append(" · ")
                                append(exercise.equipment.label)
                                if (exercise.isCustom) {
                                    append(" · Custom")
                                }
                            },
                            showChevron = selectForSessionId == null && !exercise.isCustom,
                            onClick = {
                                if (selectForSessionId != null) {
                                    viewModel.addExerciseToSession(selectForSessionId, exercise.id)
                                } else {
                                    onOpenExerciseTrend(exercise.id)
                                }
                            },
                            trailingContent = if (exercise.isCustom) {
                                {
                                    IconButton(
                                        onClick = { deleteConfirmExercise = exercise },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete ${exercise.name}",
                                            tint = colors.danger,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else if (selectForSessionId != null) {
                                {
                                    Text(
                                        text = "Add",
                                        style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accent,
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCustomExerciseDialog(
            errorMessage = state.createError,
            isSaving = state.isCreating,
            onDismiss = {
                viewModel.clearCreateError()
                showCreateDialog = false
            },
            onCreate = { name, muscle, equipment ->
                viewModel.createCustomExercise(name, muscle, equipment)
            },
        )
    }

    val pendingDelete = deleteConfirmExercise
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmExercise = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = RoundedCornerShape(radii.md),
            tonalElevation = 0.dp,
            title = { Text(text = "Delete custom exercise", style = type.screenTitle) },
            text = {
                Text(
                    text = "Remove \"${pendingDelete.name}\" and its history?",
                    style = type.body,
                )
            },
            confirmButton = {
                DangerButton(
                    text = "Delete",
                    onClick = {
                        deleteConfirmExercise = null
                        viewModel.deleteCustomExercise(pendingDelete)
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmExercise = null }) {
                    Text(text = "Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
internal fun FilterChipFlat(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val shape = RoundedCornerShape(radii.sm)

    Box(
        modifier = modifier
            .heightIn(min = 32.dp)
            .background(if (selected) colors.accent else colors.surface, shape)
            .border(
                width = spacing.hairline,
                color = if (selected) colors.accent else colors.hairline,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = type.sectionLabel,
            color = if (selected) colors.accentOn else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCustomExerciseDialog(
    errorMessage: String?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, MuscleGroup, Equipment) -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    var name by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf(MuscleGroup.CHEST) }
    var selectedEquipment by remember { mutableStateOf(Equipment.BARBELL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        shape = RoundedCornerShape(radii.md),
        tonalElevation = 0.dp,
        title = {
            Text(text = "New exercise", style = type.screenTitle)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    isError = errorMessage != null,
                    shape = RoundedCornerShape(radii.sm),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        errorBorderColor = colors.danger,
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
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = type.caption,
                        color = colors.danger,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = "MUSCLE GROUP",
                        style = type.sectionLabel,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        MuscleGroup.entries.forEach { group ->
                            FilterChipFlat(
                                label = group.label.uppercase(),
                                selected = selectedMuscle == group,
                                onClick = { selectedMuscle = group },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = "EQUIPMENT",
                        style = type.sectionLabel,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Equipment.entries.forEach { eq ->
                            FilterChipFlat(
                                label = eq.label.uppercase(),
                                selected = selectedEquipment == eq,
                                onClick = { selectedEquipment = eq },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (isSaving) "Saving…" else "Create",
                enabled = !isSaving && name.isNotBlank(),
                onClick = { onCreate(name, selectedMuscle, selectedEquipment) },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = colors.textSecondary)
            }
        },
    )
}
