package com.fitnesstracker.app.ui.train

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.StrengthRepository
import com.fitnesstracker.app.domain.model.Routine
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WorkoutSession
import com.fitnesstracker.app.domain.model.WorkoutSessionDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrainUiState(
    val isLoading: Boolean = true,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val activeSession: WorkoutSession? = null,
    val routines: List<Routine> = emptyList(),
    val recentSessions: List<WorkoutSession> = emptyList(),
    val selectedSessionDetail: WorkoutSessionDetail? = null,
    val pendingRoutineId: Long? = null,
)

sealed interface TrainEvent {
    data class OpenActiveWorkout(val sessionId: Long) : TrainEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TrainViewModel @Inject constructor(
    private val strengthRepository: StrengthRepository,
    settingsStore: SettingsStore,
) : ViewModel() {

    private val selectedSessionId = MutableStateFlow<Long?>(null)
    private val pendingRoutineId = MutableStateFlow<Long?>(null)
    private val _events = Channel<TrainEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val selectedSessionDetail = selectedSessionId.flatMapLatest { id ->
        if (id == null) flowOf(null) else strengthRepository.observeSessionDetail(id)
    }

    val uiState: StateFlow<TrainUiState> = combine(
        settingsStore.settings,
        strengthRepository.observeActiveSession(),
        strengthRepository.observeRoutines(),
        strengthRepository.observeCompletedSessions(limit = 30),
        combine(selectedSessionDetail, pendingRoutineId) { detail, pending -> detail to pending },
    ) { settings, active, routines, recent, (detail, pending) ->
        TrainUiState(
            isLoading = false,
            unitSystem = settings.unitSystem,
            activeSession = active,
            routines = routines,
            recentSessions = recent,
            selectedSessionDetail = detail,
            pendingRoutineId = pending,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrainUiState(),
    )

    fun startEmptyWorkout() {
        viewModelScope.launch {
            val sessionId = strengthRepository.startEmptyWorkout()
            _events.send(TrainEvent.OpenActiveWorkout(sessionId))
        }
    }

    fun onRoutineClicked(routineId: Long) {
        val active = uiState.value.activeSession
        if (active != null) {
            pendingRoutineId.value = routineId
            return
        }
        viewModelScope.launch {
            val sessionId = strengthRepository.startWorkoutFromRoutine(routineId)
            _events.send(TrainEvent.OpenActiveWorkout(sessionId))
        }
    }

    fun resumeActiveWorkout() {
        pendingRoutineId.value = null
        val active = uiState.value.activeSession ?: return
        viewModelScope.launch {
            _events.send(TrainEvent.OpenActiveWorkout(active.id))
        }
    }

    fun discardAndStartPendingRoutine() {
        val routineId = pendingRoutineId.value ?: return
        val activeId = uiState.value.activeSession?.id
        pendingRoutineId.value = null
        viewModelScope.launch {
            if (activeId != null) {
                strengthRepository.discardWorkout(activeId)
            }
            val sessionId = strengthRepository.startWorkoutFromRoutine(routineId)
            _events.send(TrainEvent.OpenActiveWorkout(sessionId))
        }
    }

    fun dismissPendingRoutine() {
        pendingRoutineId.value = null
    }

    fun openSessionSummary(sessionId: Long) {
        selectedSessionId.value = sessionId
    }

    fun closeSessionSummary() {
        selectedSessionId.value = null
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            if (selectedSessionId.value == sessionId) {
                selectedSessionId.value = null
            }
            strengthRepository.discardWorkout(sessionId)
        }
    }
}
