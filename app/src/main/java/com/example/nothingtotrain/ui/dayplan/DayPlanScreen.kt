package com.example.nothingtotrain.ui.dayplan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nothingtotrain.domain.model.WorkoutStatus
import com.example.nothingtotrain.ui.components.TechOutlineButton
import com.example.nothingtotrain.ui.components.TechPrimaryButton
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.CyanAccent
import com.example.nothingtotrain.ui.theme.RedDanger
import com.example.nothingtotrain.util.DateFormatters
import kotlinx.coroutines.launch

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
            .imePadding()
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
            text = DateFormatters.fullDate(viewModel.date).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = CyanAccent
        )

        if (state.isLoading) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Загрузка плана...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }

        val workout = state.workout
        Spacer(Modifier.height(16.dp))
        CategoryTitleField(
            categoryName = state.categoryName,
            suggestions = state.categorySuggestions,
            isEditing = state.isEditing,
            onCategoryNameChange = viewModel::updateCategoryName
        )
        Spacer(Modifier.height(12.dp))

        state.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = RedDanger
            )
            Spacer(Modifier.height(8.dp))
        }

        val itemHeights = remember { mutableStateMapOf<Long, Int>() }
        var draggedKey by remember { mutableStateOf<Long?>(null) }
        var dragOffsetY by remember { mutableFloatStateOf(0f) }

        state.exercises.forEachIndexed { index, exercise ->
            // Keyed on exercise.key so Compose moves this composition (and its live drag
            // gesture / pointerInput coroutine) to the new slot on reorder, instead of
            // recreating it in place — without this, a mid-drag swap would restart the
            // gesture detector and drop the user's finger, requiring a second drag to continue.
            key(exercise.key) {
                val isDragging = draggedKey == exercise.key
                val reorderActions = buildList {
                    if (index > 0) {
                        add(CustomAccessibilityAction("Переместить выше") {
                            viewModel.moveExercise(index, index - 1)
                            true
                        })
                    }
                    if (index < state.exercises.lastIndex) {
                        add(CustomAccessibilityAction("Переместить ниже") {
                            viewModel.moveExercise(index, index + 1)
                            true
                        })
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) dragOffsetY else 0f }
                        .onGloballyPositioned { coordinates ->
                            itemHeights[exercise.key] = coordinates.size.height
                        }
                ) {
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
                        dragHandleModifier = Modifier
                            .semantics {
                                contentDescription = "Перетащите, чтобы изменить порядок"
                                customActions = reorderActions
                            }
                            .pointerInput(exercise.key) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggedKey = exercise.key
                                        dragOffsetY = 0f
                                    },
                                    onDragEnd = {
                                        draggedKey = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggedKey = null
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val currentExercises = viewModel.uiState.value.exercises
                                        val currentIndex = currentExercises.indexOfFirst { it.key == exercise.key }
                                        if (currentIndex == -1) return@detectDragGestures
                                        if (dragOffsetY > 0f) {
                                            val nextExercise = currentExercises.getOrNull(currentIndex + 1)
                                            val nextHeight = nextExercise?.let { itemHeights[it.key] }
                                            if (nextExercise != null && nextHeight != null && dragOffsetY > nextHeight / 2f) {
                                                viewModel.moveExercise(currentIndex, currentIndex + 1)
                                                dragOffsetY -= nextHeight
                                            }
                                        } else {
                                            val prevExercise = currentExercises.getOrNull(currentIndex - 1)
                                            val prevHeight = prevExercise?.let { itemHeights[it.key] }
                                            if (prevExercise != null && prevHeight != null && -dragOffsetY > prevHeight / 2f) {
                                                viewModel.moveExercise(currentIndex, currentIndex - 1)
                                                dragOffsetY += prevHeight
                                            }
                                        }
                                    }
                                )
                            },
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
        }

        if (state.isEditing) {
            Spacer(Modifier.height(8.dp))
            TechOutlineButton(
                text = "+ Упражнение",
                onClick = viewModel::addExercise,
                enabled = !state.isBusy
            )
            Spacer(Modifier.height(12.dp))
            TechPrimaryButton(
                text = if (state.isBusy) "Сохранение..." else "Сохранить тренировку",
                onClick = viewModel::savePlan,
                enabled = !state.isBusy && state.exercises.any { it.name.isNotBlank() }
            )
        } else if (workout != null) {
            Spacer(Modifier.height(16.dp))
            TechPrimaryButton(
                text = when (workout.status) {
                    WorkoutStatus.PLANNED -> "Начать тренировку"
                    WorkoutStatus.IN_PROGRESS -> "Продолжить тренировку"
                    WorkoutStatus.FINISHED -> "Просмотреть"
                },
                enabled = !state.isBusy,
                onClick = {
                    if (workout.status == WorkoutStatus.FINISHED) {
                        onStartWorkout(workout.id)
                    } else {
                        scope.launch {
                            viewModel.startWorkout()?.let(onStartWorkout)
                        }
                    }
                }
            )
            if (workout.status == WorkoutStatus.PLANNED) {
                Spacer(Modifier.height(8.dp))
                TechOutlineButton(
                    text = "Изменить",
                    onClick = viewModel::startEditing,
                    enabled = !state.isBusy
                )
            }
        }
    }
}
