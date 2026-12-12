package com.vladlyubishov.kraft.ui.dayplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vladlyubishov.kraft.data.repository.WorkoutRepository
import com.vladlyubishov.kraft.domain.model.PlannedExerciseDraft
import com.vladlyubishov.kraft.domain.model.PlannedSetGroupDraft
import com.vladlyubishov.kraft.domain.model.SavePlanResult
import com.vladlyubishov.kraft.domain.model.StartWorkoutResult
import com.vladlyubishov.kraft.domain.model.Workout
import com.vladlyubishov.kraft.domain.model.WorkoutStatus
import com.vladlyubishov.kraft.domain.usecase.WorkoutPlanValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

class DayPlanViewModel(
    private val repository: WorkoutRepository,
    val date: LocalDate
) : ViewModel() {

    private val _uiState = MutableStateFlow(DayPlanUiState())
    val uiState: StateFlow<DayPlanUiState> = _uiState.asStateFlow()

    private var workoutStatusJob: Job? = null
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
            try {
                val workout = repository.getWorkout(date)
                if (workout == null) {
                    // No row is created until the user actually saves a plan. This keeps
                    // merely opening a day from polluting the workout history.
                    _uiState.update {
                        it.copy(isEditing = true, workout = null, isLoading = false)
                    }
                } else {
                    loadWorkout(workout)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Не удалось загрузить тренировку."
                    )
                }
            }
        }
    }

    private suspend fun loadWorkout(workout: Workout) {
        val existing = try {
            repository.observePlannedExercises(workout.id).first()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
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
                isLoading = false,
                isEditing = workout.status == WorkoutStatus.PLANNED && drafts.isEmpty()
            )
        }
        observeWorkoutStatus(workout.id)
    }

    private fun observeWorkoutStatus(workoutId: Long) {
        workoutStatusJob?.cancel()
        workoutStatusJob = viewModelScope.launch {
            repository.observeWorkout(workoutId).collect { workout ->
                if (workout == null) return@collect
                _uiState.update { state ->
                    // Once the workout is started, the plan is read-only. This closes the
                    // window where a stale snapshot allowed editing a finished workout.
                    val canEdit = workout.status == WorkoutStatus.PLANNED
                    state.copy(
                        workout = workout,
                        isEditing = if (canEdit) state.isEditing else false
                    )
                }
            }
        }
    }

    fun updateCategoryName(name: String) {
        _uiState.update { it.copy(categoryName = name, errorMessage = null) }
    }

    fun addExercise() {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises + ExerciseDraftUi(nextKey(), "", listOf(newSetGroup())),
                errorMessage = null
            )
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
            state.copy(
                exercises = state.exercises.map { if (it.key == key) it.copy(name = name) else it },
                errorMessage = null
            )
        }
    }

    fun addSetGroup(exerciseKey: Long) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { exercise ->
                    if (exercise.key != exerciseKey) exercise
                    else exercise.copy(setGroups = exercise.setGroups + newSetGroup())
                }
            )
        }
    }

    fun copyLastSetGroup(exerciseKey: Long) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { exercise ->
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
                }
            )
        }
    }

    fun removeSetGroup(exerciseKey: Long, groupKey: Long) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { exercise ->
                    if (exercise.key != exerciseKey) exercise
                    else exercise.copy(setGroups = exercise.setGroups.filterNot { it.key == groupKey })
                }
            )
        }
    }

    fun updateSetGroup(exerciseKey: Long, groupKey: Long, setsCount: String?, reps: String?, weight: String?) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { exercise ->
                    if (exercise.key != exerciseKey) exercise
                    else exercise.copy(setGroups = exercise.setGroups.map { group ->
                        if (group.key != groupKey) group
                        else group.copy(
                            setsCount = setsCount ?: group.setsCount,
                            reps = reps ?: group.reps,
                            weight = weight ?: group.weight
                        )
                    })
                },
                errorMessage = null
            )
        }
    }

    fun startEditing() {
        val workout = _uiState.value.workout ?: return
        if (workout.status != WorkoutStatus.PLANNED) {
            _uiState.update { it.copy(errorMessage = "Тренировка уже начата — план изменять нельзя.") }
            return
        }
        _uiState.update { it.copy(isEditing = true, errorMessage = null) }
    }

    fun savePlan() {
        if (_uiState.value.isBusy || _uiState.value.isLoading) return
        val state = _uiState.value
        val namedExercises = state.exercises.filter { it.name.isNotBlank() }
        if (namedExercises.isEmpty()) {
            showError("Добавьте хотя бы одно упражнение.")
            return
        }

        val drafts = mutableListOf<PlannedExerciseDraft>()
        for (exercise in namedExercises) {
            val groups = mutableListOf<PlannedSetGroupDraft>()
            for (group in exercise.setGroups) {
                val sets = WorkoutPlanValidator.parseInt(group.setsCount)
                if (sets == null) {
                    showError("Подходы: укажите целое число.")
                    return
                }
                val reps = WorkoutPlanValidator.parseInt(group.reps)
                if (reps == null) {
                    showError("Повторения: укажите целое число.")
                    return
                }
                val weight = WorkoutPlanValidator.parseWeight(group.weight)
                if (weight == null) {
                    showError("Вес: укажите число (0 — если без отягощения).")
                    return
                }
                groups += PlannedSetGroupDraft(setsCount = sets, reps = reps, weight = weight)
            }
            drafts += PlannedExerciseDraft(name = exercise.name.trim(), setGroups = groups)
        }

        val validationError = WorkoutPlanValidator.validate(state.categoryName, drafts)
        if (validationError != null) {
            showError(validationError.message())
            return
        }

        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                // The row is created only now, on the first actual save.
                val workout = repository.getOrCreateWorkout(date)
                when (val result = repository.savePlan(workout.id, state.categoryName, drafts)) {
                    SavePlanResult.SUCCESS -> {
                        _uiState.update {
                            it.copy(
                                categoryName = state.categoryName.trim(),
                                workout = workout,
                                isEditing = false,
                                isBusy = false
                            )
                        }
                        observeWorkoutStatus(workout.id)
                    }
                    SavePlanResult.LOCKED -> {
                        _uiState.update {
                            it.copy(
                                workout = workout,
                                isEditing = false,
                                isBusy = false,
                                errorMessage = "Тренировка уже начата — план изменять нельзя."
                            )
                        }
                        observeWorkoutStatus(workout.id)
                    }
                    SavePlanResult.INVALID -> {
                        _uiState.update {
                            it.copy(isBusy = false, errorMessage = "Проверьте данные плана.")
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = "Не удалось сохранить тренировку.")
                }
            }
        }
    }

    suspend fun startWorkout(): Long? {
        if (_uiState.value.isBusy || _uiState.value.isLoading) return null
        val workout = _uiState.value.workout ?: return null
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        return try {
            when (repository.startWorkout(workout.id)) {
                StartWorkoutResult.STARTED -> workout.id
                StartWorkoutResult.FINISHED -> {
                    _uiState.update {
                        it.copy(errorMessage = "Завершённую тренировку нельзя начать заново.")
                    }
                    null
                }
                StartWorkoutResult.ANOTHER_ACTIVE -> {
                    _uiState.update {
                        it.copy(
                            errorMessage = "Сначала завершите текущую тренировку."
                        )
                    }
                    null
                }
                StartWorkoutResult.NOT_FOUND -> {
                    _uiState.update {
                        it.copy(errorMessage = "Тренировка не найдена.")
                    }
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Не удалось начать тренировку.") }
            null
        } finally {
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun WorkoutPlanValidator.Error.message(): String = when (this) {
        WorkoutPlanValidator.Error.EMPTY_CATEGORY -> "Укажите название тренировки."
        WorkoutPlanValidator.Error.NO_EXERCISES -> "Добавьте хотя бы одно упражнение."
        WorkoutPlanValidator.Error.EMPTY_EXERCISE_NAME -> "У одного из упражнений нет названия."
        WorkoutPlanValidator.Error.EMPTY_SET_GROUPS -> "У каждого упражнения должен быть хотя бы один подход."
        WorkoutPlanValidator.Error.INVALID_SETS_COUNT -> "Подходы: целое число от 1 до 999."
        WorkoutPlanValidator.Error.INVALID_REPS -> "Повторения: целое число от 1 до 99 999."
        WorkoutPlanValidator.Error.INVALID_WEIGHT -> "Вес: число от 0 до 10 000."
    }

    private fun newSetGroup(setsCount: String = "1", reps: String = "", weight: String = "") =
        SetGroupDraftUi(nextKey(), setsCount, reps, weight)

    private fun formatWeight(weight: Double): String =
        if (weight == weight.toLong().toDouble()) weight.toLong().toString() else weight.toString()
}
