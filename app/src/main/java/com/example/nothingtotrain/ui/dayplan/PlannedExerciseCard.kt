package com.example.nothingtotrain.ui.dayplan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PlannedExerciseCard(
    exercise: ExerciseDraftUi,
    isEditing: Boolean,
    onNameChange: (String) -> Unit,
    onRemoveExercise: () -> Unit,
    onAddSetGroup: () -> Unit,
    onCopyLastSetGroup: () -> Unit,
    onRemoveSetGroup: (Long) -> Unit,
    onUpdateSetGroup: (Long, String?, String?, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isEditing) {
                    OutlinedTextField(
                        value = exercise.name,
                        onValueChange = onNameChange,
                        label = { Text("Упражнение") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(onClick = onRemoveExercise) { Text("✕") }
                } else {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("Подходы", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                Text("Повторения", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                Text("Вес, кг", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
            }
            exercise.setGroups.forEach { group ->
                SetGroupRow(
                    group = group,
                    isEditing = isEditing,
                    onSetsCountChange = { onUpdateSetGroup(group.key, it, null, null) },
                    onRepsChange = { onUpdateSetGroup(group.key, null, it, null) },
                    onWeightChange = { onUpdateSetGroup(group.key, null, null, it) },
                    onRemove = { onRemoveSetGroup(group.key) }
                )
            }
            if (isEditing) {
                Spacer(Modifier.height(4.dp))
                Row {
                    TextButton(onClick = onAddSetGroup) { Text("+ Подход") }
                    if (exercise.setGroups.isNotEmpty()) {
                        TextButton(onClick = onCopyLastSetGroup) { Text("Копировать строку") }
                    }
                }
            }
        }
    }
}
