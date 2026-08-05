package com.example.nothingtotrain.domain.model

import java.time.LocalDate

data class DayWorkoutSummary(
    val date: LocalDate,
    val categoryName: String,
    val totalVolume: Double,
    val previousVolume: Double?
) {
    val hasWorkout: Boolean get() = categoryName.isNotBlank()
}
