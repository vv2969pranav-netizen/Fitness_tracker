package com.fitnesstracker.app.ui.settings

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.domain.model.AppTab
import com.fitnesstracker.app.domain.model.ThemeMode
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.HairlineRow
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.components.SegmentedRangeSwitch
import com.fitnesstracker.app.ui.theme.TelemetryTheme

private val REST_PRESETS = listOf(30, 60, 90, 120, 180)

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onSelectStartTab = viewModel::setStartTab,
        onSelectThemeMode = viewModel::setThemeMode,
        onSelectUnitSystem = viewModel::setUnitSystem,
        onSetRestSeconds = viewModel::setDefaultRestSeconds,
        onAdjustRestSeconds = viewModel::adjustRestSeconds,
    )
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onNavigateBack: () -> Unit,
    onSelectStartTab: (AppTab) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectUnitSystem: (UnitSystem) -> Unit,
    onSetRestSeconds: (Int) -> Unit,
    onAdjustRestSeconds: (Int) -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    var showStartTabDialog by remember { mutableStateOf(false) }

    val themeOptions = remember { listOf("DARK", "LIGHT", "SYSTEM") }
    val unitOptions = remember { listOf("METRIC", "IMPERIAL") }
    val restPresetLabels = remember { REST_PRESETS.map { "${it}s" } }
    val settings = state.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Flat Top Bar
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
            Text(
                text = "Settings",
                style = type.screenTitle,
                color = colors.textPrimary,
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
                    EmptyState(title = "Settings error", detail = msg)
                }
            }

            // DEFAULT START TAB
            item(key = "start_tab") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Default start tab")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm)),
                    ) {
                        HairlineRow(
                            title = "Open app on",
                            subtitle = "Initial destination on launch",
                            trailingText = settings.startTab.label,
                            trailingColor = colors.accent,
                            showChevron = true,
                            showDivider = false,
                            onClick = { showStartTabDialog = true },
                        )
                    }
                }
            }

            // THEME
            item(key = "theme") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Theme")
                    SegmentedRangeSwitch(
                        options = themeOptions,
                        selectedIndex = ThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                        onSelect = { idx -> onSelectThemeMode(ThemeMode.entries[idx]) },
                    )
                }
            }

            // UNITS
            item(key = "units") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Units")
                    SegmentedRangeSwitch(
                        options = unitOptions,
                        selectedIndex = UnitSystem.entries.indexOf(settings.unitSystem).coerceAtLeast(0),
                        onSelect = { idx -> onSelectUnitSystem(UnitSystem.entries[idx]) },
                    )
                    Text(
                        text = if (settings.unitSystem == UnitSystem.METRIC) {
                            "Metric: kg, km, cm, /km · Stored internally in SI"
                        } else {
                            "Imperial: lb, mi, in, /mi · Stored internally in SI"
                        },
                        style = type.caption,
                        color = colors.textMuted,
                    )
                }
            }

            // DEFAULT REST TIMER
            item(key = "rest_timer") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "Default rest timer")
                    val presetIndex = REST_PRESETS.indexOf(settings.defaultRestSeconds)
                    SegmentedRangeSwitch(
                        options = restPresetLabels,
                        selectedIndex = presetIndex,
                        onSelect = { idx -> onSetRestSeconds(REST_PRESETS[idx]) },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
                            .background(colors.surface, RoundedCornerShape(radii.sm))
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StepperButton(
                            label = "-15s",
                            enabled = settings.defaultRestSeconds > SettingsStore.MIN_REST_SECONDS,
                            onClick = { onAdjustRestSeconds(-15) },
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "DURATION",
                                style = type.sectionLabel,
                                color = colors.textMuted,
                            )
                            Text(
                                text = formatRestSeconds(settings.defaultRestSeconds),
                                style = type.bodyNumeric,
                                color = colors.textPrimary,
                            )
                        }
                        StepperButton(
                            label = "+15s",
                            enabled = settings.defaultRestSeconds < SettingsStore.MAX_REST_SECONDS,
                            onClick = { onAdjustRestSeconds(15) },
                        )
                    }
                }
            }

            // APP INFO
            item(key = "app_info") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(title = "App info")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm)),
                    ) {
                        HairlineRow(
                            title = "Fitness Tracker",
                            subtitle = "Version 1.0 · Offline-first SQLite · Zero telemetry",
                            showDivider = true,
                        )
                        HairlineRow(
                            title = "Database",
                            trailingText = "Local SQLite",
                            trailingColor = colors.textSecondary,
                            showDivider = true,
                        )
                        HairlineRow(
                            title = "Progress photos",
                            trailingText = "App-private",
                            trailingColor = colors.textSecondary,
                            showDivider = true,
                        )
                        HairlineRow(
                            title = "Telemetry",
                            trailingText = "Zero",
                            trailingColor = colors.positive,
                            showDivider = false,
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(spacing.md))
            }
        }
    }

    if (showStartTabDialog) {
        AlertDialog(
            onDismissRequest = { showStartTabDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = RoundedCornerShape(radii.md),
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "Default start tab",
                    style = type.screenTitle,
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AppTab.entries.forEachIndexed { idx, tab ->
                        val isSelected = tab == settings.startTab
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.touchTargetMin)
                                .clickable {
                                    onSelectStartTab(tab)
                                    showStartTabDialog = false
                                }
                                .padding(horizontal = spacing.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tab.label,
                                style = type.body.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) colors.accent else colors.textPrimary,
                            )
                            if (isSelected) {
                                Text(
                                    text = "SELECTED",
                                    style = type.sectionLabel,
                                    color = colors.accent,
                                )
                            }
                        }
                        if (idx < AppTab.entries.lastIndex) {
                            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStartTabDialog = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun StepperButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .background(
                if (enabled) colors.surfaceRaised else colors.background,
                RoundedCornerShape(radii.sm),
            )
            .border(
                spacing.hairline,
                if (enabled) colors.hairline else colors.hairline.copy(alpha = 0.5f),
                RoundedCornerShape(radii.sm),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = type.monoCompact,
            color = if (enabled) colors.textPrimary else colors.textMuted,
        )
    }
}

private fun formatRestSeconds(seconds: Int): String {
    return if (seconds >= 60 && seconds % 60 == 0) {
        "${seconds}s (${seconds / 60}m)"
    } else if (seconds > 60) {
        val m = seconds / 60
        val s = seconds % 60
        "${seconds}s (${m}m ${s}s)"
    } else {
        "${seconds}s"
    }
}
