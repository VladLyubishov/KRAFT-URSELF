package com.example.nothingtotrain.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nothingtotrain.data.repository.WorkoutRepository
import com.example.nothingtotrain.domain.model.Category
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
    val editingName: String = ""
)

class CategoriesViewModel(private val repository: WorkoutRepository) : ViewModel() {

    private val _newCategoryName = MutableStateFlow("")
    private val _editing = MutableStateFlow<Pair<Long, String>?>(null)

    val uiState: StateFlow<CategoriesUiState> = combine(
        repository.observeCategories(),
        _newCategoryName,
        _editing
    ) { categories, newName, editing ->
        CategoriesUiState(
            categories = categories,
            newCategoryName = newName,
            editingId = editing?.first,
            editingName = editing?.second.orEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    fun updateNewCategoryName(value: String) {
        _newCategoryName.value = value
    }

    fun addCategory() {
        val name = _newCategoryName.value
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(name)
            _newCategoryName.value = ""
        }
    }

    fun startEditing(category: Category) {
        _editing.value = category.id to category.name
    }

    fun updateEditingName(value: String) {
        _editing.value = _editing.value?.copy(second = value)
    }

    fun confirmRename() {
        val (id, name) = _editing.value ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.renameCategory(id, name)
            _editing.value = null
        }
    }

    fun cancelEditing() {
        _editing.value = null
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { repository.deleteCategory(id) }
    }
}
