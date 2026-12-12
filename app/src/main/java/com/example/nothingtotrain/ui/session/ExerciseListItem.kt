package com.example.nothingtotrain.ui.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nothingtotrain.domain.model.ExerciseStatus
import com.example.nothingtotrain.domain.usecase.WorkoutTimeFormatter
import com.example.nothingtotrain.ui.components.TechCard
import com.example.nothingtotrain.ui.components.TechPrimaryButton
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.BorderSubtle
import com.example.nothingtotrain.ui.theme.CyanAccent
import com.example.nothingtotrain.ui.theme.GreenSuccess
import com.example.nothingtotrain.ui.theme.TextSecondary

@Composable
fun ExerciseListItem(
    item: ExerciseUiItem,
    isSelectedForRedo: Boolean,
    canBegin: Boolean,
    canFinish: Boolean,
    canRedo: Boolean,
    onClick: () -> Unit,
    onBegin: () -> Unit,
    onFinish: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = item.status
    val accent = when {
        item.isCurrent && status is ExerciseStatus.InProgress -> AmberPrimary
        item.isCurrent -> CyanAccent
        isSelectedForRedo -> AmberPrimary
        status is ExerciseStatus.Completed -> GreenSuccess
        else -> BorderSubtle
    }

    TechCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                enabled = status is ExerciseStatus.Completed && canRedo,
                onClick = onClick
            ),
        borderColor = accent,
        cutCorner = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (item.exercise.orderIndex + 1).toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                item.exercise.name.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(statusLabel(status), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Spacer(Modifier.height(6.dp))
        item.exercise.setGroups.forEach { group ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${group.setsCount} × ${group.reps}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "${formatWeight(group.weight)} КГ",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            isSelectedForRedo && status is ExerciseStatus.Completed -> {
                TechPrimaryButton(
                    text = "Повторить упражнение",
                    onClick = onRedo,
                    enabled = canRedo
                )
            }
            item.isCurrent && status is ExerciseStatus.NotStarted -> {
                TechPrimaryButton(
                    text = "Приступить к выполнению",
                    onClick = onBegin,
                    enabled = canBegin
                )
            }
            item.isCurrent && status is ExerciseStatus.InProgress -> {
                Text(
                    text = WorkoutTimeFormatter.format(System.currentTimeMillis() - status.startedAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberPrimary
                )
                Spacer(Modifier.height(4.dp))
                TechPrimaryButton(
                    text = "Закончить упражнение",
                    onClick = onFinish,
                    enabled = canFinish
                )
            }
            status is ExerciseStatus.Completed -> {
                Text(
                    text = "ВЫПОЛНЕНО ЗА ${WorkoutTimeFormatter.format(status.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GreenSuccess
                )
            }
        }
    }
}

private fun statusLabel(status: ExerciseStatus): String = when (status) {
    is ExerciseStatus.NotStarted -> "НЕ НАЧАТО"
    is ExerciseStatus.InProgress -> "ВЫПОЛНЯЕТСЯ"
    is ExerciseStatus.Completed -> "ГОТОВО"
}

private fun formatWeight(weight: Double): String =
    if (weight == weight.toLong().toDouble()) weight.toLong().toString() else weight.toString()
