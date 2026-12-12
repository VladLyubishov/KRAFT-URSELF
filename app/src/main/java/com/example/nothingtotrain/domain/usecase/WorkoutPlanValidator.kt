package com.example.nothingtotrain.domain.usecase

import com.example.nothingtotrain.domain.model.PlannedExerciseDraft

/**
 * Pure validation/normalization for the numbers typed on the day-plan screen.
 * Kept free of Android types so it can be unit-tested directly.
 */
object WorkoutPlanValidator {

    const val MAX_SETS_COUNT = 999
    const val MAX_REPS = 99_999
    const val MAX_WEIGHT = 10_000.0

    enum class Error {
        EMPTY_CATEGORY,
        NO_EXERCISES,
        EMPTY_EXERCISE_NAME,
        EMPTY_SET_GROUPS,
        INVALID_SETS_COUNT,
        INVALID_REPS,
        INVALID_WEIGHT
    }

    fun parseInt(value: String): Int? = value.trim().toIntOrNull()

    /** Accepts both "50.5" and the comma variant produced by some Russian keyboards. */
    fun parseWeight(value: String): Double? =
        value.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    fun validate(
        categoryName: String,
        exercises: List<PlannedExerciseDraft>
    ): Error? {
        if (categoryName.isBlank()) return Error.EMPTY_CATEGORY
        if (exercises.isEmpty()) return Error.NO_EXERCISES

        exercises.forEach { exercise ->
            if (exercise.name.isBlank()) return Error.EMPTY_EXERCISE_NAME
            if (exercise.setGroups.isEmpty()) return Error.EMPTY_SET_GROUPS
            exercise.setGroups.forEach { group ->
                if (group.setsCount !in 1..MAX_SETS_COUNT) return Error.INVALID_SETS_COUNT
                if (group.reps !in 1..MAX_REPS) return Error.INVALID_REPS
                if (!group.weight.isFinite() || group.weight !in 0.0..MAX_WEIGHT) {
                    return Error.INVALID_WEIGHT
                }
            }
        }
        return null
    }
}
