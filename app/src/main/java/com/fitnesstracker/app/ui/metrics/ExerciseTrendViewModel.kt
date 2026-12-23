package com.fitnesstracker.app.ui.metrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.local.dao.WorkoutDao
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.StrengthRepository
import com.fitnesstracker.app.domain.calculator.OneRepMax
import com.fitnesstracker.app.domain.model.Exercise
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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExerciseRecentSet(
    val sessionId: Long,
    val sessionStartedAt: Long,
    val weightKg: Double,
    val reps: Int,
    val estimatedOneRepMaxKg: Double,
)

data class ExerciseTrendUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val selectedRange: TimeRange = TimeRange.TWELVE_WEEKS,
    val exercise: Exercise? = null,
    val exerciseMissing: Boolean = false,
    val bestOneRepMaxKg: Double? = null,
    val maxWeightKg: Double? = null,
    val oneRepMaxSeries: List<TimeSeriesPoint> = emptyList(),
    val volumeSeries: List<TimeSeriesPoint> = emptyList(),
    val recentSets: List<ExerciseRecentSet> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseTrendViewModel @Inject constructor(
    private val strengthRepository: StrengthRepository,
    private val workoutDao: WorkoutDao,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val exerciseIdFlow = MutableStateFlow<Long?>(null)
    private val selectedRangeFlow = MutableStateFlow(TimeRange.TWELVE_WEEKS)
    private val loadedExerciseFlow = MutableStateFlow<Pair<Long, Exercise?>?>(null)

    private val seriesDataFlow = combine(
        exerciseIdFlow.filterNotNull(),
        selectedRangeFlow,
    ) { id, range ->
        id to range
    }.flatMapLatest { (id, range) ->
        combine(
            strengthRepository.observeExerciseOneRepMaxSeries(id, range),
            strengthRepository.observeExerciseVolumeSeries(id, range),
            workoutDao.observeExerciseSetRecordsSince(id, range.startEpochMillis()),
        ) { orm, vol, records ->
            val recent = records
                .sortedByDescending { it.sessionStartedAt }
                .take(30)
                .map { r ->
                    ExerciseRecentSet(
                        sessionId = r.sessionId,
                        sessionStartedAt = r.sessionStartedAt,
                        weightKg = r.weightKg,
                        reps = r.reps,
                        estimatedOneRepMaxKg = OneRepMax.estimateEpley(r.weightKg, r.reps),
                    )
                }
            val bestOrm = orm.maxOfOrNull { it.value }
            val maxWeight = records.maxOfOrNull { it.weightKg }
            Triple(Triple(orm, vol, recent), bestOrm, maxWeight)
        }
    }

    val uiState: StateFlow<ExerciseTrendUiState> = combine(
        loadedExerciseFlow,
        selectedRangeFlow,
        seriesDataFlow,
        settingsStore.settings,
    ) { loadedEx, range, (seriesTuple, bestOrm, maxWeight), settings ->
        val (orm, vol, recent) = seriesTuple
        ExerciseTrendUiState(
            isLoading = loadedEx == null,
            errorMessage = null,
            unitSystem = settings.unitSystem,
            selectedRange = range,
            exercise = loadedEx?.second,
            exerciseMissing = loadedEx != null && loadedEx.second == null,
            bestOneRepMaxKg = bestOrm,
            maxWeightKg = maxWeight,
            oneRepMaxSeries = orm,
            volumeSeries = vol,
            recentSets = recent,
        )
    }
        .catch { throwable ->
            emit(
                ExerciseTrendUiState(
                    isLoading = false,
                    errorMessage = throwable.message ?: "Failed to load exercise trend",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ExerciseTrendUiState(isLoading = true),
        )

    fun loadExercise(exerciseId: Long) {
        if (exerciseIdFlow.value == exerciseId && loadedExerciseFlow.value?.first == exerciseId) return
        exerciseIdFlow.value = exerciseId
        viewModelScope.launch {
            val exercise = try {
                strengthRepository.getExerciseById(exerciseId)
            } catch (_: Exception) {
                null
            }
            loadedExerciseFlow.value = exerciseId to exercise
        }
    }

    fun selectRange(range: TimeRange) {
        selectedRangeFlow.value = range
    }
}
