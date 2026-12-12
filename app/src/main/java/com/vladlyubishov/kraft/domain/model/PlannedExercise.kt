package com.vladlyubishov.kraft.domain.model

data class PlannedExercise(
    val id: Long,
    val workoutId: Long,
    val name: String,
    val orderIndex: Int,
    val setGroups: List<PlannedSetGroup>
)
