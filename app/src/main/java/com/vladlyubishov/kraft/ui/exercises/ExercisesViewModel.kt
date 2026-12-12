package com.vladlyubishov.kraft.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vladlyubishov.kraft.data.repository.WorkoutRepository
import com.vladlyubishov.kraft.domain.model.ExerciseCatalogItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExercisesUiState(
    val exercises: List<ExerciseCatalogItem> = emptyList(),
    val newExerciseName: String = "",
    val editingId: Long? = null,
    val editingName: String = "",
    val errorMessage: String? = null
)

class ExercisesViewModel(private val repository: WorkoutRepository) : ViewModel() {

    private val _newExerciseName = MutableStateFlow("")
    private val _editing = MutableStateFlow<Pair<Long, String>?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ExercisesUiState> = combine(
        repository.observeExerciseCatalog(),
        _newExerciseName,
        _editing,
        _errorMessage
    ) { exercises, newName, editing, error ->
        ExercisesUiState(
            exercises = exercises,
            newExerciseName = newName,
            editingId = editing?.first,
            editingName = editing?.second.orEmpty(),
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    fun updateNewExerciseName(value: String) {
        _errorMessage.value = null
        _newExerciseName.value = value
    }

    fun addExercise() {
        val name = _newExerciseName.value.trim()
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                if (repository.addExerciseCatalogItem(name)) {
                    _newExerciseName.value = ""
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Такое упражнение уже есть."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Не удалось добавить упражнение."
            }
        }
    }

    fun startEditing(exercise: ExerciseCatalogItem) {
        _errorMessage.value = null
        _editing.value = exercise.id to exercise.name
    }

    fun updateEditingName(value: String) {
        _errorMessage.value = null
        _editing.value = _editing.value?.copy(second = value)
    }

    fun confirmRename() {
        val (id, name) = _editing.value ?: return
        if (name.isBlank()) {
            _errorMessage.value = "Имя упражнения не может быть пустым."
            return
        }
        viewModelScope.launch {
            try {
                if (repository.renameExerciseCatalogItem(id, name)) {
                    _editing.value = null
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Имя пустое или уже занято другим упражнением."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Не удалось переименовать упражнение."
            }
        }
    }

    fun cancelEditing() {
        _editing.value = null
        _errorMessage.value = null
    }

    fun deleteExercise(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteExerciseCatalogItem(id)
                _errorMessage.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Не удалось удалить упражнение."
            }
        }
    }
}
