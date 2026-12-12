package com.example.nothingtotrain.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nothingtotrain.domain.model.DayWorkoutSummary
import com.example.nothingtotrain.domain.model.WorkoutStatus
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.GreenSuccess
import com.example.nothingtotrain.ui.theme.RedDanger
import com.example.nothingtotrain.ui.theme.TextSecondary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun WeekTable(
    summaries: List<DayWorkoutSummary>,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    Column(modifier = modifier.fillMaxWidth()) {
        summaries.forEachIndexed { index, summary ->
            DayTableRow(
                summary = summary,
                isToday = summary.date == today,
                onClick = { onDayClick(summary.date) }
            )
            if (index != summaries.lastIndex) HorizontalDivider()
        }
    }
}

@Composable
private fun DayTableRow(summary: DayWorkoutSummary, isToday: Boolean, onClick: () -> Unit) {
    val background = if (isToday) AmberPrimary.copy(alpha = 0.12f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(48.dp)
        ) {
            Text(
                text = summary.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isToday) AmberPrimary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = summary.date.month.shortLabel(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = summary.date.dayOfWeek.shortLabel(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        VerticalDivider(modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp))

        if (summary.hasWorkout) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.categoryName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${summary.status.label()} · ${formatKg(summary.totalVolume)} кг",
                    style = MaterialTheme.typography.bodyMedium,
                    color = when (summary.status) {
                        WorkoutStatus.FINISHED -> MaterialTheme.colorScheme.onSurface
                        WorkoutStatus.IN_PROGRESS -> AmberPrimary
                        WorkoutStatus.PLANNED -> TextSecondary
                    }
                )
                if (summary.isFinished) {
                    Spacer(Modifier.padding(top = 2.dp))
                    DeltaText(summary)
                }
            }
        } else {
            Text(
                text = "—",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DeltaText(summary: DayWorkoutSummary) {
    val previous = summary.previousVolume
    if (previous == null) {
        Text(
            text = "Первая тренировка этой категории",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val delta = summary.totalVolume - previous
    val color = when {
        delta > 0 -> GreenSuccess
        delta < 0 -> RedDanger
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val sign = if (delta > 0) "+" else ""
    Text(
        text = "$sign${formatKg(delta)} кг vs прошлый раз",
        style = MaterialTheme.typography.labelSmall,
        color = color
    )
}

private fun formatKg(value: Double): String {
    val rounded = (value * 10).roundToLong() / 10.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        rounded.toString()
    }
}

private fun WorkoutStatus.label(): String = when (this) {
    WorkoutStatus.PLANNED -> "ПЛАН"
    WorkoutStatus.IN_PROGRESS -> "ИДЁТ"
    WorkoutStatus.FINISHED -> "ВЫПОЛНЕНО"
}

private fun DayOfWeek.shortLabel(): String =
    getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru")).replaceFirstChar { it.uppercase() }

private fun Month.shortLabel(): String =
    getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru")).replaceFirstChar { it.uppercase() }
