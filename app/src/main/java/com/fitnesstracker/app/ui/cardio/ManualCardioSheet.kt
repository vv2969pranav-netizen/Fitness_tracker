package com.fitnesstracker.app.ui.cardio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitnesstracker.app.domain.calculator.PaceSplitCalculator
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.CardioActivityType
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.SegmentedRangeSwitch
import com.fitnesstracker.app.ui.theme.TelemetryTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualCardioSheet(
    initialActivityType: CardioActivityType,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onSave: (activityType: CardioActivityType, distanceMeters: Double, durationMs: Long, notes: String) -> Unit
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activityTypes = CardioActivityType.entries
    var selectedTypeIndex by remember { mutableIntStateOf(activityTypes.indexOf(initialActivityType).coerceAtLeast(0)) }
    var distanceText by remember { mutableStateOf("") }
    var hoursText by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf("") }
    var secondsText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val distanceValue = distanceText.toDoubleOrNull()
    val distanceMeters = if (distanceValue != null && distanceValue > 0.0) {
        UnitConverter.displayDistanceToMeters(distanceValue, unitSystem)
    } else {
        0.0
    }
    val hours = hoursText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val minutes = minutesText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val seconds = secondsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val durationMs = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
    val previewPace = if (distanceMeters > 0.0 && durationMs > 0L) {
        PaceSplitCalculator.averagePaceSecPerKm(distanceMeters, durationMs)
    } else {
        0
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.textSecondary,
        cursorColor = colors.accent,
        focusedContainerColor = colors.background,
        unfocusedContainerColor = colors.background
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = radii.md, topEnd = radii.md),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = spacing.md)
                    .width(36.dp)
                    .height(2.dp)
                    .background(colors.hairline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                text = "Log manual session",
                style = type.screenTitle,
                color = colors.textPrimary
            )

            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "ACTIVITY",
                    style = type.sectionLabel,
                    color = colors.textSecondary
                )
                SegmentedRangeSwitch(
                    options = activityTypes.map { it.label.uppercase() },
                    selectedIndex = selectedTypeIndex,
                    onSelect = { selectedTypeIndex = it }
                )
            }

            OutlinedTextField(
                value = distanceText,
                onValueChange = { raw ->
                    if (raw.all { it.isDigit() || it == '.' } && raw.count { it == '.' } <= 1) {
                        distanceText = raw
                        errorText = null
                    }
                },
                label = { Text("Distance (${UnitConverter.distanceUnit(unitSystem)})") },
                singleLine = true,
                textStyle = type.bodyNumeric,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(radii.sm),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "DURATION",
                    style = type.sectionLabel,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { raw ->
                            if (raw.length <= 2 && raw.all { it.isDigit() }) {
                                hoursText = raw
                                errorText = null
                            }
                        },
                        label = { Text("H") },
                        singleLine = true,
                        textStyle = type.bodyNumeric,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(radii.sm),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { raw ->
                            if (raw.length <= 3 && raw.all { it.isDigit() }) {
                                minutesText = raw
                                errorText = null
                            }
                        },
                        label = { Text("M") },
                        singleLine = true,
                        textStyle = type.bodyNumeric,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(radii.sm),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = { raw ->
                            if (raw.length <= 2 && raw.all { it.isDigit() }) {
                                secondsText = raw
                                errorText = null
                            }
                        },
                        label = { Text("S") },
                        singleLine = true,
                        textStyle = type.bodyNumeric,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(radii.sm),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background, RoundedCornerShape(radii.sm))
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AVG PACE",
                    style = type.sectionLabel,
                    color = colors.textSecondary
                )
                Text(
                    text = UnitConverter.formatPace(previewPace, unitSystem),
                    style = type.bodyNumeric,
                    color = if (previewPace > 0) colors.accent else colors.textMuted
                )
            }

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                textStyle = type.body,
                shape = RoundedCornerShape(radii.sm),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = type.caption,
                    color = colors.danger
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                SecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = "Save",
                    onClick = {
                        when {
                            distanceMeters <= 0.0 -> errorText = "Enter a distance greater than 0."
                            durationMs <= 0L -> errorText = "Enter a duration greater than 0."
                            else -> onSave(
                                activityTypes[selectedTypeIndex],
                                distanceMeters,
                                durationMs,
                                notesText.trim()
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
