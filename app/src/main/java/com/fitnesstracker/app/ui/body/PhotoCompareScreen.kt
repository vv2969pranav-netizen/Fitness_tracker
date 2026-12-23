package com.fitnesstracker.app.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.ProgressPhoto
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.ui.components.EmptyState
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

@Composable
fun PhotoCompareScreen(
    leftPhotoId: Long,
    rightPhotoId: Long,
    onNavigateBack: () -> Unit,
) {
    val viewModel: PhotoCompareViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(leftPhotoId, rightPhotoId) {
        viewModel.loadPhotos(leftPhotoId, rightPhotoId)
    }

    PhotoCompareContent(
        state = state,
        resolvePhotoFile = viewModel::resolvePhotoFile,
        onSwap = viewModel::swap,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
private fun PhotoCompareContent(
    state: PhotoCompareUiState,
    resolvePhotoFile: (String) -> File?,
    onSwap: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val radii = TelemetryTheme.radii
    val type = TelemetryTheme.type

    val left = state.displayedLeft
    val right = state.displayedRight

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
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    text = "Compare",
                    style = type.screenTitle,
                    color = colors.textPrimary,
                )
            }
            Text(
                text = "Swap",
                style = type.caption.copy(fontWeight = FontWeight.SemiBold),
                color = if (left != null || right != null) colors.accent else colors.textMuted,
                modifier = Modifier
                    .border(spacing.hairline, colors.hairline, RoundedCornerShape(radii.sm))
                    .clickable(enabled = left != null || right != null, onClick = onSwap)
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

        state.errorMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = "Unable to load photos",
                    detail = msg,
                    actionLabel = "Go back",
                    onActionClick = onNavigateBack,
                )
            }
            return
        }

        if (!state.isLoading && left == null && right == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = "Photos not found",
                    detail = "One or both photos were deleted.",
                    actionLabel = "Go back",
                    onActionClick = onNavigateBack,
                )
            }
            return
        }

        // Side-by-side full-height panes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            ComparePane(
                label = "BEFORE",
                photo = left,
                file = remember(left?.relativePath) { left?.let { resolvePhotoFile(it.relativePath) } },
                unitSystem = state.unitSystem,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            Box(
                modifier = Modifier
                    .width(spacing.hairline)
                    .fillMaxHeight()
                    .background(colors.hairline),
            )
            ComparePane(
                label = "AFTER",
                photo = right,
                file = remember(right?.relativePath) { right?.let { resolvePhotoFile(it.relativePath) } },
                unitSystem = state.unitSystem,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Bottom hairline delta readout
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "WEIGHT DELTA",
                    style = type.sectionLabel,
                    color = colors.textMuted,
                )
                val deltaKg = if (left?.weightKgAtCapture != null && right?.weightKgAtCapture != null) {
                    right.weightKgAtCapture - left.weightKgAtCapture
                } else {
                    null
                }
                val unit = UnitConverter.weightUnit(state.unitSystem)
                val deltaText = deltaKg?.let { d ->
                    val disp = UnitConverter.kgToDisplay(d, state.unitSystem)
                    val sign = if (disp > 0.05) "+" else ""
                    String.format(Locale.US, "%s%.1f %s", sign, disp, unit)
                } ?: "--"
                val deltaColor = when {
                    deltaKg == null || abs(deltaKg) < 0.05 -> colors.textPrimary
                    deltaKg < 0 -> colors.positive
                    else -> colors.accent
                }
                Text(
                    text = deltaText,
                    style = type.bodyNumeric,
                    color = deltaColor,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "ELAPSED",
                    style = type.sectionLabel,
                    color = colors.textMuted,
                )
                val elapsedText = if (left != null && right != null) {
                    val leftDate = Instant.ofEpochMilli(left.recordedAt).atZone(ZoneId.systemDefault()).toLocalDate()
                    val rightDate = Instant.ofEpochMilli(right.recordedAt).atZone(ZoneId.systemDefault()).toLocalDate()
                    val days = ChronoUnit.DAYS.between(leftDate, rightDate)
                    val prefix = if (days > 0) "+" else ""
                    "$prefix$days d"
                } else {
                    "--"
                }
                Text(
                    text = elapsedText,
                    style = type.bodyNumeric,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun ComparePane(
    label: String,
    photo: ProgressPhoto?,
    file: File?,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    Column(
        modifier = modifier.background(colors.background),
    ) {
        // Header strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = if (photo != null) "$label · ${photo.angleTag.name}" else label,
                style = type.sectionLabel,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = photo?.let { formatCompareDate(it.recordedAt) } ?: "Deleted",
                style = type.caption,
                color = if (photo != null) colors.textPrimary else colors.danger,
                maxLines = 1,
            )
        }
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)

        // Photo area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(colors.background),
            contentAlignment = Alignment.Center,
        ) {
            if (photo == null) {
                Text(
                    text = "Photo deleted",
                    style = type.caption,
                    color = colors.textMuted,
                )
            } else if (file == null || !file.exists()) {
                Text(
                    text = "File missing",
                    style = type.caption,
                    color = colors.textMuted,
                )
            } else {
                AsyncImage(
                    model = file,
                    contentDescription = "${photo.angleTag.label} comparison photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Capture weight footer
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "WEIGHT",
                style = type.sectionLabel,
                color = colors.textMuted,
            )
            Text(
                text = photo?.weightKgAtCapture?.let {
                    UnitConverter.formatWeight(it, unitSystem)
                } ?: "--",
                style = type.bodyNumeric,
                color = colors.textPrimary,
            )
        }
    }
}

private fun formatCompareDate(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
}
