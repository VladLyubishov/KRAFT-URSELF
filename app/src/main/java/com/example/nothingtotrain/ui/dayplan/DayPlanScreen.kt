package com.example.nothingtotrain.ui.dayplan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nothingtotrain.domain.model.WorkoutStatus
import com.example.nothingtotrain.ui.components.TechOutlineButton
import com.example.nothingtotrain.ui.components.TechPrimaryButton
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.CyanAccent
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
        Text(
            text = "ПЛАН ТРЕНИРОВКИ",
            style = MaterialTheme.typography.headlineSmall,
            color = AmberPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = viewModel.date.format(dateHeaderFormatter).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = CyanAccent
        )

        val workout = state.workout
        if (workout != null) {
            Spacer(Modifier.height(16.dp))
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
                    nameSuggestions = state.exerciseSuggestions,
                    onNameChange = { viewModel.updateExerciseName(exercise.key, it) },
                    onRemoveExercise = { viewModel.removeExercise(exercise.key) },
                    onAddSetGroup = { viewModel.addSetGroup(exercise.key) },
                    onCopyLastSetGroup = { viewModel.copyLastSetGroup(exercise.key) },
                    onRemoveSetGroup = { groupKey -> viewModel.removeSetGroup(exercise.key, groupKey) },
                    onUpdateSetGroup = { groupKey, sets, reps, weight ->
                        viewModel.updateSetGroup(exercise.key, groupKey, sets, reps, weight)
                    },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            if (state.isEditing) {
                Spacer(Modifier.height(8.dp))
                TechOutlineButton(text = "+ Упражнение", onClick = viewModel::addExercise)
                Spacer(Modifier.height(12.dp))
                TechPrimaryButton(
                    text = "Сохранить тренировку",
                    onClick = viewModel::savePlan,
                    enabled = state.exercises.any { it.name.isNotBlank() }
                )
            } else {
                Spacer(Modifier.height(16.dp))
                TechPrimaryButton(
                    text = when (workout.status) {
                        WorkoutStatus.PLANNED -> "Начать тренировку"
                        WorkoutStatus.IN_PROGRESS -> "Продолжить тренировку"
                        WorkoutStatus.FINISHED -> "Просмотреть"
                    },
                    onClick = {
                        scope.launch {
                            viewModel.startWorkout()?.let(onStartWorkout)
                        }
                    }
                )
                if (workout.status == WorkoutStatus.PLANNED) {
                    Spacer(Modifier.height(8.dp))
                    TechOutlineButton(text = "Изменить", onClick = viewModel::startEditing)
                }
            }
        }
    }
}

private val dateHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy")
