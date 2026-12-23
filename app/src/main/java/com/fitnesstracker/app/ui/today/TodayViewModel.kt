package com.fitnesstracker.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.BodyRepository
import com.fitnesstracker.app.data.repository.CardioRepository
import com.fitnesstracker.app.data.repository.StrengthRepository
import com.fitnesstracker.app.domain.model.CardioSession
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WeeklyBarPoint
import com.fitnesstracker.app.domain.model.WorkoutSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TodayUiState(
    val isLoading: Boolean = true,
    val isStartingWorkout: Boolean = false,
    val errorMessage: String? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val activeSession: WorkoutSession? = null,
    val lastSession: WorkoutSession? = null,
    val weeklyVolume: List<WeeklyBarPoint> = emptyList(),
    val latestRun: CardioSession? = null,
    val latestWeightKg: Double? = null,
    val latestWeightRecordedAt: Long? = null,
    val weightDeltaKg: Double? = null,
) {
    val hasAnyData: Boolean
        get() = activeSession != null ||
            lastSession != null ||
            weeklyVolume.any { it.value > 0.0 } ||
            latestRun != null ||
            latestWeightKg != null
}

private data class TodayCoreData(
    val activeSession: WorkoutSession?,
    val lastSession: WorkoutSession?,
    val weeklyVolume: List<WeeklyBarPoint>,
    val latestRun: CardioSession?,
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val strengthRepository: StrengthRepository,
    private val cardioRepository: CardioRepository,
    private val bodyRepository: BodyRepository,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val isStartingWorkout = MutableStateFlow(false)
    private val localError = MutableStateFlow<String?>(null)

    private val coreFlow = combine(
        strengthRepository.observeActiveSession(),
        strengthRepository.observeCompletedSessions(limit = 1).map { it.firstOrNull() },
        strengthRepository.observeWeeklyVolume(TimeRange.FOUR_WEEKS),
        cardioRepository.observeRecentSessions(limit = 1).map { it.firstOrNull() },
    ) { active, last, weekly, run ->
        TodayCoreData(
            activeSession = active,
            lastSession = last,
            weeklyVolume = weekly,
            latestRun = run,
        )
    }

    private val bodyFlow = combine(
        bodyRepository.observeLatestWeight(),
        bodyRepository.observeWeightSeries(TimeRange.ALL),
    ) { latest, series ->
        val delta = if (series.size >= 2) {
            series.last().value - series[series.lastIndex - 1].value
        } else {
            null
        }
        Triple(latest, delta, series.size)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        coreFlow,
        bodyFlow,
        settingsStore.settings,
        isStartingWorkout,
        localError,
    ) { core, (latestWeight, deltaKg, _), settings, starting, error ->
        TodayUiState(
            isLoading = false,
            isStartingWorkout = starting,
            errorMessage = error,
            unitSystem = settings.unitSystem,
            activeSession = core.activeSession,
            lastSession = core.lastSession,
            weeklyVolume = core.weeklyVolume,
            latestRun = core.latestRun,
            latestWeightKg = latestWeight?.weightKg,
            latestWeightRecordedAt = latestWeight?.recordedAt,
            weightDeltaKg = deltaKg,
        )
    }
        .catch { throwable ->
            emit(
                TodayUiState(
                    isLoading = false,
                    errorMessage = throwable.message ?: "Failed to load dashboard",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = TodayUiState(isLoading = true),
        )

    fun startEmptyWorkout(onCreated: (Long) -> Unit) {
        if (isStartingWorkout.value) return
        viewModelScope.launch {
            isStartingWorkout.value = true
            localError.value = null
            try {
                val id = strengthRepository.startEmptyWorkout()
                onCreated(id)
            } catch (e: Exception) {
                localError.value = e.message ?: "Could not start workout"
            } finally {
                isStartingWorkout.value = false
            }
        }
    }

    fun clearError() {
        localError.value = null
    }
}
