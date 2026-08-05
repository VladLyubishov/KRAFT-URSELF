package com.example.nothingtotrain.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nothingtotrain.data.repository.WorkoutRepository
import com.example.nothingtotrain.domain.model.ExerciseCatalogItem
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
    val editingName: String = ""
)

class ExercisesViewModel(private val repository: WorkoutRepository) : ViewModel() {

    private val _newExerciseName = MutableStateFlow("")
    private val _editing = MutableStateFlow<Pair<Long, String>?>(null)

    val uiState: StateFlow<ExercisesUiState> = combine(
        repository.observeExerciseCatalog(),
        _newExerciseName,
        _editing
    ) { exercises, newName, editing ->
        ExercisesUiState(
            exercises = exercises,
            newExerciseName = newName,
            editingId = editing?.first,
            editingName = editing?.second.orEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    fun updateNewExerciseName(value: String) {
        _newExerciseName.value = value
    }

    fun addExercise() {
        val name = _newExerciseName.value
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addExerciseCatalogItem(name)
            _newExerciseName.value = ""
        }
    }

    fun startEditing(exercise: ExerciseCatalogItem) {
        _editing.value = exercise.id to exercise.name
    }

    fun updateEditingName(value: String) {
        _editing.value = _editing.value?.copy(second = value)
    }

    fun confirmRename() {
        val (id, name) = _editing.value ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.renameExerciseCatalogItem(id, name)
            _editing.value = null
        }
    }

    fun cancelEditing() {
        _editing.value = null
    }

    fun deleteExercise(id: Long) {
        viewModelScope.launch { repository.deleteExerciseCatalogItem(id) }
    }
}
