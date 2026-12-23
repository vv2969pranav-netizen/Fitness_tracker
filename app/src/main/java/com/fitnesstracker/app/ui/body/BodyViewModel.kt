package com.fitnesstracker.app.ui.body

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.BodyRepository
import com.fitnesstracker.app.data.storage.CaptureTarget
import com.fitnesstracker.app.data.storage.PhotoStorage
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.BodyMeasurement
import com.fitnesstracker.app.domain.model.PhotoAngle
import com.fitnesstracker.app.domain.model.ProgressPhoto
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.domain.model.TimeSeriesPoint
import com.fitnesstracker.app.domain.model.UnitSystem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class BodyLatestMetrics(
    val bodyFatPercent: Double? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armLeftCm: Double? = null,
    val armRightCm: Double? = null,
    val thighCm: Double? = null,
)

data class BodyUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val latestWeightKg: Double? = null,
    val latestWeightAt: Long? = null,
    val weightDeltaKg: Double? = null,
    val weightSparkline: List<TimeSeriesPoint> = emptyList(),
    val latestMetrics: BodyLatestMetrics = BodyLatestMetrics(),
    val measurements: List<BodyMeasurement> = emptyList(),
    val selectedAngleFilter: PhotoAngle? = null,
    val photos: List<ProgressPhoto> = emptyList(),
    val totalPhotoCount: Int = 0,
    val isCompareMode: Boolean = false,
    val selectedCompareIds: List<Long> = emptyList(),
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

private data class BodyDataSnapshot(
    val measurements: List<BodyMeasurement>,
    val weightSeries: List<TimeSeriesPoint>,
    val photos: List<ProgressPhoto>,
    val allPhotosCount: Int,
)

private data class BodyUiControlState(
    val selectedAngleFilter: PhotoAngle? = null,
    val isCompareMode: Boolean = false,
    val selectedCompareIds: List<Long> = emptyList(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BodyViewModel @Inject constructor(
    private val bodyRepository: BodyRepository,
    private val photoStorage: PhotoStorage,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val angleFilter = MutableStateFlow<PhotoAngle?>(null)
    private val controlState = MutableStateFlow(BodyUiControlState())

    private val filteredPhotosFlow = angleFilter.flatMapLatest { filter ->
        bodyRepository.observePhotos(filter)
    }

    private val dataFlow = combine(
        bodyRepository.observeMeasurements(),
        bodyRepository.observeWeightSeries(TimeRange.TWELVE_WEEKS),
        filteredPhotosFlow,
        bodyRepository.observePhotos(null),
    ) { measurements, weightSeries, filteredPhotos, allPhotos ->
        BodyDataSnapshot(
            measurements = measurements,
            weightSeries = weightSeries,
            photos = filteredPhotos,
            allPhotosCount = allPhotos.size,
        )
    }

    val uiState: StateFlow<BodyUiState> = combine(
        dataFlow,
        settingsStore.settings,
        controlState,
    ) { data, settings, controls ->
        val latestWeightEntry = data.measurements.firstOrNull { it.weightKg != null }
        val prevWeightEntry = data.measurements
            .filter { it.weightKg != null }
            .getOrNull(1)
        val deltaKg = if (latestWeightEntry?.weightKg != null && prevWeightEntry?.weightKg != null) {
            latestWeightEntry.weightKg - prevWeightEntry.weightKg
        } else {
            null
        }

        val latestMetrics = BodyLatestMetrics(
            bodyFatPercent = data.measurements.firstOrNull { it.bodyFatPercent != null }?.bodyFatPercent,
            waistCm = data.measurements.firstOrNull { it.waistCm != null }?.waistCm,
            chestCm = data.measurements.firstOrNull { it.chestCm != null }?.chestCm,
            armLeftCm = data.measurements.firstOrNull { it.armLeftCm != null }?.armLeftCm,
            armRightCm = data.measurements.firstOrNull { it.armRightCm != null }?.armRightCm,
            thighCm = data.measurements.firstOrNull { it.thighCm != null }?.thighCm,
        )

        val validCompareIds = controls.selectedCompareIds.filter { id ->
            data.photos.any { it.id == id }
        }

        BodyUiState(
            isLoading = false,
            isSaving = controls.isSaving,
            unitSystem = settings.unitSystem,
            latestWeightKg = latestWeightEntry?.weightKg,
            latestWeightAt = latestWeightEntry?.recordedAt,
            weightDeltaKg = deltaKg,
            weightSparkline = data.weightSeries,
            latestMetrics = latestMetrics,
            measurements = data.measurements,
            selectedAngleFilter = controls.selectedAngleFilter,
            photos = data.photos,
            totalPhotoCount = data.allPhotosCount,
            isCompareMode = controls.isCompareMode,
            selectedCompareIds = validCompareIds,
            errorMessage = controls.errorMessage,
            statusMessage = controls.statusMessage,
        )
    }
        .catch { throwable ->
            emit(
                BodyUiState(
                    isLoading = false,
                    errorMessage = throwable.message ?: "Failed to load body data",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BodyUiState(isLoading = true),
        )

    fun setAngleFilter(angle: PhotoAngle?) {
        angleFilter.value = angle
        controlState.update { it.copy(selectedAngleFilter = angle) }
    }

    fun saveMeasurement(
        weightInput: String,
        bodyFatInput: String,
        waistInput: String,
        chestInput: String,
        armLeftInput: String,
        armRightInput: String,
        thighInput: String,
        notes: String,
        onSuccess: () -> Unit,
    ) {
        val unitSystem = uiState.value.unitSystem
        val weightKg = parsePositiveDouble(weightInput)?.let { UnitConverter.displayToKg(it, unitSystem) }
        val bodyFat = parsePositiveDouble(bodyFatInput)?.coerceIn(1.0, 75.0)
        val waistCm = parsePositiveDouble(waistInput)?.let { UnitConverter.displayToCm(it, unitSystem) }
        val chestCm = parsePositiveDouble(chestInput)?.let { UnitConverter.displayToCm(it, unitSystem) }
        val armLeftCm = parsePositiveDouble(armLeftInput)?.let { UnitConverter.displayToCm(it, unitSystem) }
        val armRightCm = parsePositiveDouble(armRightInput)?.let { UnitConverter.displayToCm(it, unitSystem) }
        val thighCm = parsePositiveDouble(thighInput)?.let { UnitConverter.displayToCm(it, unitSystem) }

        if (weightKg == null &&
            bodyFat == null &&
            waistCm == null &&
            chestCm == null &&
            armLeftCm == null &&
            armRightCm == null &&
            thighCm == null
        ) {
            controlState.update { it.copy(errorMessage = "Enter at least one measurement") }
            return
        }

        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            try {
                bodyRepository.saveMeasurement(
                    BodyMeasurement(
                        id = 0L,
                        recordedAt = System.currentTimeMillis(),
                        weightKg = weightKg,
                        bodyFatPercent = bodyFat,
                        waistCm = waistCm,
                        chestCm = chestCm,
                        armLeftCm = armLeftCm,
                        armRightCm = armRightCm,
                        thighCm = thighCm,
                        notes = notes.trim(),
                    ),
                )
                controlState.update { it.copy(isSaving = false, statusMessage = "Measurement saved") }
                onSuccess()
            } catch (e: Exception) {
                controlState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "Failed to save measurement",
                    )
                }
            }
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            try {
                bodyRepository.deleteMeasurement(id)
            } catch (e: Exception) {
                controlState.update {
                    it.copy(errorMessage = e.message ?: "Failed to delete measurement")
                }
            }
        }
    }

    fun prepareCameraCapture(): CaptureTarget? {
        return try {
            photoStorage.createTempCaptureTarget()
        } catch (e: Exception) {
            controlState.update {
                it.copy(errorMessage = "Camera unavailable. Choose from gallery instead.")
            }
            null
        }
    }

    fun handleCameraResult(
        relativePath: String,
        success: Boolean,
        angle: PhotoAngle,
        weightInput: String,
        notes: String,
    ) {
        viewModelScope.launch {
            if (!success) {
                photoStorage.deleteFile(relativePath)
                return@launch
            }
            val file = photoStorage.resolveFile(relativePath)
            if (file == null || !file.exists() || file.length() == 0L) {
                photoStorage.deleteFile(relativePath)
                controlState.update {
                    it.copy(errorMessage = "Capture failed. Try again or choose from gallery.")
                }
                return@launch
            }

            val unitSystem = uiState.value.unitSystem
            val weightKg = parsePositiveDouble(weightInput)?.let {
                UnitConverter.displayToKg(it, unitSystem)
            } ?: uiState.value.latestWeightKg

            try {
                bodyRepository.addPhoto(
                    relativePath = relativePath,
                    angleTag = angle,
                    recordedAt = System.currentTimeMillis(),
                    weightKgAtCapture = weightKg,
                    notes = notes.trim(),
                )
                controlState.update { it.copy(statusMessage = "Photo saved privately", errorMessage = null) }
            } catch (e: Exception) {
                photoStorage.deleteFile(relativePath)
                controlState.update {
                    it.copy(errorMessage = e.message ?: "Could not save photo")
                }
            }
        }
    }

    fun importPhotoFromUri(
        uri: Uri,
        angle: PhotoAngle,
        weightInput: String,
        notes: String,
    ) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            val unitSystem = uiState.value.unitSystem
            val weightKg = parsePositiveDouble(weightInput)?.let {
                UnitConverter.displayToKg(it, unitSystem)
            } ?: uiState.value.latestWeightKg

            try {
                val imported = bodyRepository.importPhoto(
                    sourceUri = uri,
                    angleTag = angle,
                    weightKgAtCapture = weightKg,
                    notes = notes.trim(),
                )
                if (imported != null) {
                    controlState.update {
                        it.copy(isSaving = false, statusMessage = "Photo saved privately")
                    }
                } else {
                    controlState.update {
                        it.copy(isSaving = false, errorMessage = "Could not import image")
                    }
                }
            } catch (e: Exception) {
                controlState.update {
                    it.copy(isSaving = false, errorMessage = e.message ?: "Could not import image")
                }
            }
        }
    }

    fun deletePhoto(photo: ProgressPhoto) {
        viewModelScope.launch {
            try {
                bodyRepository.deletePhoto(photo)
                controlState.update {
                    it.copy(
                        selectedCompareIds = it.selectedCompareIds.filter { id -> id != photo.id },
                        statusMessage = "Photo deleted",
                    )
                }
            } catch (e: Exception) {
                controlState.update {
                    it.copy(errorMessage = e.message ?: "Could not delete photo")
                }
            }
        }
    }

    fun toggleCompareMode() {
        controlState.update { current ->
            val next = !current.isCompareMode
            current.copy(
                isCompareMode = next,
                selectedCompareIds = if (next) current.selectedCompareIds else emptyList(),
            )
        }
    }

    fun togglePhotoSelection(photoId: Long) {
        controlState.update { current ->
            val existing = current.selectedCompareIds
            val updated = when {
                photoId in existing -> existing - photoId
                existing.size >= 2 -> listOf(existing.last(), photoId)
                else -> existing + photoId
            }
            current.copy(selectedCompareIds = updated)
        }
    }

    fun exitCompareMode() {
        controlState.update { it.copy(isCompareMode = false, selectedCompareIds = emptyList()) }
    }

    fun resolvePhotoFile(relativePath: String): File? = bodyRepository.resolvePhotoFile(relativePath)

    fun showError(message: String) {
        controlState.update { it.copy(errorMessage = message, statusMessage = null) }
    }

    fun clearMessages() {
        controlState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    private fun parsePositiveDouble(raw: String): Double? {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return parsed.takeIf { it > 0.0 && it.isFinite() }
    }
}
