package com.example.nothingtotrain.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.nothingtotrain.domain.usecase.WorkoutTimeFormatter
import com.example.nothingtotrain.service.WorkoutTimerService
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.GreenSuccess

@Composable
fun WorkoutSessionScreen(viewModel: WorkoutSessionViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedForRedo by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    LaunchedEffect(viewModel.workoutId) {
        WorkoutTimerService.start(context, viewModel.workoutId)
    }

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
        if (state.allCompleted) {
            Text(
                text = "ТРЕНИРОВКА ЗАВЕРШЕНА!",
                style = MaterialTheme.typography.titleMedium,
                color = GreenSuccess
            )
            Spacer(Modifier.height(8.dp))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.items, key = { it.exercise.id }) { item ->
                ExerciseListItem(
                    item = item,
                    isSelectedForRedo = selectedForRedo == item.exercise.id,
                    onClick = {
                        selectedForRedo = if (selectedForRedo == item.exercise.id) null else item.exercise.id
                    },
                    onBegin = { viewModel.beginExercise(item.exercise.id) },
                    onFinish = { viewModel.finishExercise(item.exercise.id) },
                    onRedo = {
                        viewModel.redoExercise(item.exercise.id)
                        selectedForRedo = null
                    }
                )
            }
        }
    }
}
