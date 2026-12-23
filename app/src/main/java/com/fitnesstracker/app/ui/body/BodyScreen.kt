package com.fitnesstracker.app.ui.body

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.BodyMeasurement
import com.fitnesstracker.app.domain.model.PhotoAngle
import com.fitnesstracker.app.domain.model.ProgressPhoto
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.ui.components.ChartPoint
import com.fitnesstracker.app.ui.components.DangerButton
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.components.HairlineRow
import com.fitnesstracker.app.ui.components.LineChartCanvas
import com.fitnesstracker.app.ui.components.PrimaryButton
import com.fitnesstracker.app.ui.components.SecondaryButton
import com.fitnesstracker.app.ui.components.SectionHeader
import com.fitnesstracker.app.ui.components.SegmentedRangeSwitch
import com.fitnesstracker.app.ui.components.TelemetryDeltaTone
import com.fitnesstracker.app.ui.components.TelemetryMetric
import com.fitnesstracker.app.ui.theme.DarkTelemetryPalette
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun BodyScreen(
    onOpenCompare: (Long, Long) -> Unit,
) {
    val viewModel: BodyViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showMeasurementSheet by rememberSaveable { mutableStateOf(false) }
    var showAddPhotoSheet by rememberSaveable { mutableStateOf(false) }
    var measurementToDelete by remember { mutableStateOf<BodyMeasurement?>(null) }
    var photoToInspect by remember { mutableStateOf<ProgressPhoto?>(null) }
    var photoToDelete by remember { mutableStateOf<ProgressPhoto?>(null) }

    // Pending photo capture metadata preserved across ActivityResult callbacks
    var pendingCapturePath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAngleName by rememberSaveable { mutableStateOf(PhotoAngle.FRONT.name) }
    var pendingWeightText by rememberSaveable { mutableStateOf("") }
    var pendingNotes by rememberSaveable { mutableStateOf("") }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val path = pendingCapturePath
        pendingCapturePath = null
        if (path != null) {
            viewModel.handleCameraResult(
                relativePath = path,
                success = success,
                angle = PhotoAngle.fromName(pendingAngleName),
                weightInput = pendingWeightText,
                notes = pendingNotes,
            )
        }
    }

    val launchCameraCapture: () -> Unit = {
        val target = viewModel.prepareCameraCapture()
        if (target != null) {
            pendingCapturePath = target.relativePath
            try {
                takePictureLauncher.launch(target.contentUri)
            } catch (_: ActivityNotFoundException) {
                pendingCapturePath = null
                viewModel.handleCameraResult(
                    relativePath = target.relativePath,
                    success = false,
                    angle = PhotoAngle.fromName(pendingAngleName),
                    weightInput = pendingWeightText,
                    notes = pendingNotes,
                )
                viewModel.showError("No camera app found. Choose from gallery instead.")
            } catch (_: Exception) {
                pendingCapturePath = null
                viewModel.handleCameraResult(
                    relativePath = target.relativePath,
                    success = false,
                    angle = PhotoAngle.fromName(pendingAngleName),
                    weightInput = pendingWeightText,
                    notes = pendingNotes,
                )
                viewModel.showError("Camera unavailable. Choose from gallery instead.")
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            viewModel.showError("Camera permission denied. Choose from gallery instead.")
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.importPhotoFromUri(
                uri = uri,
                angle = PhotoAngle.fromName(pendingAngleName),
                weightInput = pendingWeightText,
                notes = pendingNotes,
            )
        }
    }

    BodyContent(
        state = state,
        resolvePhotoFile = viewModel::resolvePhotoFile,
        onOpenMeasurementSheet = {
            viewModel.clearMessages()
            showMeasurementSheet = true
        },
        onOpenAddPhotoSheet = {
            viewModel.clearMessages()
            pendingAngleName = PhotoAngle.FRONT.name
            pendingWeightText = state.latestWeightKg?.let {
                UnitConverter.formatWeight(it, state.unitSystem, includeUnit = false)
            } ?: ""
            pendingNotes = ""
            showAddPhotoSheet = true
        },
        onSelectAngleFilter = viewModel::setAngleFilter,
        onToggleCompareMode = viewModel::toggleCompareMode,
        onTogglePhotoSelection = viewModel::togglePhotoSelection,
        onOpenCompareClick = {
            if (state.selectedCompareIds.size == 2) {
                val left = state.selectedCompareIds[0]
                val right = state.selectedCompareIds[1]
                viewModel.exitCompareMode()
                onOpenCompare(left, right)
            }
        },
        onInspectPhoto = { photoToInspect = it },
        onRequestDeleteMeasurement = { measurementToDelete = it },
        onDismissBanner = viewModel::clearMessages,
    )

    if (showMeasurementSheet) {
        AddMeasurementSheet(
            unitSystem = state.unitSystem,
            isSaving = state.isSaving,
            errorMessage = state.errorMessage,
            onDismiss = { showMeasurementSheet = false },
            onSave = { weight, bf, waist, chest, armL, armR, thigh, notes ->
                viewModel.saveMeasurement(
                    weightInput = weight,
                    bodyFatInput = bf,
                    waistInput = waist,
                    chestInput = chest,
                    armLeftInput = armL,
                    armRightInput = armR,
                    thighInput = thigh,
                    notes = notes,
                    onSuccess = { showMeasurementSheet = false },
                )
            },
        )
    }

    if (showAddPhotoSheet) {
        AddPhotoSheet(
            unitSystem = state.unitSystem,
            initialAngle = PhotoAngle.fromName(pendingAngleName),
            initialWeightText = pendingWeightText,
            initialNotes = pendingNotes,
            onDismiss = { showAddPhotoSheet = false },
            onChooseGallery = { angle, weightText, notes ->
                pendingAngleName = angle.name
                pendingWeightText = weightText
                pendingNotes = notes
                showAddPhotoSheet = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onTakePhoto = { angle, weightText, notes ->
                pendingAngleName = angle.name
                pendingWeightText = weightText
                pendingNotes = notes
                showAddPhotoSheet = false
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    launchCameraCapture()
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
        )
    }

    photoToInspect?.let { photo ->
        PhotoDetailSheet(
            photo = photo,
            file = remember(photo.relativePath) { viewModel.resolvePhotoFile(photo.relativePath) },
            unitSystem = state.unitSystem,
            onDismiss = { photoToInspect = null },
            onDelete = {
                photoToInspect = null
                photoToDelete = photo
            },
        )
    }

    measurementToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { measurementToDelete = null },
            containerColor = TelemetryTheme.colors.surface,
            titleContentColor = TelemetryTheme.colors.textPrimary,
            textContentColor = TelemetryTheme.colors.textSecondary,
            shape = RoundedCornerShape(TelemetryTheme.radii.md),
            tonalElevation = 0.dp,
            title = { Text("Delete measurement?", style = TelemetryTheme.type.screenTitle) },
            text = {
                Text(
                    "Remove entry from ${formatBodyDate(entry.recordedAt)}.",
                    style = TelemetryTheme.type.body,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteMeasurement(entry.id)
                        measurementToDelete = null
                    },
                ) {
                    Text("Delete", color = TelemetryTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { measurementToDelete = null }) {
                    Text("Cancel", color = TelemetryTheme.colors.textSecondary)
                }
            },
        )
    }

    photoToDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { photoToDelete = null },
            containerColor = TelemetryTheme.colors.surface,
            titleContentColor = TelemetryTheme.colors.textPrimary,
            textContentColor = TelemetryTheme.colors.textSecondary,
            shape = RoundedCornerShape(TelemetryTheme.radii.md),
            tonalElevation = 0.dp,
            title = { Text("Delete photo?", style = TelemetryTheme.type.screenTitle) },
            text = {
                Text(
                    "Permanently deletes the private image file from this device.",
                    style = TelemetryTheme.type.body,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePhoto(photo)
                        photoToDelete = null
                    },
                ) {
                    Text("Delete", color = TelemetryTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { photoToDelete = null }) {
                    Text("Cancel", color = TelemetryTheme.colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun BodyContent(
    state: BodyUiState,
    resolvePhotoFile: (String) -> File?,
    onOpenMeasurementSheet: () -> Unit,
    onOpenAddPhotoSheet: () -> Unit,
    onSelectAngleFilter: (PhotoAngle?) -> Unit,
    onToggleCompareMode: () -> Unit,
    onTogglePhotoSelection: (Long) -> Unit,
    onOpenCompareClick: () -> Unit,
    onInspectPhoto: (ProgressPhoto) -> Unit,
    onRequestDeleteMeasurement: (BodyMeasurement) -> Unit,
    onDismissBanner: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val weightUnit = UnitConverter.weightUnit(state.unitSystem)
    val lengthUnit = UnitConverter.lengthUnit(state.unitSystem)

    val sparklinePoints = remember(state.weightSparkline, state.unitSystem) {
        state.weightSparkline.map { pt ->
            val converted = UnitConverter.kgToDisplay(pt.value, state.unitSystem)
            ChartPoint(
                xLabel = pt.label,
                value = converted.toFloat(),
                tooltipTitle = pt.label,
                tooltipValue = String.format(Locale.US, "%.1f %s", converted, weightUnit),
            )
        }
    }

    val angleOptions = remember { listOf("ALL", "FRONT", "SIDE", "BACK") }
    val selectedAngleIndex = when (state.selectedAngleFilter) {
        null -> 0
        PhotoAngle.FRONT -> 1
        PhotoAngle.SIDE -> 2
        PhotoAngle.BACK -> 3
    }
    val photoRows = remember(state.photos) { state.photos.chunked(3) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "BODY COMP",
                    style = type.sectionLabel,
                    color = colors.textMuted,
                    maxLines = 1,
                )
                Text(
                    text = "Body",
                    style = type.screenTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            }
            Text(
                text = "+ Log",
                style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent,
                modifier = Modifier
                    .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
                    .clickable(onClick = onOpenMeasurementSheet)
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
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
            val bannerText = state.errorMessage ?: state.statusMessage
            val isErrorBanner = state.errorMessage != null
            if (!bannerText.isNullOrBlank()) {
                item(key = "banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isErrorBanner) colors.danger.copy(alpha = 0.12f) else colors.surfaceRaised,
                                RoundedCornerShape(radii.sm),
                            )
                            .border(
                                spacing.hairline,
                                if (isErrorBanner) colors.danger.copy(alpha = 0.5f) else colors.hairline,
                                RoundedCornerShape(radii.sm),
                            )
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = bannerText,
                            style = type.caption,
                            color = if (isErrorBanner) colors.danger else colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Dismiss",
                            style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                            modifier = Modifier
                                .clickable(onClick = onDismissBanner)
                                .padding(start = spacing.md, top = spacing.xs, bottom = spacing.xs),
                        )
                    }
                }
            }

            // Latest weight + delta + sparkline
            item(key = "weight_hero") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    val deltaText = state.weightDeltaKg?.let { d ->
                        val disp = UnitConverter.kgToDisplay(d, state.unitSystem)
                        val sign = if (disp > 0.05) "+" else ""
                        String.format(Locale.US, "%s%.1f %s", sign, disp, weightUnit)
                    }
                    val deltaTone = when {
                        state.weightDeltaKg == null || abs(state.weightDeltaKg) < 0.05 -> TelemetryDeltaTone.NEUTRAL
                        state.weightDeltaKg < 0 -> TelemetryDeltaTone.POSITIVE
                        else -> TelemetryDeltaTone.ACCENT
                    }
                    TelemetryMetric(
                        label = state.latestWeightAt?.let { "Weight · ${formatBodyDate(it)}" } ?: "Latest weight",
                        value = state.latestWeightKg?.let {
                            UnitConverter.formatWeight(it, state.unitSystem, includeUnit = false)
                        } ?: "--",
                        unit = if (state.latestWeightKg != null) weightUnit else null,
                        deltaText = deltaText,
                        deltaTone = deltaTone,
                    )
                    LineChartCanvas(
                        points = sparklinePoints,
                        height = 124.dp,
                        unitSuffix = " $weightUnit",
                        emptyMessage = "Log 2+ weigh-ins to plot trend",
                        showXAxisLabels = false,
                    )
                }
            }

            // MEASUREMENTS hairline table
            item(key = "measurements_table") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(
                        title = "Measurements",
                        actionLabel = "Log measurement",
                        onActionClick = onOpenMeasurementSheet,
                    )
                    val m = state.latestMetrics
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm)),
                    ) {
                        HairlineRow(
                            title = "Body fat",
                            trailingText = m.bodyFatPercent?.let {
                                String.format(Locale.US, "%.1f%%", it)
                            } ?: "--",
                            trailingColor = if (m.bodyFatPercent != null) colors.textPrimary else colors.textMuted,
                        )
                        HairlineRow(
                            title = "Waist",
                            trailingText = m.waistCm?.let {
                                UnitConverter.formatLength(it, state.unitSystem)
                            } ?: "--",
                            trailingColor = if (m.waistCm != null) colors.textPrimary else colors.textMuted,
                        )
                        HairlineRow(
                            title = "Chest",
                            trailingText = m.chestCm?.let {
                                UnitConverter.formatLength(it, state.unitSystem)
                            } ?: "--",
                            trailingColor = if (m.chestCm != null) colors.textPrimary else colors.textMuted,
                        )
                        HairlineRow(
                            title = "Left arm",
                            trailingText = m.armLeftCm?.let {
                                UnitConverter.formatLength(it, state.unitSystem)
                            } ?: "--",
                            trailingColor = if (m.armLeftCm != null) colors.textPrimary else colors.textMuted,
                        )
                        HairlineRow(
                            title = "Right arm",
                            trailingText = m.armRightCm?.let {
                                UnitConverter.formatLength(it, state.unitSystem)
                            } ?: "--",
                            trailingColor = if (m.armRightCm != null) colors.textPrimary else colors.textMuted,
                        )
                        HairlineRow(
                            title = "Thigh",
                            trailingText = m.thighCm?.let {
                                UnitConverter.formatLength(it, state.unitSystem)
                            } ?: "--",
                            trailingColor = if (m.thighCm != null) colors.textPrimary else colors.textMuted,
                            showDivider = false,
                        )
                    }
                }
            }

            // History list
            if (state.measurements.isNotEmpty()) {
                item(key = "history_header") {
                    SectionHeader(title = "Measurement history")
                }
                items(
                    items = state.measurements.take(12),
                    key = { "m_${it.id}" },
                ) { entry ->
                    val summary = remember(entry, state.unitSystem) {
                        buildMeasurementSummary(entry, state.unitSystem, lengthUnit)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = spacing.touchTargetMin),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = formatBodyDate(entry.recordedAt),
                                style = type.bodyNumeric,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = summary,
                                style = type.caption,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entry.notes.isNotBlank()) {
                                Text(
                                    text = entry.notes,
                                    style = type.caption,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = { onRequestDeleteMeasurement(entry) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete measurement",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
                }
            }

            // PROGRESS PHOTOS
            item(key = "photos_header") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SectionHeader(
                        title = "Progress photos",
                        actionLabel = if (state.photos.size >= 2) {
                            if (state.isCompareMode) "Cancel" else "Compare"
                        } else {
                            null
                        },
                        onActionClick = if (state.photos.size >= 2) onToggleCompareMode else null,
                    )

                    SegmentedRangeSwitch(
                        options = angleOptions,
                        selectedIndex = selectedAngleIndex,
                        onSelect = { idx ->
                            val filter = when (idx) {
                                1 -> PhotoAngle.FRONT
                                2 -> PhotoAngle.SIDE
                                3 -> PhotoAngle.BACK
                                else -> null
                            }
                            onSelectAngleFilter(filter)
                        },
                    )

                    if (state.isCompareMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface, RoundedCornerShape(radii.sm))
                                .border(spacing.hairline, colors.accent, RoundedCornerShape(radii.sm))
                                .padding(horizontal = spacing.md, vertical = spacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Select 2 photos (${state.selectedCompareIds.size}/2)",
                                style = type.caption,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Open compare",
                                style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = if (state.selectedCompareIds.size == 2) colors.accent else colors.textMuted,
                                modifier = Modifier
                                    .clickable(
                                        enabled = state.selectedCompareIds.size == 2,
                                        onClick = onOpenCompareClick,
                                    )
                                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
                            )
                        }
                    } else {
                        SecondaryButton(
                            text = "+ Add photo",
                            onClick = onOpenAddPhotoSheet,
                            fullWidth = true,
                        )
                    }
                }
            }

            if (state.photos.isEmpty()) {
                item(key = "photos_empty") {
                    EmptyState(
                        title = if (state.selectedAngleFilter == null) {
                            "No progress photos"
                        } else {
                            "No ${state.selectedAngleFilter.label.lowercase(Locale.US)} photos"
                        },
                        detail = "Stored privately in app storage. Hidden from device gallery.",
                    )
                }
            } else {
                items(
                    items = photoRows,
                    key = { row -> "row_${row.joinToString("_") { it.id.toString() }}" },
                ) { rowPhotos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        rowPhotos.forEach { photo ->
                            val selectionIndex = state.selectedCompareIds.indexOf(photo.id)
                            PhotoGridTile(
                                photo = photo,
                                file = remember(photo.relativePath) { resolvePhotoFile(photo.relativePath) },
                                unitSystem = state.unitSystem,
                                selectionBadge = if (selectionIndex >= 0) selectionIndex + 1 else null,
                                isCompareMode = state.isCompareMode,
                                onClick = {
                                    if (state.isCompareMode) {
                                        onTogglePhotoSelection(photo.id)
                                    } else {
                                        onInspectPhoto(photo)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - rowPhotos.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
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
private fun PhotoGridTile(
    photo: ProgressPhoto,
    file: File?,
    unitSystem: UnitSystem,
    selectionBadge: Int?,
    isCompareMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val borderColor = when {
        selectionBadge != null -> colors.accent
        isCompareMode -> colors.textMuted
        else -> colors.hairline
    }
    val borderWidth = if (selectionBadge != null) 2.dp else spacing.hairline

    Box(
        modifier = modifier
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(radii.sm))
            .background(colors.surfaceRaised)
            .border(borderWidth, borderColor, RoundedCornerShape(radii.sm))
            .clickable(onClick = onClick),
    ) {
        if (file != null && file.exists()) {
            AsyncImage(
                model = file,
                contentDescription = "${photo.angleTag.label} photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Missing",
                    style = type.caption,
                    color = colors.textMuted,
                )
            }
        }

        // Top-left angle tag
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
                .background(DarkTelemetryPalette.background.copy(alpha = 0.75f), RoundedCornerShape(radii.sm))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Text(
                text = photo.angleTag.name,
                style = type.sectionLabel.copy(fontSize = type.caption.fontSize * 0.78f),
                color = DarkTelemetryPalette.textPrimary,
                maxLines = 1,
            )
        }

        // Selection badge in compare mode
        if (selectionBadge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
                    .background(colors.accent, RoundedCornerShape(radii.sm)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$selectionBadge",
                    style = type.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.accentOn,
                )
            }
        }

        // Bottom flat solid scrim overlay for date + weight
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DarkTelemetryPalette.background.copy(alpha = 0.8f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Text(
                text = formatBodyDate(photo.recordedAt),
                style = type.caption.copy(fontWeight = FontWeight.Medium),
                color = DarkTelemetryPalette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            photo.weightKgAtCapture?.let { w ->
                Text(
                    text = UnitConverter.formatWeight(w, unitSystem),
                    style = type.caption,
                    color = DarkTelemetryPalette.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPhotoSheet(
    unitSystem: UnitSystem,
    initialAngle: PhotoAngle,
    initialWeightText: String,
    initialNotes: String,
    onDismiss: () -> Unit,
    onChooseGallery: (PhotoAngle, String, String) -> Unit,
    onTakePhoto: (PhotoAngle, String, String) -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedAngle by remember { mutableStateOf(initialAngle) }
    var weightText by remember { mutableStateOf(initialWeightText) }
    var notes by remember { mutableStateOf(initialNotes) }

    val angleOptions = remember { PhotoAngle.entries.map { it.name } }
    val weightUnit = UnitConverter.weightUnit(unitSystem)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = radii.md, topEnd = radii.md),
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "ADD PROGRESS PHOTO",
                    style = type.sectionLabel,
                    color = colors.textSecondary,
                )
                Text(
                    text = "Saved in app-private storage, hidden from system gallery.",
                    style = type.caption,
                    color = colors.textMuted,
                )
            }
            HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

            Text(text = "ANGLE", style = type.sectionLabel, color = colors.textSecondary)
            SegmentedRangeSwitch(
                options = angleOptions,
                selectedIndex = PhotoAngle.entries.indexOf(selectedAngle),
                onSelect = { idx -> selectedAngle = PhotoAngle.entries[idx] },
            )

            OutlinedTextField(
                value = weightText,
                onValueChange = { next ->
                    if (next.isEmpty() || next.matches(Regex("^\\d{0,4}([.,]\\d{0,2})?$"))) {
                        weightText = next
                    }
                },
                label = { Text("Weight at capture ($weightUnit)", style = type.caption) },
                textStyle = type.bodyNumeric,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(radii.sm),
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

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)", style = type.caption) },
                textStyle = type.body,
                singleLine = true,
                shape = RoundedCornerShape(radii.sm),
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

            PrimaryButton(
                text = "Choose from gallery",
                onClick = { onChooseGallery(selectedAngle, weightText, notes) },
                fullWidth = true,
            )
            SecondaryButton(
                text = "Take photo",
                onClick = { onTakePhoto(selectedAngle, weightText, notes) },
                fullWidth = true,
            )
            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoDetailSheet(
    photo: ProgressPhoto,
    file: File?,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = radii.md, topEnd = radii.md),
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${photo.angleTag.name} · ${formatBodyDate(photo.recordedAt)}",
                        style = type.sectionLabel,
                        color = colors.textSecondary,
                    )
                    photo.weightKgAtCapture?.let { w ->
                        Text(
                            text = UnitConverter.formatWeight(w, unitSystem),
                            style = type.bodyNumeric,
                            color = colors.textPrimary,
                        )
                    }
                }
                Text(
                    text = "Close",
                    style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(spacing.xs),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(radii.sm))
                    .background(colors.background)
                    .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm)),
                contentAlignment = Alignment.Center,
            ) {
                if (file != null && file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = "${photo.angleTag.label} photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = "Image file missing",
                        style = type.caption,
                        color = colors.textMuted,
                    )
                }
            }

            if (photo.notes.isNotBlank()) {
                Text(
                    text = photo.notes,
                    style = type.body,
                    color = colors.textSecondary,
                )
            }

            DangerButton(
                text = "Delete photo",
                onClick = onDelete,
                fullWidth = true,
            )
            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

private fun buildMeasurementSummary(
    entry: BodyMeasurement,
    unitSystem: UnitSystem,
    @Suppress("UNUSED_PARAMETER") lengthUnit: String,
): String {
    val parts = mutableListOf<String>()
    entry.weightKg?.let { parts.add("WT ${UnitConverter.formatWeight(it, unitSystem)}") }
    entry.bodyFatPercent?.let { parts.add(String.format(Locale.US, "BF %.1f%%", it)) }
    entry.waistCm?.let { parts.add("W ${UnitConverter.formatLength(it, unitSystem)}") }
    entry.chestCm?.let { parts.add("C ${UnitConverter.formatLength(it, unitSystem)}") }
    entry.armLeftCm?.let { parts.add("LA ${UnitConverter.formatLength(it, unitSystem)}") }
    entry.armRightCm?.let { parts.add("RA ${UnitConverter.formatLength(it, unitSystem)}") }
    entry.thighCm?.let { parts.add("T ${UnitConverter.formatLength(it, unitSystem)}") }
    return if (parts.isEmpty()) "No values" else parts.joinToString(" · ")
}

private fun formatBodyDate(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
}
