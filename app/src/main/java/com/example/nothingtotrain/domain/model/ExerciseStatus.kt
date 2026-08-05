package com.example.nothingtotrain.domain.model

sealed class ExerciseStatus {
    data object NotStarted : ExerciseStatus()
    data class InProgress(val startedAt: Long) : ExerciseStatus()
    data class Completed(val durationMs: Long) : ExerciseStatus()
}
