package com.example.nothingtotrain.domain.model

import java.time.LocalDate

data class Workout(
    val id: Long,
    val date: LocalDate,
    val categoryName: String,
    val status: WorkoutStatus,
    val startedAt: Long? = null,
    val finishedAt: Long? = null
)
