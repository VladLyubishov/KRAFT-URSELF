package com.vladlyubishov.kraft.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vladlyubishov.kraft.domain.model.WorkoutStatus
import com.vladlyubishov.kraft.domain.usecase.WorkoutTimeFormatter
import com.vladlyubishov.kraft.service.WorkoutTimerService
import com.vladlyubishov.kraft.ui.components.TechOutlineButton
import com.vladlyubishov.kraft.ui.theme.AmberPrimary
import com.vladlyubishov.kraft.ui.theme.GreenSuccess
import com.vladlyubishov.kraft.ui.theme.RedDanger

@Composable
fun WorkoutSessionScreen(viewModel: WorkoutSessionViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedForRedo by remember { mutableStateOf<Long?>(null) }
    var pendingRedoId by remember { mutableStateOf<Long?>(null) }
    var showFinishConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Start the foreground timer only while this workout is running. A finished workout
    // must not stop a timer that belongs to a different active workout; the service stops
    // itself when its own observed workout becomes FINISHED.
    LaunchedEffect(state.workoutStatus) {
        if (state.workoutStatus == WorkoutStatus.IN_PROGRESS) {
            WorkoutTimerService.start(context, viewModel.workoutId)
        }
    }

    val isFinished = state.allCompleted || state.workoutStatus == WorkoutStatus.FINISHED
    val canOperate = state.workoutStatus == WorkoutStatus.IN_PROGRESS && !state.isBusy
    val canRedo = (state.workoutStatus == WorkoutStatus.IN_PROGRESS ||
        state.workoutStatus == WorkoutStatus.FINISHED) && !state.isBusy

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "ТРЕНИРОВКА",
            style = MaterialTheme.typography.headlineSmall,
            color = AmberPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            WorkoutTimeFormatter.format(state.elapsedMs),
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(Modifier.height(16.dp))
        if (isFinished) {
            Text(
                text = "ТРЕНИРОВКА ЗАВЕРШЕНА!",
                style = MaterialTheme.typography.titleMedium,
                color = GreenSuccess
            )
            Spacer(Modifier.height(8.dp))
        }
        state.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = RedDanger
            )
            Spacer(Modifier.height(8.dp))
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.items, key = { it.exercise.id }) { item ->
                ExerciseListItem(
                    item = item,
                    nowMs = state.nowMs,
                    isSelectedForRedo = selectedForRedo == item.exercise.id,
                    canBegin = canOperate && item.isCurrent,
                    canFinish = canOperate,
                    canRedo = canRedo,
                    onClick = {
                        selectedForRedo = if (selectedForRedo == item.exercise.id) null else item.exercise.id
                    },
                    onBegin = { viewModel.beginExercise(item.exercise.id) },
                    onFinish = { viewModel.finishExercise(item.exercise.id) },
                    onRedo = { pendingRedoId = item.exercise.id }
                )
            }
            if (state.workoutStatus == WorkoutStatus.IN_PROGRESS && !state.allCompleted) {
                item {
                    Spacer(Modifier.height(8.dp))
                    TechOutlineButton(
                        text = "Завершить тренировку досрочно",
                        onClick = { showFinishConfirm = true },
                        enabled = !state.isBusy,
                        borderColor = RedDanger,
                        contentColor = RedDanger
                    )
                }
            }
        }
    }

    val redoId = pendingRedoId
    if (redoId != null) {
        AlertDialog(
            onDismissRequest = { pendingRedoId = null },
            title = { Text("Повторить упражнение?") },
            text = {
                Text(
                    "Прошлая попытка будет аннулирована, упражнение начнётся заново. " +
                        "Общее время тренировки не сбросится."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRedoId = null
                    selectedForRedo = null
                    viewModel.redoExercise(redoId)
                }) {
                    Text("Повторить", color = AmberPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRedoId = null }) { Text("Отмена") }
            }
        )
    }

    if (showFinishConfirm) {
        AlertDialog(
            onDismissRequest = { showFinishConfirm = false },
            title = { Text("Завершить тренировку?") },
            text = {
                Text(
                    "Не все упражнения выполнены. Тренировка будет завершена и сохранена " +
                        "в истории, невыполненные упражнения останутся неотмеченными."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showFinishConfirm = false
                    viewModel.finishWorkout()
                }) {
                    Text("Завершить", color = RedDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishConfirm = false }) { Text("Отмена") }
            }
        )
    }
}
