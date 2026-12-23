package com.fitnesstracker.app.ui.train

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitnesstracker.app.data.repository.RoutineExerciseInput
import com.fitnesstracker.app.data.repository.StrengthRepository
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

data class RoutineExerciseDraft(
    val draftId: Long,
    val exercise: Exercise,
    val targetSets: Int = 3,
    val targetReps: Int = 8,
)

data class RoutineEditorUiState(
    val routineId: Long = 0L,
    val isLoading: Boolean = true,
    val name: String = "",
    val notes: String = "",
    val exercises: List<RoutineExerciseDraft> = emptyList(),
    val pickerQuery: String = "",
    val pickerMuscleGroup: MuscleGroup? = null,
    val pickerExercises: List<Exercise> = emptyList(),
    val isSaving: Boolean = false,
) {
    val isExisting: Boolean get() = routineId > 0L
}

sealed interface RoutineEditorEvent {
    data object Saved : RoutineEditorEvent
    data object Deleted : RoutineEditorEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RoutineEditorViewModel @Inject constructor(
    private val strengthRepository: StrengthRepository,
) : ViewModel() {

    private var boundRoutineId: Long? = null
    private var nextDraftId: Long = 1L

    private val routineIdFlow = MutableStateFlow(0L)
    private val isLoadingFlow = MutableStateFlow(true)
    private val nameFlow = MutableStateFlow("")
    private val notesFlow = MutableStateFlow("")
    private val exercisesFlow = MutableStateFlow<List<RoutineExerciseDraft>>(emptyList())
    private val pickerQueryFlow = MutableStateFlow("")
    private val pickerMuscleGroupFlow = MutableStateFlow<MuscleGroup?>(null)
    private val isSavingFlow = MutableStateFlow(false)

    private val _events = Channel<RoutineEditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val pickerExercisesFlow = combine(
        pickerQueryFlow,
        pickerMuscleGroupFlow,
    ) { query, muscle -> query to muscle }.flatMapLatest { (query, muscle) ->
        strengthRepository.observeExercises(query = query, muscleGroup = muscle)
    }

    val uiState: StateFlow<RoutineEditorUiState> = combine(
        combine(routineIdFlow, isLoadingFlow, nameFlow, notesFlow, exercisesFlow) { id, loading, name, notes, exs ->
            DraftSnapshot(id, loading, name, notes, exs)
        },
        combine(pickerQueryFlow, pickerMuscleGroupFlow, pickerExercisesFlow, isSavingFlow) { q, m, list, saving ->
            PickerSnapshot(q, m, list, saving)
        },
    ) { draft, picker ->
        RoutineEditorUiState(
            routineId = draft.routineId,
            isLoading = draft.isLoading,
            name = draft.name,
            notes = draft.notes,
            exercises = draft.exercises,
            pickerQuery = picker.query,
            pickerMuscleGroup = picker.muscleGroup,
            pickerExercises = picker.exercises,
            isSaving = picker.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutineEditorUiState(),
    )

    fun bindRoutine(routineId: Long?) {
        val targetId = routineId?.takeIf { it > 0L } ?: 0L
        if (boundRoutineId == targetId) return
        boundRoutineId = targetId
        routineIdFlow.value = targetId

        if (targetId == 0L) {
            nameFlow.value = ""
            notesFlow.value = ""
            exercisesFlow.value = emptyList()
            isLoadingFlow.value = false
            return
        }

        isLoadingFlow.value = true
        viewModelScope.launch {
            val detail = strengthRepository.getRoutineDetail(targetId)
            if (detail != null) {
                nameFlow.value = detail.routine.name
                notesFlow.value = detail.routine.notes
                exercisesFlow.value = detail.exercises.map { item ->
                    RoutineExerciseDraft(
                        draftId = nextDraftId++,
                        exercise = item.exercise,
                        targetSets = item.targetSets,
                        targetReps = item.targetReps,
                    )
                }
            }
            isLoadingFlow.value = false
        }
    }

    fun updateName(name: String) {
        nameFlow.value = name
    }

    fun updateNotes(notes: String) {
        notesFlow.value = notes
    }

    fun setPickerQuery(query: String) {
        pickerQueryFlow.value = query
    }

    fun selectPickerMuscleGroup(group: MuscleGroup?) {
        pickerMuscleGroupFlow.value = group
    }

    fun resetPickerFilters() {
        pickerQueryFlow.value = ""
        pickerMuscleGroupFlow.value = null
    }

    fun addExercise(exercise: Exercise) {
        val current = exercisesFlow.value
        exercisesFlow.value = current + RoutineExerciseDraft(
            draftId = nextDraftId++,
            exercise = exercise,
            targetSets = 3,
            targetReps = 8,
        )
    }

    fun removeExercise(draftId: Long) {
        exercisesFlow.value = exercisesFlow.value.filterNot { it.draftId == draftId }
    }

    fun adjustSets(draftId: Long, delta: Int) {
        exercisesFlow.value = exercisesFlow.value.map { draft ->
            if (draft.draftId == draftId) {
                draft.copy(targetSets = (draft.targetSets + delta).coerceIn(1, 20))
            } else {
                draft
            }
        }
    }

    fun adjustReps(draftId: Long, delta: Int) {
        exercisesFlow.value = exercisesFlow.value.map { draft ->
            if (draft.draftId == draftId) {
                draft.copy(targetReps = (draft.targetReps + delta).coerceIn(1, 100))
            } else {
                draft
            }
        }
    }

    fun moveExercise(draftId: Long, direction: Int) {
        val current = exercisesFlow.value.toMutableList()
        val index = current.indexOfFirst { it.draftId == draftId }
        if (index < 0) return
        val targetIndex = index + direction
        if (targetIndex !in current.indices) return
        val item = current.removeAt(index)
        current.add(targetIndex, item)
        exercisesFlow.value = current
    }

    fun saveRoutine() {
        if (isSavingFlow.value) return
        isSavingFlow.value = true
        val id = routineIdFlow.value
        val name = nameFlow.value
        val notes = notesFlow.value
        val inputs = exercisesFlow.value.map { draft ->
            RoutineExerciseInput(
                exerciseId = draft.exercise.id,
                targetSets = draft.targetSets,
                targetReps = draft.targetReps,
            )
        }
        viewModelScope.launch {
            try {
                strengthRepository.saveRoutine(
                    id = id,
                    name = name,
                    notes = notes,
                    exercises = inputs,
                )
                _events.send(RoutineEditorEvent.Saved)
            } finally {
                isSavingFlow.value = false
            }
        }
    }

    fun deleteRoutine() {
        val id = routineIdFlow.value
        if (id <= 0L || isSavingFlow.value) return
        isSavingFlow.value = true
        viewModelScope.launch {
            try {
                strengthRepository.deleteRoutine(id)
                _events.send(RoutineEditorEvent.Deleted)
            } finally {
                isSavingFlow.value = false
            }
        }
    }

    private data class DraftSnapshot(
        val routineId: Long,
        val isLoading: Boolean,
        val name: String,
        val notes: String,
        val exercises: List<RoutineExerciseDraft>,
    )

    private data class PickerSnapshot(
        val query: String,
        val muscleGroup: MuscleGroup?,
        val exercises: List<Exercise>,
        val isSaving: Boolean,
    )
}
