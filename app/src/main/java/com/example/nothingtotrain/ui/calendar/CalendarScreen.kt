package com.example.nothingtotrain.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.CyanAccent
import com.example.nothingtotrain.util.DateFormatters
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
fun CalendarScreen(viewModel: CalendarViewModel, onDayClick: (LocalDate) -> Unit) {
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = viewModel.todayPageIndex) { CalendarViewModel.PAGE_COUNT }
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }

    // A swipe changes the visible week; keep the header in sync. "settledPage" avoids
    // overwriting a date chosen in the picker while its animation is still running.
    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        if (viewModel.pageIndexOf(viewModel.selectedDate.value) != page) {
            viewModel.selectDate(viewModel.weekStartOf(page))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "ТРЕНИРОВКИ",
            style = MaterialTheme.typography.headlineSmall,
            color = AmberPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = DateFormatters.fullDate(selectedDate).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = CyanAccent,
            modifier = Modifier.clickable { showDatePicker = true }
        )
        Spacer(Modifier.height(8.dp))
        HorizontalPager(state = pagerState) { page ->
            val weekStart = viewModel.weekStartOf(page)
            val summaries by remember(weekStart) { viewModel.weekSummariesFlow(weekStart) }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            WeekTable(
                summaries = summaries,
                onDayClick = { date ->
                    viewModel.selectDate(date)
                    onDayClick(date)
                }
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.toEpochDay() * MILLIS_PER_DAY
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = LocalDate.ofEpochDay(millis / MILLIS_PER_DAY)
                        viewModel.selectDate(picked)
                        scope.launch { pagerState.animateScrollToPage(viewModel.pageIndexOf(picked)) }
                    }
                    showDatePicker = false
                }) { Text("Ок") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            }
        ) {
            Column {
                if (pagerState.currentPage != viewModel.todayPageIndex) {
                    TextButton(onClick = {
                        viewModel.returnToToday()
                        scope.launch { pagerState.animateScrollToPage(viewModel.todayPageIndex) }
                        showDatePicker = false
                    }) {
                        Text("Вернуться к текущей дате")
                    }
                }
                DatePicker(state = datePickerState)
            }
        }
    }
}
