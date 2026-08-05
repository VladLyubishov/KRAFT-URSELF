package com.example.nothingtotrain.ui.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.nothingtotrain.domain.model.ExerciseStatus
import com.example.nothingtotrain.domain.usecase.WorkoutTimeFormatter

@Composable
fun ExerciseListItem(
    item: ExerciseUiItem,
    isSelectedForRedo: Boolean,
    onClick: () -> Unit,
    onBegin: () -> Unit,
    onFinish: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = item.status
    val containerColor = when {
        item.isCurrent && status is ExerciseStatus.InProgress -> MaterialTheme.colorScheme.primaryContainer
        item.isCurrent -> MaterialTheme.colorScheme.secondaryContainer
        isSelectedForRedo -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = status is ExerciseStatus.Completed, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
                Text(statusLabel(status), style = MaterialTheme.typography.labelMedium)
            }
            item.exercise.setGroups.forEach { group ->
                Text(
                    text = "${group.setsCount}×${group.reps} — ${formatWeight(group.weight)} кг",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(8.dp))
            when {
                isSelectedForRedo && status is ExerciseStatus.Completed -> {
                    Button(onClick = onRedo) { Text("Повторить упражнение") }
                }
                item.isCurrent && status is ExerciseStatus.NotStarted -> {
                    Button(onClick = onBegin) { Text("Приступить к выполнению") }
                }
                item.isCurrent && status is ExerciseStatus.InProgress -> {
                    Text(
                        text = WorkoutTimeFormatter.format(System.currentTimeMillis() - status.startedAt),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = onFinish) { Text("Закончить упражнение") }
                }
                status is ExerciseStatus.Completed -> {
                    Text(
                        text = "Выполнено за ${WorkoutTimeFormatter.format(status.durationMs)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun statusLabel(status: ExerciseStatus): String = when (status) {
    is ExerciseStatus.NotStarted -> "Не начато"
    is ExerciseStatus.InProgress -> "Выполняется"
    is ExerciseStatus.Completed -> "Готово"
}

private fun formatWeight(weight: Double): String =
    if (weight == weight.toLong().toDouble()) weight.toLong().toString() else weight.toString()
