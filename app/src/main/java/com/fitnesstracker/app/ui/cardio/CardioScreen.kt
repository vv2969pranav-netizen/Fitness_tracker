package com.fitnesstracker.app.ui.cardio

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.CardioActivityType
import com.fitnesstracker.app.domain.model.CardioSession
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.service.GpsTrackingService
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.components.SegmentedRangeSwitch
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CardioScreen(
    onStartActiveRun: () -> Unit,
    onOpenCardioDetail: (Long) -> Unit,
) {
    val viewModel: CardioViewModel = hiltViewModel()
    val context = LocalContext.current
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val unitSystem by viewModel.unitSystem.collectAsStateWithLifecycle()
    val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()
    val selectedActivityType by viewModel.selectedActivityType.collectAsStateWithLifecycle()

    var showManualSheet by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    var permanentlyDenied by remember { mutableStateOf(false) }

    val activityTypes = CardioActivityType.entries
    val selectedIndex = activityTypes.indexOf(selectedActivityType).coerceAtLeast(0)

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val hasFine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val hasCoarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasFine || hasCoarse || hasLocationPermission(context)) {
            permissionDenied = false
            permanentlyDenied = false
            GpsTrackingService.startTracking(context, selectedActivityType)
            onStartActiveRun()
        } else {
            val activity = context.findActivity()
            val canShowRationale = activity != null && (
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) || ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            permissionDenied = true
            permanentlyDenied = !canShowRationale
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = spacing.xxl)
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.lg, bottom = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "Cardio",
                        style = type.screenTitle,
                        color = colors.textPrimary
                    )
                    Text(
                        text = UnitConverter.distanceUnit(unitSystem).uppercase(),
                        style = type.sectionLabel,
                        color = colors.textMuted
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = "ACTIVITY",
                        style = type.sectionLabel,
                        color = colors.textSecondary
                    )
                    SegmentedRangeSwitch(
                        options = activityTypes.map { it.label.uppercase() },
                        selectedIndex = selectedIndex,
                        onSelect = { index -> viewModel.selectActivityType(activityTypes[index]) }
                    )
                }

                if (trackingState.isActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface, RoundedCornerShape(radii.sm))
                            .border(spacing.hairline, colors.accent, RoundedCornerShape(radii.sm))
                            .clickable(onClick = onStartActiveRun)
                            .padding(horizontal = spacing.md, vertical = spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (trackingState.isPaused) "SESSION PAUSED" else "TRACKING LIVE",
                                style = type.sectionLabel,
                                color = colors.accent
                            )
                            Text(
                                text = "${trackingState.activityType.label} · ${UnitConverter.formatDuration(trackingState.elapsedMs)}",
                                style = type.bodyNumeric,
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = UnitConverter.formatDistance(trackingState.distanceMeters, unitSystem),
                            style = type.bodyNumeric,
                            color = colors.accent
                        )
                    }
                }

                if (permissionDenied) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface, RoundedCornerShape(radii.sm))
                            .border(spacing.hairline, colors.danger.copy(alpha = 0.65f), RoundedCornerShape(radii.sm))
                            .padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Text(
                            text = "LOCATION REQUIRED",
                            style = type.sectionLabel,
                            color = colors.danger
                        )
                        Text(
                            text = if (permanentlyDenied) {
                                "Location access is disabled. Enable it in app settings or log manually."
                            } else {
                                "Location access is required for GPS route tracking. You can also log manually."
                            },
                            style = type.caption,
                            color = colors.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Open settings",
                                style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent,
                                modifier = Modifier
                                    .clickable { openAppSettings(context) }
                                    .padding(vertical = spacing.xs)
                            )
                            Text(
                                text = "Manual log",
                                style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                modifier = Modifier
                                    .clickable { showManualSheet = true }
                                    .padding(vertical = spacing.xs)
                            )
                        }
                    }
                }

                if (!trackingState.lastError.isNullOrBlank() && !trackingState.isActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface, RoundedCornerShape(radii.sm))
                            .border(spacing.hairline, colors.danger.copy(alpha = 0.5f), RoundedCornerShape(radii.sm))
                            .padding(horizontal = spacing.md, vertical = spacing.sm)
                    ) {
                        Text(
                            text = trackingState.lastError.orEmpty(),
                            style = type.caption,
                            color = colors.danger
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    PrimaryButton(
                        text = if (trackingState.isActive) "Open active session" else "Start GPS run",
                        onClick = {
                            if (trackingState.isActive) {
                                onStartActiveRun()
                            } else if (hasLocationPermission(context)) {
                                permissionDenied = false
                                permanentlyDenied = false
                                GpsTrackingService.startTracking(context, selectedActivityType)
                                onStartActiveRun()
                            } else {
                                permissionLauncher.launch(permissionsToRequest)
                            }
                        },
                        fullWidth = true
                    )
                    SecondaryButton(
                        text = "Manual log",
                        onClick = { showManualSheet = true },
                        fullWidth = true
                    )
                }
            }
        }

        item(key = "history_header") {
            SectionHeader(
                title = "History",
                modifier = Modifier
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.sm)
            )
        }

        if (sessions.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.lg)
                ) {
                    EmptyState(
                        title = "No cardio sessions logged",
                        detail = "Start a GPS run or add a session manually.",
                        actionLabel = "Manual log",
                        onActionClick = { showManualSheet = true }
                    )
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                CardioHistoryRow(
                    session = session,
                    unitSystem = unitSystem,
                    onClick = { onOpenCardioDetail(session.id) }
                )
            }
        }
    }

    if (showManualSheet) {
        ManualCardioSheet(
            initialActivityType = selectedActivityType,
            unitSystem = unitSystem,
            onDismiss = { showManualSheet = false },
            onSave = { activityType, distanceMeters, durationMs, notes ->
                showManualSheet = false
                viewModel.logManualSession(
                    activityType = activityType,
                    distanceMeters = distanceMeters,
                    durationMs = durationMs,
                    notes = notes,
                    onSaved = { savedId -> onOpenCardioDetail(savedId) }
                )
            }
        )
    }
}

@Composable
private fun CardioHistoryRow(
    session: CardioSession,
    unitSystem: UnitSystem,
    onClick: () -> Unit
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = session.activityType.label.uppercase(),
                        style = type.sectionLabel,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (session.isGps) "GPS" else "MANUAL",
                        style = type.sectionLabel,
                        color = if (session.isGps) colors.accent else colors.textMuted,
                        modifier = Modifier
                            .border(
                                width = spacing.hairline,
                                color = if (session.isGps) colors.accent.copy(alpha = 0.5f) else colors.hairline,
                                shape = RoundedCornerShape(radii.sm)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = formatSessionDate(session.startedAt),
                    style = type.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(spacing.md))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = UnitConverter.formatDistance(session.distanceMeters, unitSystem),
                    style = type.bodyNumeric,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${UnitConverter.formatPace(session.avgPaceSecPerKm, unitSystem)} · ${UnitConverter.formatDuration(session.durationMs)}",
                    style = type.caption,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
        }
        HorizontalDivider(
            thickness = spacing.hairline,
            color = colors.hairline
        )
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

internal fun formatSessionDate(epochMs: Long): String {
    if (epochMs <= 0L) return "Unknown date"
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm", Locale.US)
    return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(formatter)
}
