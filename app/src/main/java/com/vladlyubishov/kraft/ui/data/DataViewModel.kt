package com.vladlyubishov.kraft.ui.data

import androidx.lifecycle.ViewModel
import com.vladlyubishov.kraft.data.repository.WorkoutRepository
import com.vladlyubishov.kraft.domain.model.ImportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

data class DataUiState(
    val isBusy: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

class DataViewModel(private val repository: WorkoutRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DataUiState())
    val uiState: StateFlow<DataUiState> = _uiState.asStateFlow()

    suspend fun buildExportJson(): String? {
        if (_uiState.value.isBusy) return null
        _uiState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
        return try {
            withContext(Dispatchers.IO) { repository.exportData() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Не удалось подготовить экспорт.") }
            null
        } finally {
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    suspend fun importJson(json: String): Boolean {
        if (_uiState.value.isBusy) return false
        _uiState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
        return try {
            val result = withContext(Dispatchers.IO) { repository.importData(json) }
            when (result) {
                ImportResult.SUCCESS -> {
                    _uiState.update {
                        it.copy(isBusy = false, message = "Данные импортированы.")
                    }
                    true
                }
                ImportResult.INVALID -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Файл повреждён или имеет неподдерживаемый формат."
                        )
                    }
                    false
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(isBusy = false, errorMessage = "Не удалось импортировать данные.")
            }
            false
        }
    }

    fun onFileWriteResult(success: Boolean) {
        _uiState.update {
            it.copy(
                message = if (success) "Файл экспортирован." else null,
                errorMessage = if (success) null else "Не удалось записать файл."
            )
        }
    }

    fun onFileReadError() {
        _uiState.update { it.copy(errorMessage = "Не удалось прочитать файл.") }
    }

    fun clearMessages() {
        _uiState.update { it.copy(message = null, errorMessage = null) }
    }
}
