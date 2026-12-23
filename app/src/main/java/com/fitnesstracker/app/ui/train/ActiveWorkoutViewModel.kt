package com.fitnesstracker.app.ui.train

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.StrengthRepository
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WorkoutSessionDetail
import com.fitnesstracker.app.domain.model.WorkoutSet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RestTimerState(
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 90,
)

data class ActiveWorkoutUiState(
    val isLoading: Boolean = true,
    val sessionDetail: WorkoutSessionDetail? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val defaultRestSeconds: Int = 90,
    val restTimer: RestTimerState = RestTimerState(),
    val isBusy: Boolean = false,
)

sealed interface ActiveWorkoutEvent {
    data object SetCompleted : ActiveWorkoutEvent
    data class PrAchieved(val exerciseName: String, val estOneRepMaxKg: Double) : ActiveWorkoutEvent
    data object RestTimerFinished : ActiveWorkoutEvent
    data object Finished : ActiveWorkoutEvent
    data object Discarded : ActiveWorkoutEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    private val strengthRepository: StrengthRepository,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val sessionIdFlow = MutableStateFlow<Long?>(null)
    private val restTimerFlow = MutableStateFlow(RestTimerState())
    private val busyFlow = MutableStateFlow(false)
    private val _events = Channel<ActiveWorkoutEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var restTimerJob: Job? = null

    private sealed interface SessionLoadState {
        data object Loading : SessionLoadState
        data class Loaded(val detail: WorkoutSessionDetail?) : SessionLoadState
    }

    private val sessionDetailFlow = sessionIdFlow.flatMapLatest { id ->
        if (id == null || id <= 0L) {
            flowOf(if (id == null) SessionLoadState.Loading else SessionLoadState.Loaded(null))
        } else {
            kotlinx.coroutines.flow.flow {
                emit(SessionLoadState.Loading)
                strengthRepository.observeSessionDetail(id).collect { detail ->
                    emit(SessionLoadState.Loaded(detail))
                }
            }
        }
    }

    val uiState: StateFlow<ActiveWorkoutUiState> = combine(
        sessionDetailFlow,
        settingsStore.settings,
        restTimerFlow,
        busyFlow,
    ) { loadState, settings, restTimer, isBusy ->
        ActiveWorkoutUiState(
            isLoading = loadState is SessionLoadState.Loading,
            sessionDetail = (loadState as? SessionLoadState.Loaded)?.detail,
            unitSystem = settings.unitSystem,
            defaultRestSeconds = settings.defaultRestSeconds,
            restTimer = restTimer,
            isBusy = isBusy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActiveWorkoutUiState(),
    )

    fun bindSession(sessionId: Long) {
        if (sessionIdFlow.value != sessionId) {
            sessionIdFlow.value = sessionId
        }
    }

    fun updateMetadata(name: String, notes: String) {
        val sessionId = sessionIdFlow.value ?: return
        viewModelScope.launch {
            strengthRepository.updateSessionMetadata(sessionId, name, notes)
        }
    }

    fun addSet(exerciseId: Long) {
        val sessionId = sessionIdFlow.value ?: return
        viewModelScope.launch {
            strengthRepository.addSet(sessionId, exerciseId)
        }
    }

    fun deleteSet(setId: Long) {
        viewModelScope.launch {
            strengthRepository.deleteSet(setId)
        }
    }

    fun removeExercise(exerciseId: Long) {
        val sessionId = sessionIdFlow.value ?: return
        viewModelScope.launch {
            strengthRepository.removeExerciseFromSession(sessionId, exerciseId)
        }
    }

    fun saveSetDraft(
        set: WorkoutSet,
        weightInput: String,
        repsInput: String,
        weightEdited: Boolean,
        unitSystem: UnitSystem,
    ) {
        val weightKg = resolveWeightKg(set.weightKg, weightInput, weightEdited, unitSystem)
        val reps = repsInput.trim().toIntOrNull()?.coerceAtLeast(0) ?: set.reps
        if (weightKg == set.weightKg && reps == set.reps) return
        viewModelScope.launch {
            strengthRepository.updateSet(set.copy(weightKg = weightKg, reps = reps))
        }
    }

    fun toggleWarmup(
        set: WorkoutSet,
        weightInput: String,
        repsInput: String,
        weightEdited: Boolean,
        unitSystem: UnitSystem,
    ) {
        val weightKg = resolveWeightKg(set.weightKg, weightInput, weightEdited, unitSystem)
        val reps = repsInput.trim().toIntOrNull()?.coerceAtLeast(0) ?: set.reps
        viewModelScope.launch {
            strengthRepository.completeSet(
                setId = set.id,
                weightKg = weightKg,
                reps = reps,
                rpe = set.rpe,
                isWarmup = !set.isWarmup,
                completed = set.isCompleted,
            )
        }
    }

    fun toggleCompleteSet(
        exerciseName: String,
        set: WorkoutSet,
        weightInput: String,
        repsInput: String,
        weightEdited: Boolean,
        unitSystem: UnitSystem,
    ) {
        val targetCompleted = !set.isCompleted
        val weightKg = resolveWeightKg(set.weightKg, weightInput, weightEdited, unitSystem)
        val reps = repsInput.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0

        viewModelScope.launch {
            val updated = strengthRepository.completeSet(
                setId = set.id,
                weightKg = weightKg,
                reps = reps,
                rpe = set.rpe,
                isWarmup = set.isWarmup,
                completed = targetCompleted,
            )
            if (updated != null && targetCompleted) {
                if (updated.isPr) {
                    _events.send(
                        ActiveWorkoutEvent.PrAchieved(
                            exerciseName = exerciseName,
                            estOneRepMaxKg = updated.estimatedOneRepMaxKg,
                        ),
                    )
                } else {
                    _events.send(ActiveWorkoutEvent.SetCompleted)
                }
                startRestTimer(uiState.value.defaultRestSeconds)
            }
        }
    }

    fun startRestTimer(seconds: Int) {
        val total = seconds.coerceAtLeast(1)
        restTimerJob?.cancel()
        restTimerFlow.value = RestTimerState(
            isRunning = true,
            remainingSeconds = total,
            totalSeconds = total,
        )
        restTimerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                var finished = false
                restTimerFlow.update { current ->
                    if (!current.isRunning) {
                        current
                    } else {
                        val next = (current.remainingSeconds - 1).coerceAtLeast(0)
                        if (next == 0) {
                            finished = true
                            current.copy(isRunning = false, remainingSeconds = 0)
                        } else {
                            current.copy(remainingSeconds = next)
                        }
                    }
                }
                if (finished) {
                    _events.send(ActiveWorkoutEvent.RestTimerFinished)
                    break
                }
                if (!restTimerFlow.value.isRunning) break
            }
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val current = restTimerFlow.value
        if (!current.isRunning) return
        val nextRemaining = (current.remainingSeconds + deltaSeconds).coerceAtLeast(0)
        if (nextRemaining == 0) {
            skipRestTimer()
            return
        }
        val nextTotal = maxOf(current.totalSeconds, nextRemaining)
        restTimerFlow.value = current.copy(
            remainingSeconds = nextRemaining,
            totalSeconds = nextTotal,
        )
    }

    fun skipRestTimer() {
        restTimerJob?.cancel()
        restTimerJob = null
        restTimerFlow.value = RestTimerState(isRunning = false, remainingSeconds = 0, totalSeconds = uiState.value.defaultRestSeconds)
    }

    fun finishWorkout(
        titleDraft: String,
        notesDraft: String,
        pendingEdits: List<Triple<WorkoutSet, String, String>> = emptyList(),
        editedWeightSetIds: Set<Long> = emptySet(),
    ) {
        val sessionId = sessionIdFlow.value ?: return
        if (busyFlow.value) return
        busyFlow.value = true
        skipRestTimer()
        val unitSystem = uiState.value.unitSystem
        viewModelScope.launch {
            try {
                for ((set, weightInput, repsInput) in pendingEdits) {
                    val weightKg = resolveWeightKg(
                        originalKg = set.weightKg,
                        input = weightInput,
                        edited = set.id in editedWeightSetIds,
                        unitSystem = unitSystem,
                    )
                    val reps = repsInput.trim().toIntOrNull()?.coerceAtLeast(0) ?: set.reps
                    if (weightKg != set.weightKg || reps != set.reps) {
                        strengthRepository.updateSet(set.copy(weightKg = weightKg, reps = reps))
                    }
                }
                strengthRepository.updateSessionMetadata(sessionId, titleDraft, notesDraft)
                strengthRepository.finishWorkout(sessionId)
                _events.send(ActiveWorkoutEvent.Finished)
            } finally {
                busyFlow.value = false
            }
        }
    }

    fun discardWorkout() {
        val sessionId = sessionIdFlow.value ?: return
        if (busyFlow.value) return
        busyFlow.value = true
        skipRestTimer()
        viewModelScope.launch {
            try {
                strengthRepository.discardWorkout(sessionId)
                _events.send(ActiveWorkoutEvent.Discarded)
            } finally {
                busyFlow.value = false
            }
        }
    }

    override fun onCleared() {
        restTimerJob?.cancel()
        super.onCleared()
    }

    private fun resolveWeightKg(
        originalKg: Double,
        input: String,
        edited: Boolean,
        unitSystem: UnitSystem,
    ): Double {
        if (!edited) return originalKg
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return 0.0
        val parsed = trimmed.toDoubleOrNull()?.coerceAtLeast(0.0) ?: return originalKg
        return UnitConverter.displayToKg(parsed, unitSystem)
    }
}
