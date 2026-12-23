package com.fitnesstracker.app.ui.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.theme.TelemetryTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMeasurementSheet(
    unitSystem: UnitSystem,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (
        weight: String,
        bodyFat: String,
        waist: String,
        chest: String,
        armLeft: String,
        armRight: String,
        thigh: String,
        notes: String,
    ) -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val weightUnit = UnitConverter.weightUnit(unitSystem)
    val lengthUnit = UnitConverter.lengthUnit(unitSystem)

    var weight by remember { mutableStateOf("") }
    var bodyFat by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var armLeft by remember { mutableStateOf("") }
    var armRight by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = TelemetryTheme.radii.md, topEnd = TelemetryTheme.radii.md),
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "LOG MEASUREMENT",
                    style = type.sectionLabel,
                    color = colors.textSecondary,
                )
                Text(
                    text = "Enter any metric in $weightUnit / $lengthUnit. Stored in SI.",
                    style = type.caption,
                    color = colors.textMuted,
                )
            }
            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                MetricField(
                    label = "Weight ($weightUnit)",
                    value = weight,
                    onValueChange = { weight = it; localError = null },
                    modifier = Modifier.weight(1f),
                )
                MetricField(
                    label = "Body fat (%)",
                    value = bodyFat,
                    onValueChange = { bodyFat = it; localError = null },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                MetricField(
                    label = "Waist ($lengthUnit)",
                    value = waist,
                    onValueChange = { waist = it; localError = null },
                    modifier = Modifier.weight(1f),
                )
                MetricField(
                    label = "Chest ($lengthUnit)",
                    value = chest,
                    onValueChange = { chest = it; localError = null },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                MetricField(
                    label = "Left arm ($lengthUnit)",
                    value = armLeft,
                    onValueChange = { armLeft = it; localError = null },
                    modifier = Modifier.weight(1f),
                )
                MetricField(
                    label = "Right arm ($lengthUnit)",
                    value = armRight,
                    onValueChange = { armRight = it; localError = null },
                    modifier = Modifier.weight(1f),
                )
            }

            MetricField(
                label = "Thigh ($lengthUnit)",
                value = thigh,
                onValueChange = { thigh = it; localError = null },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)", style = type.caption) },
                textStyle = type.body,
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(TelemetryTheme.radii.sm),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    focusedLabelColor = colors.accent,
                    unfocusedLabelColor = colors.textSecondary,
                    cursorColor = colors.accent,
                    focusedContainerColor = colors.background,
                    unfocusedContainerColor = colors.background,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            val displayError = localError ?: errorMessage
            if (!displayError.isNullOrBlank()) {
                Text(
                    text = displayError,
                    style = type.caption,
                    color = colors.danger,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = if (isSaving) "Saving…" else "Save",
                    onClick = {
                        val anyFilled = listOf(weight, bodyFat, waist, chest, armLeft, armRight, thigh)
                            .any { it.isNotBlank() }
                        if (!anyFilled) {
                            localError = "Enter at least one metric"
                        } else {
                            onSave(weight, bodyFat, waist, chest, armLeft, armRight, thigh, notes)
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(spacing.md))
        }
    }
}

@Composable
private fun MetricField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TelemetryTheme.colors
    val type = TelemetryTheme.type

    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.isEmpty() || next.matches(Regex("^\\d{0,4}([.,]\\d{0,2})?$"))) {
                onValueChange(next)
            }
        },
        label = { Text(label, style = type.caption, maxLines = 1) },
        textStyle = type.bodyNumeric,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(TelemetryTheme.radii.sm),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.hairline,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.textSecondary,
            cursorColor = colors.accent,
            focusedContainerColor = colors.background,
            unfocusedContainerColor = colors.background,
        ),
        modifier = modifier,
    )
}
