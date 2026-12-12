package com.vladlyubishov.kraft.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vladlyubishov.kraft.data.repository.WorkoutRepository
import com.vladlyubishov.kraft.domain.model.Category
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val categories: List<Category> = emptyList(),
    val newCategoryName: String = "",
    val editingId: Long? = null,
    val editingName: String = "",
    val errorMessage: String? = null
)

class CategoriesViewModel(private val repository: WorkoutRepository) : ViewModel() {

    private val _newCategoryName = MutableStateFlow("")
    private val _editing = MutableStateFlow<Pair<Long, String>?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CategoriesUiState> = combine(
        repository.observeCategories(),
        _newCategoryName,
        _editing,
        _errorMessage
    ) { categories, newName, editing, error ->
        CategoriesUiState(
            categories = categories,
            newCategoryName = newName,
            editingId = editing?.first,
            editingName = editing?.second.orEmpty(),
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    fun updateNewCategoryName(value: String) {
        _errorMessage.value = null
        _newCategoryName.value = value
    }

    fun addCategory() {
        val name = _newCategoryName.value.trim()
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                if (repository.addCategory(name)) {
                    _newCategoryName.value = ""
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Такая категория уже есть."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Не удалось добавить категорию."
            }
        }
    }

    fun startEditing(category: Category) {
        _errorMessage.value = null
        _editing.value = category.id to category.name
    }

    fun updateEditingName(value: String) {
        _errorMessage.value = null
        _editing.value = _editing.value?.copy(second = value)
    }

    fun confirmRename() {
        val (id, name) = _editing.value ?: return
        if (name.isBlank()) {
            _errorMessage.value = "Имя категории не может быть пустым."
            return
        }
        viewModelScope.launch {
            try {
                if (repository.renameCategory(id, name)) {
                    _editing.value = null
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Имя пустое или уже занято другой категорией."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Не удалось переименовать категорию."
            }
        }
    }

    fun cancelEditing() {
        _editing.value = null
        _errorMessage.value = null
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteCategory(id)
                _errorMessage.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Не удалось удалить категорию."
            }
        }
    }
}
