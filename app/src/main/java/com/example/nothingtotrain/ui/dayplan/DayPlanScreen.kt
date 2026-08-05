package com.example.nothingtotrain.ui.dayplan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nothingtotrain.domain.model.WorkoutStatus
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@Composable
fun DayPlanScreen(
    viewModel: DayPlanViewModel,
    onStartWorkout: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(text = "План тренировки", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = viewModel.date.format(dateHeaderFormatter),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val workout = state.workout
        if (workout != null) {
            Spacer(Modifier.height(12.dp))
            CategoryTitleField(
                categoryName = state.categoryName,
                suggestions = state.categorySuggestions,
                isEditing = state.isEditing,
                onCategoryNameChange = viewModel::updateCategoryName
            )
            Spacer(Modifier.height(16.dp))
            state.exercises.forEach { exercise ->
                PlannedExerciseCard(
                    exercise = exercise,
                    isEditing = state.isEditing,
                    onNameChange = { viewModel.updateExerciseName(exercise.key, it) },
                    onRemoveExercise = { viewModel.removeExercise(exercise.key) },
                    onAddSetGroup = { viewModel.addSetGroup(exercise.key) },
                    onCopyLastSetGroup = { viewModel.copyLastSetGroup(exercise.key) },
                    onRemoveSetGroup = { groupKey -> viewModel.removeSetGroup(exercise.key, groupKey) },
                    onUpdateSetGroup = { groupKey, sets, reps, weight ->
                        viewModel.updateSetGroup(exercise.key, groupKey, sets, reps, weight)
                    },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            if (state.isEditing) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = viewModel::addExercise, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Упражнение")
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = viewModel::savePlan,
                    enabled = state.exercises.any { it.name.isNotBlank() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Сохранить тренировку") }
            } else {
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (workout.status == WorkoutStatus.PLANNED) {
                        OutlinedButton(onClick = viewModel::startEditing, modifier = Modifier.weight(1f)) {
                            Text("Изменить")
                        }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                viewModel.startWorkout()?.let(onStartWorkout)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            when (workout.status) {
                                WorkoutStatus.PLANNED -> "Начать тренировку"
                                WorkoutStatus.IN_PROGRESS -> "Продолжить тренировку"
                                WorkoutStatus.FINISHED -> "Просмотреть"
                            }
                        )
                    }
                }
            }
        }
    }
}

private val dateHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy")
