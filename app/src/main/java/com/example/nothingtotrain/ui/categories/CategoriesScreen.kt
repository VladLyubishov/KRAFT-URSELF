package com.example.nothingtotrain.ui.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nothingtotrain.domain.model.Category
import com.example.nothingtotrain.ui.components.TechCard
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.BorderSubtle
import com.example.nothingtotrain.ui.theme.RedDanger
import com.example.nothingtotrain.ui.theme.TextSecondary

@Composable
fun CategoriesScreen(viewModel: CategoriesViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Category?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "КАТЕГОРИИ",
            style = MaterialTheme.typography.headlineSmall,
            color = AmberPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.newCategoryName,
                onValueChange = viewModel::updateNewCategoryName,
                placeholder = { Text("Новая категория") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberPrimary,
                    unfocusedBorderColor = BorderSubtle,
                    cursorColor = AmberPrimary
                )
            )
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = viewModel::addCategory, enabled = state.newCategoryName.isNotBlank()) {
                Text("+ Добавить", color = AmberPrimary)
            }
        }
        Spacer(Modifier.height(8.dp))
        state.errorMessage?.let { message ->
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = RedDanger)
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(8.dp))

        if (state.categories.isEmpty()) {
            Text(
                text = "Пока нет ни одной категории",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.categories, key = { it.id }) { category ->
                    CategoryRow(
                        category = category,
                        isEditing = state.editingId == category.id,
                        editingName = state.editingName,
                        onEditingNameChange = viewModel::updateEditingName,
                        onStartEdit = { viewModel.startEditing(category) },
                        onConfirmEdit = viewModel::confirmRename,
                        onCancelEdit = viewModel::cancelEditing,
                        onDeleteRequest = { pendingDelete = category }
                    )
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить категорию?") },
            text = {
                Text(
                    "Категория «${toDelete.name}» будет удалена. " +
                        "У запланированных и активных тренировок название очистится; " +
                        "завершённые тренировки сохранят его в истории."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(toDelete.id)
                    pendingDelete = null
                }) {
                    Text("Удалить", color = RedDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    isEditing: Boolean,
    editingName: String,
    onEditingNameChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onConfirmEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    TechCard(modifier = Modifier.fillMaxWidth(), cutCorner = 10.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEditing) {
                OutlinedTextField(
                    value = editingName,
                    onValueChange = onEditingNameChange,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = BorderSubtle,
                        cursorColor = AmberPrimary
                    )
                )
                IconButton(onClick = onConfirmEdit) { Text("✓", color = AmberPrimary) }
                IconButton(
                    onClick = onCancelEdit,
                    modifier = Modifier.semantics { contentDescription = "Отменить переименование" }
                ) { Text("✕") }
            } else {
                Text(
                    text = category.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onStartEdit,
                    modifier = Modifier.semantics { contentDescription = "Переименовать" }
                ) { Text("✎") }
                IconButton(
                    onClick = onDeleteRequest,
                    modifier = Modifier.semantics { contentDescription = "Удалить" }
                ) {
                    Text("✕", color = RedDanger)
                }
            }
        }
    }
}
