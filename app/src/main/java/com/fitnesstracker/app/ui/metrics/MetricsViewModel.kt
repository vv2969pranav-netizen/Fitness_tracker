package com.fitnesstracker.app.ui.metrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.BodyRepository
import com.fitnesstracker.app.data.repository.CardioRepository
import com.fitnesstracker.app.data.repository.StrengthRepository
import com.fitnesstracker.app.domain.model.Exercise
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.domain.model.TimeSeriesPoint
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WeeklyBarPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MetricsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val selectedRange: TimeRange = TimeRange.TWELVE_WEEKS,
    val exercises: List<Exercise> = emptyList(),
    val selectedExercise: Exercise? = null,
    val weeklyVolume: List<WeeklyBarPoint> = emptyList(),
    val topLiftSeries: List<TimeSeriesPoint> = emptyList(),
    val weeklyDistance: List<WeeklyBarPoint> = emptyList(),
    val weightSeries: List<TimeSeriesPoint> = emptyList(),
)

private data class MetricsRangeData(
    val weeklyVolume: List<WeeklyBarPoint>,
    val weeklyDistance: List<WeeklyBarPoint>,
    val weightSeries: List<TimeSeriesPoint>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MetricsViewModel @Inject constructor(
    private val strengthRepository: StrengthRepository,
    private val cardioRepository: CardioRepository,
    private val bodyRepository: BodyRepository,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val selectedRangeFlow = MutableStateFlow(TimeRange.TWELVE_WEEKS)
    private val selectedExerciseIdFlow = MutableStateFlow<Long?>(null)

    private val exercisesFlow = strengthRepository.observeExercises()

    private val resolvedExerciseFlow = combine(
        exercisesFlow,
        selectedExerciseIdFlow,
    ) { exercises, requestedId ->
        val selected = requestedId?.let { id -> exercises.firstOrNull { it.id == id } }
            ?: defaultPrimaryExercise(exercises)
        exercises to selected
    }

    private val rangeDataFlow = selectedRangeFlow.flatMapLatest { range ->
        combine(
            strengthRepository.observeWeeklyVolume(range),
            cardioRepository.observeWeeklyDistance(range),
            bodyRepository.observeWeightSeries(range),
        ) { vol, dist, weight ->
            MetricsRangeData(
                weeklyVolume = vol,
                weeklyDistance = dist,
                weightSeries = weight,
            )
        }
    }

    private val topLiftSeriesFlow = combine(
        resolvedExerciseFlow,
        selectedRangeFlow,
    ) { (_, selected), range ->
        selected?.id to range
    }.flatMapLatest { (exerciseId, range) ->
        if (exerciseId == null) {
            flowOf(emptyList())
        } else {
            strengthRepository.observeExerciseOneRepMaxSeries(exerciseId, range)
        }
    }

    val uiState: StateFlow<MetricsUiState> = combine(
        selectedRangeFlow,
        resolvedExerciseFlow,
        rangeDataFlow,
        topLiftSeriesFlow,
        settingsStore.settings,
    ) { range, (exercises, selectedExercise), rangeData, topLiftSeries, settings ->
        MetricsUiState(
            isLoading = false,
            errorMessage = null,
            unitSystem = settings.unitSystem,
            selectedRange = range,
            exercises = exercises,
            selectedExercise = selectedExercise,
            weeklyVolume = rangeData.weeklyVolume,
            topLiftSeries = topLiftSeries,
            weeklyDistance = rangeData.weeklyDistance,
            weightSeries = rangeData.weightSeries,
        )
    }
        .catch { throwable ->
            emit(
                MetricsUiState(
                    isLoading = false,
                    errorMessage = throwable.message ?: "Failed to load metrics",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = MetricsUiState(isLoading = true),
        )

    fun selectRange(range: TimeRange) {
        selectedRangeFlow.value = range
    }

    fun selectExercise(exerciseId: Long) {
        selectedExerciseIdFlow.value = exerciseId
    }

    private fun defaultPrimaryExercise(exercises: List<Exercise>): Exercise? {
        if (exercises.isEmpty()) return null
        val preferred = listOf("bench press", "back squat", "squat", "deadlift")
        for (keyword in preferred) {
            val match = exercises.firstOrNull { it.name.contains(keyword, ignoreCase = true) }
            if (match != null) return match
        }
        return exercises.first()
    }
}
