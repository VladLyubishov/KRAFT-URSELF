package com.example.nothingtotrain.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nothingtotrain.data.repository.WorkoutRepository
import com.example.nothingtotrain.domain.model.ExerciseStatus
import com.example.nothingtotrain.domain.model.PlannedExercise
import com.example.nothingtotrain.domain.usecase.ExerciseProgressionUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseUiItem(
    val exercise: PlannedExercise,
    val status: ExerciseStatus,
    val isCurrent: Boolean
)

data class WorkoutSessionUiState(
    val items: List<ExerciseUiItem> = emptyList(),
    val elapsedMs: Long = 0L,
    val allCompleted: Boolean = false
)

class WorkoutSessionViewModel(
    private val repository: WorkoutRepository,
    val workoutId: Long
) : ViewModel() {

    private val progression = ExerciseProgressionUseCase()

    val uiState: StateFlow<WorkoutSessionUiState> = combine(
        repository.observePlannedExercises(workoutId),
        repository.observeExerciseSessions(workoutId),
        repository.observeElapsedMs(workoutId)
    ) { exercises, sessions, elapsedMs ->
        val ordered = exercises.sortedBy { it.orderIndex }
        val sessionsByExercise = sessions.groupBy { it.plannedExerciseId }
        val currentId = progression.currentExercise(ordered.map { it.id }, sessionsByExercise)
        WorkoutSessionUiState(
            items = ordered.map { exercise ->
                ExerciseUiItem(
                    exercise = exercise,
                    status = progression.statusOf(sessionsByExercise[exercise.id].orEmpty()),
                    isCurrent = exercise.id == currentId
                )
            },
            elapsedMs = elapsedMs,
            allCompleted = currentId == null && ordered.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkoutSessionUiState())

    fun beginExercise(plannedExerciseId: Long) {
        viewModelScope.launch { repository.beginExercise(plannedExerciseId) }
    }

    fun finishExercise(plannedExerciseId: Long) {
        viewModelScope.launch { repository.finishExercise(workoutId, plannedExerciseId) }
    }

    fun redoExercise(plannedExerciseId: Long) {
        viewModelScope.launch { repository.redoExercise(workoutId, plannedExerciseId) }
    }
}
