package com.fitnesstracker.app.ui.train

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.repository.StrengthRepository
import com.fitnesstracker.app.domain.model.Equipment
import com.fitnesstracker.app.domain.model.Exercise
import com.fitnesstracker.app.domain.model.MuscleGroup
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExerciseLibraryUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val selectedMuscleGroup: MuscleGroup? = null,
    val exercises: List<Exercise> = emptyList(),
    val createError: String? = null,
    val isCreating: Boolean = false,
)

sealed interface ExerciseLibraryEvent {
    data object ExerciseAddedToSession : ExerciseLibraryEvent
    data object CustomExerciseCreated : ExerciseLibraryEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val strengthRepository: StrengthRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val muscleGroupFlow = MutableStateFlow<MuscleGroup?>(null)
    private val createErrorFlow = MutableStateFlow<String?>(null)
    private val isCreatingFlow = MutableStateFlow(false)
    private var isAddingToSession = false

    private val _events = Channel<ExerciseLibraryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val exercisesFlow = combine(queryFlow, muscleGroupFlow) { query, muscle ->
        query to muscle
    }.flatMapLatest { (query, muscle) ->
        strengthRepository.observeExercises(query = query, muscleGroup = muscle)
    }

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        queryFlow,
        muscleGroupFlow,
        exercisesFlow,
        createErrorFlow,
        isCreatingFlow,
    ) { query, muscle, exercises, error, creating ->
        ExerciseLibraryUiState(
            isLoading = false,
            query = query,
            selectedMuscleGroup = muscle,
            exercises = exercises,
            createError = error,
            isCreating = creating,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseLibraryUiState(),
    )

    fun setQuery(query: String) {
        queryFlow.value = query
    }

    fun selectMuscleGroup(group: MuscleGroup?) {
        muscleGroupFlow.value = group
    }

    fun clearCreateError() {
        createErrorFlow.value = null
    }

    fun addExerciseToSession(sessionId: Long, exerciseId: Long) {
        if (isAddingToSession) return
        isAddingToSession = true
        viewModelScope.launch {
            try {
                strengthRepository.addExerciseToSession(sessionId, exerciseId)
                _events.send(ExerciseLibraryEvent.ExerciseAddedToSession)
            } finally {
                isAddingToSession = false
            }
        }
    }

    fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment,
    ) {
        if (isCreatingFlow.value) return
        isCreatingFlow.value = true
        createErrorFlow.value = null
        viewModelScope.launch {
            try {
                val result = strengthRepository.createCustomExercise(name, muscleGroup, equipment)
                if (result.isSuccess) {
                    _events.send(ExerciseLibraryEvent.CustomExerciseCreated)
                } else {
                    createErrorFlow.value = result.exceptionOrNull()?.message ?: "Could not create exercise"
                }
            } finally {
                isCreatingFlow.value = false
            }
        }
    }

    fun deleteCustomExercise(exercise: Exercise) {
        viewModelScope.launch {
            strengthRepository.deleteCustomExercise(exercise)
        }
    }
}
