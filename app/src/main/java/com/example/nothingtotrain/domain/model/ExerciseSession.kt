package com.example.nothingtotrain.domain.model

data class ExerciseSession(
    val id: Long,
    val plannedExerciseId: Long,
    val startedAt: Long,
    val finishedAt: Long?,
    val isVoided: Boolean
)
