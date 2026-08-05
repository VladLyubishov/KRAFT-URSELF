package com.example.nothingtotrain.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WeekRow(
    weekStart: LocalDate,
    markedDates: Set<LocalDate>,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    Row(modifier = modifier.fillMaxWidth()) {
        for (offset in 0..6) {
            val date = weekStart.plusDays(offset.toLong())
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                DayCell(
                    date = date,
                    isToday = date == today,
                    isMarked = date in markedDates,
                    onClick = { onDayClick(date) }
                )
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, isToday: Boolean, isMarked: Boolean, onClick: () -> Unit) {
    val background = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(2.dp)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = date.dayOfWeek.weekdayLabel(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            Text(text = date.dayOfMonth.toString(), color = contentColor)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (isMarked) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

private fun DayOfWeek.weekdayLabel(): String =
    getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru")).replaceFirstChar { it.uppercase() }
