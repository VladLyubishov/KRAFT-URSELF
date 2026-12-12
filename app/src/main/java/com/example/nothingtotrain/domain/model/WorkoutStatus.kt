package com.example.nothingtotrain.domain.model

enum class WorkoutStatus {
    PLANNED,
    IN_PROGRESS,
    FINISHED;

    companion object {
        /** Tolerates an unexpected value in the DB instead of crashing the whole screen. */
        fun fromStorage(raw: String): WorkoutStatus =
            entries.firstOrNull { it.name == raw } ?: PLANNED
    }
}
