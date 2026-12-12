package com.vladlyubishov.kraft.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vladlyubishov.kraft.data.repository.WorkoutRepository
import com.vladlyubishov.kraft.domain.model.ExerciseStatus
import com.vladlyubishov.kraft.domain.model.PlannedExercise
import com.vladlyubishov.kraft.domain.model.WorkoutStatus
import com.vladlyubishov.kraft.domain.usecase.ExerciseProgressionUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

data class ExerciseUiItem(
    val exercise: PlannedExercise,
    val status: ExerciseStatus,
    val isCurrent: Boolean
)

data class WorkoutSessionUiState(
    val items: List<ExerciseUiItem> = emptyList(),
    val elapsedMs: Long = 0L,
    /** Wall-clock timestamp of the latest tick, used for the per-exercise stopwatch. */
    val nowMs: Long = 0L,
    val allCompleted: Boolean = false,
    val workoutStatus: WorkoutStatus? = null,
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

private data class ActionUiState(
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

class WorkoutSessionViewModel(
    private val repository: WorkoutRepository,
    val workoutId: Long
) : ViewModel() {

    private val progression = ExerciseProgressionUseCase()
    private val actionState = MutableStateFlow(ActionUiState())
    private val actionMutex = Mutex()

    val uiState: StateFlow<WorkoutSessionUiState> = combine(
        repository.observePlannedExercises(workoutId),
        repository.observeExerciseSessions(workoutId),
        repository.observeElapsedMs(workoutId),
        repository.observeWorkout(workoutId)
    ) { exercises, sessions, elapsedMs, workout ->
        val ordered = exercises.sortedBy { it.orderIndex }
        val sessionsByExercise = sessions.groupBy { it.plannedExerciseId }
        val currentId = progression.currentExercise(ordered.map { it.id }, sessionsByExercise)
        WorkoutSessionUiState(
            nowMs = System.currentTimeMillis(),
            items = ordered.map { exercise ->
                ExerciseUiItem(
                    exercise = exercise,
                    status = progression.statusOf(sessionsByExercise[exercise.id].orEmpty()),
                    isCurrent = exercise.id == currentId
                )
            },
            elapsedMs = elapsedMs,
            allCompleted = currentId == null && ordered.isNotEmpty(),
            workoutStatus = workout?.status
        )
    }.combine(actionState) { state, action ->
        state.copy(isBusy = action.isBusy, errorMessage = action.errorMessage)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkoutSessionUiState())

    fun beginExercise(plannedExerciseId: Long) {
        if (uiState.value.workoutStatus != WorkoutStatus.IN_PROGRESS) return
        launchAction("Не удалось начать упражнение.") {
            repository.beginExercise(plannedExerciseId)
            null
        }
    }

    fun finishExercise(plannedExerciseId: Long) {
        if (uiState.value.workoutStatus != WorkoutStatus.IN_PROGRESS) return
        launchAction("Не удалось завершить упражнение.") {
            repository.finishExercise(workoutId, plannedExerciseId)
            null
        }
    }

    fun redoExercise(plannedExerciseId: Long) {
        val status = uiState.value.workoutStatus
        if (status == null || status == WorkoutStatus.PLANNED) return
        launchAction("Не удалось повторить упражнение.") {
            if (repository.redoExercise(workoutId, plannedExerciseId)) {
                null
            } else {
                "Сначала завершите текущую тренировку."
            }
        }
    }

    fun finishWorkout() {
        if (uiState.value.workoutStatus != WorkoutStatus.IN_PROGRESS) return
        launchAction("Не удалось завершить тренировку.") {
            repository.finishWorkout(workoutId)
            null
        }
    }

    private fun launchAction(errorMessage: String, block: suspend () -> String?) {
        // Serializes actions so a double tap cannot start two DB transitions at once.
        if (!actionMutex.tryLock()) return
        actionState.value = ActionUiState(isBusy = true)
        viewModelScope.launch {
            try {
                val specificError = block()
                actionState.value = ActionUiState(errorMessage = specificError)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                actionState.value = ActionUiState(errorMessage = errorMessage)
            } finally {
                actionMutex.unlock()
            }
        }
    }
}
