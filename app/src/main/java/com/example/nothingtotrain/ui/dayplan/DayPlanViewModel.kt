package com.example.nothingtotrain.ui.dayplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nothingtotrain.data.repository.WorkoutRepository
import com.example.nothingtotrain.domain.model.PlannedExerciseDraft
import com.example.nothingtotrain.domain.model.PlannedSetGroupDraft
import com.example.nothingtotrain.domain.model.Workout
import com.example.nothingtotrain.domain.model.WorkoutStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SetGroupDraftUi(
    val key: Long,
    val setsCount: String,
    val reps: String,
    val weight: String
)

data class ExerciseDraftUi(
    val key: Long,
    val name: String,
    val setGroups: List<SetGroupDraftUi>
)

data class DayPlanUiState(
    val categorySuggestions: List<String> = emptyList(),
    val exerciseSuggestions: List<String> = emptyList(),
    val categoryName: String = "",
    val workout: Workout? = null,
    val exercises: List<ExerciseDraftUi> = emptyList(),
    val isEditing: Boolean = true,
    val isSaved: Boolean = false
)

class DayPlanViewModel(
    private val repository: WorkoutRepository,
    val date: LocalDate
) : ViewModel() {

    private val _uiState = MutableStateFlow(DayPlanUiState())
    val uiState: StateFlow<DayPlanUiState> = _uiState.asStateFlow()

    private var keyCounter = -1L
    private fun nextKey(): Long = keyCounter--

    init {
        viewModelScope.launch {
            repository.observeCategorySuggestions().collect { suggestions ->
                _uiState.update { it.copy(categorySuggestions = suggestions) }
            }
        }
        viewModelScope.launch {
            repository.observeExerciseSuggestions().collect { suggestions ->
                _uiState.update { it.copy(exerciseSuggestions = suggestions) }
            }
        }
        viewModelScope.launch {
            val workout = repository.getOrCreateWorkout(date)
            loadWorkout(workout)
        }
    }

    private suspend fun loadWorkout(workout: Workout) {
        val existing = repository.observePlannedExercises(workout.id).first()
        val drafts = existing.map { exercise ->
            ExerciseDraftUi(
                key = exercise.id,
                name = exercise.name,
                setGroups = exercise.setGroups.map { group ->
                    SetGroupDraftUi(
                        key = group.id,
                        setsCount = group.setsCount.toString(),
                        reps = group.reps.toString(),
                        weight = formatWeight(group.weight)
                    )
                }
            )
        }
        _uiState.update {
            it.copy(
                categoryName = workout.categoryName,
                workout = workout,
                exercises = drafts,
                isEditing = workout.status == WorkoutStatus.PLANNED && drafts.isEmpty(),
                isSaved = drafts.isNotEmpty()
            )
        }
    }

    fun updateCategoryName(name: String) {
        _uiState.update { it.copy(categoryName = name) }
    }

    fun addExercise() {
        _uiState.update { state ->
            state.copy(exercises = state.exercises + ExerciseDraftUi(nextKey(), "", listOf(newSetGroup())))
        }
    }

    fun removeExercise(key: Long) {
        _uiState.update { state -> state.copy(exercises = state.exercises.filterNot { it.key == key }) }
    }

    fun moveExercise(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val exercises = state.exercises
            if (fromIndex == toIndex || fromIndex !in exercises.indices || toIndex !in exercises.indices) {
                return@update state
            }
            val reordered = exercises.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            state.copy(exercises = reordered)
        }
    }

    fun updateExerciseName(key: Long, name: String) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.map { if (it.key == key) it.copy(name = name) else it })
        }
    }

    fun addSetGroup(exerciseKey: Long) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.map { exercise ->
                if (exercise.key != exerciseKey) exercise
                else exercise.copy(setGroups = exercise.setGroups + newSetGroup())
            })
        }
    }

    fun copyLastSetGroup(exerciseKey: Long) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.map { exercise ->
                if (exercise.key != exerciseKey) exercise
                else {
                    val last = exercise.setGroups.lastOrNull()
                    val copy = if (last != null) {
                        newSetGroup(last.setsCount, last.reps, last.weight)
                    } else {
                        newSetGroup()
                    }
                    exercise.copy(setGroups = exercise.setGroups + copy)
                }
            })
        }
    }

    fun removeSetGroup(exerciseKey: Long, groupKey: Long) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.map { exercise ->
                if (exercise.key != exerciseKey) exercise
                else exercise.copy(setGroups = exercise.setGroups.filterNot { it.key == groupKey })
            })
        }
    }

    fun updateSetGroup(exerciseKey: Long, groupKey: Long, setsCount: String?, reps: String?, weight: String?) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.map { exercise ->
                if (exercise.key != exerciseKey) exercise
                else exercise.copy(setGroups = exercise.setGroups.map { group ->
                    if (group.key != groupKey) group
                    else group.copy(
                        setsCount = setsCount ?: group.setsCount,
                        reps = reps ?: group.reps,
                        weight = weight ?: group.weight
                    )
                })
            })
        }
    }

    fun startEditing() {
        _uiState.update { it.copy(isEditing = true) }
    }

    fun savePlan() {
        val state = _uiState.value
        val workout = state.workout ?: return
        val drafts = state.exercises
            .filter { it.name.isNotBlank() }
            .map { exercise ->
                PlannedExerciseDraft(
                    name = exercise.name.trim(),
                    setGroups = exercise.setGroups.map { group ->
                        PlannedSetGroupDraft(
                            setsCount = group.setsCount.toIntOrNull() ?: 1,
                            reps = group.reps.toIntOrNull() ?: 0,
                            weight = group.weight.toDoubleOrNull() ?: 0.0
                        )
                    }
                )
            }
        viewModelScope.launch {
            repository.savePlan(workout.id, state.categoryName, drafts)
            _uiState.update { it.copy(isEditing = false, isSaved = true) }
        }
    }

    suspend fun startWorkout(): Long? {
        val workout = _uiState.value.workout ?: return null
        repository.startWorkout(workout.id)
        return workout.id
    }

    private fun newSetGroup(setsCount: String = "1", reps: String = "", weight: String = "") =
        SetGroupDraftUi(nextKey(), setsCount, reps, weight)

    private fun formatWeight(weight: Double): String =
        if (weight == weight.toLong().toDouble()) weight.toLong().toString() else weight.toString()
}
