package com.example.nothingtotrain.domain.usecase

import com.example.nothingtotrain.domain.model.PlannedExerciseDraft
import com.example.nothingtotrain.domain.model.PlannedSetGroupDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutPlanValidatorTest {

    private fun exercise(
        name: String = "Жим",
        sets: Int = 3,
        reps: Int = 10,
        weight: Double = 50.0
    ) = PlannedExerciseDraft(
        name = name,
        setGroups = listOf(PlannedSetGroupDraft(setsCount = sets, reps = reps, weight = weight))
    )

    @Test
    fun `valid plan passes`() {
        assertNull(WorkoutPlanValidator.validate("Грудь", listOf(exercise())))
    }

    @Test
    fun `blank category is rejected`() {
        assertEquals(
            WorkoutPlanValidator.Error.EMPTY_CATEGORY,
            WorkoutPlanValidator.validate("   ", listOf(exercise()))
        )
    }

    @Test
    fun `empty exercise list is rejected`() {
        assertEquals(
            WorkoutPlanValidator.Error.NO_EXERCISES,
            WorkoutPlanValidator.validate("Грудь", emptyList())
        )
    }

    @Test
    fun `blank exercise name is rejected`() {
        assertEquals(
            WorkoutPlanValidator.Error.EMPTY_EXERCISE_NAME,
            WorkoutPlanValidator.validate("Грудь", listOf(exercise(name = " ")))
        )
    }

    @Test
    fun `exercise without set groups is rejected`() {
        val noGroups = PlannedExerciseDraft(name = "Жим", setGroups = emptyList())
        assertEquals(
            WorkoutPlanValidator.Error.EMPTY_SET_GROUPS,
            WorkoutPlanValidator.validate("Грудь", listOf(noGroups))
        )
    }

    @Test
    fun `zero sets and reps are rejected`() {
        assertEquals(
            WorkoutPlanValidator.Error.INVALID_SETS_COUNT,
            WorkoutPlanValidator.validate("Грудь", listOf(exercise(sets = 0)))
        )
        assertEquals(
            WorkoutPlanValidator.Error.INVALID_REPS,
            WorkoutPlanValidator.validate("Грудь", listOf(exercise(reps = 0)))
        )
    }

    @Test
    fun `negative weight is rejected`() {
        assertEquals(
            WorkoutPlanValidator.Error.INVALID_WEIGHT,
            WorkoutPlanValidator.validate("Грудь", listOf(exercise(weight = -1.0)))
        )
    }

    @Test
    fun `weight accepts comma as decimal separator`() {
        assertEquals(52.5, WorkoutPlanValidator.parseWeight(" 52,5 ") ?: Double.NaN, 0.0001)
        assertEquals(52.5, WorkoutPlanValidator.parseWeight("52.5") ?: Double.NaN, 0.0001)
    }

    @Test
    fun `invalid number strings return null instead of silently becoming zero`() {
        assertNull(WorkoutPlanValidator.parseInt(""))
        assertNull(WorkoutPlanValidator.parseInt("abc"))
        assertNull(WorkoutPlanValidator.parseWeight(""))
        assertNull(WorkoutPlanValidator.parseWeight("abc"))
    }
}
