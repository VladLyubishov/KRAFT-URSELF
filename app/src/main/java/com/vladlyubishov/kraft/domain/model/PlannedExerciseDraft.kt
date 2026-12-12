package com.vladlyubishov.kraft.domain.model

data class PlannedSetGroupDraft(
    val setsCount: Int,
    val reps: Int,
    val weight: Double
)

data class PlannedExerciseDraft(
    val name: String,
    val setGroups: List<PlannedSetGroupDraft>
)
