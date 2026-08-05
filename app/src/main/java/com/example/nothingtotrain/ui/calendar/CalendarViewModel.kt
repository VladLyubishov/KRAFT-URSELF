package com.example.nothingtotrain.ui.calendar

import androidx.lifecycle.ViewModel
import com.example.nothingtotrain.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

class CalendarViewModel(private val repository: WorkoutRepository) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    val todayPageIndex: Int = pageIndexOf(today)

    private val _selectedDate = MutableStateFlow(today)
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun returnToToday() {
        _selectedDate.value = today
    }

    fun weekStartOf(pageIndex: Int): LocalDate = WEEK_EPOCH.plusWeeks(pageIndex.toLong())

    fun pageIndexOf(date: LocalDate): Int =
        ChronoUnit.WEEKS.between(WEEK_EPOCH, mondayOf(date)).toInt()

    fun workoutDatesFlow(weekStart: LocalDate): Flow<Set<LocalDate>> =
        repository.observeWorkoutsInRange(weekStart, weekStart.plusDays(6))
            .map { workouts -> workouts.map { it.date }.toSet() }

    private fun mondayOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    companion object {
        // An arbitrary Monday used as page-index 0; both directions have ~230 years of headroom.
        private val WEEK_EPOCH: LocalDate = LocalDate.of(1970, 1, 5)
        const val PAGE_COUNT = 12_000
    }
}
