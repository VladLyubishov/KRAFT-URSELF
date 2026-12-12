package com.example.nothingtotrain.ui.dayplan

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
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
import com.example.nothingtotrain.ui.components.TechCard
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.BorderSubtle
import com.example.nothingtotrain.ui.theme.TextSecondary

private const val MAX_SUGGESTIONS = 20

@Composable
fun PlannedExerciseCard(
    exercise: ExerciseDraftUi,
    isEditing: Boolean,
    nameSuggestions: List<String>,
    onNameChange: (String) -> Unit,
    onRemoveExercise: () -> Unit,
    onAddSetGroup: () -> Unit,
    onCopyLastSetGroup: () -> Unit,
    onRemoveSetGroup: (Long) -> Unit,
    onUpdateSetGroup: (Long, String?, String?, String?) -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier
) {
    TechCard(modifier = modifier.fillMaxWidth(), cutCorner = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isEditing) {
                ExerciseNameField(
                    name = exercise.name,
                    suggestions = nameSuggestions,
                    onNameChange = onNameChange,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRemoveExercise,
                    modifier = Modifier.semantics { contentDescription = "Удалить упражнение" }
                ) { Text("✕") }
            } else {
                Text(
                    text = exercise.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(
                "ПОДХОДЫ",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                "ПОВТОРЕНИЯ",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                "ВЕС, КГ",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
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
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onAddSetGroup) { Text("+ Подход", color = AmberPrimary) }
                if (exercise.setGroups.isNotEmpty()) {
                    TextButton(onClick = onCopyLastSetGroup) { Text("Копировать строку", color = AmberPrimary) }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "☰",
                    color = TextSecondary,
                    modifier = dragHandleModifier.padding(start = 8.dp, end = 4.dp)
                )
            }
        }
    }
}

/** Editable exercise-name field with a live-filtered dropdown of catalog suggestions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseNameField(
    name: String,
    suggestions: List<String>,
    onNameChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(name, suggestions) {
        val matches = if (name.isBlank()) {
            suggestions
        } else {
            suggestions.filter { it.contains(name, ignoreCase = true) }
        }
        matches.take(MAX_SUGGESTIONS)
    }
    val showMenu = expanded && filtered.isNotEmpty()

    ExposedDropdownMenuBox(
        expanded = showMenu,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                onNameChange(it)
                expanded = true
            },
            label = { Text("Упражнение") },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AmberPrimary,
                unfocusedBorderColor = BorderSubtle,
                cursorColor = AmberPrimary
            )
        )
        ExposedDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { expanded = false }
        ) {
            filtered.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion) },
                    onClick = {
                        onNameChange(suggestion)
                        expanded = false
                    }
                )
            }
        }
    }
}
