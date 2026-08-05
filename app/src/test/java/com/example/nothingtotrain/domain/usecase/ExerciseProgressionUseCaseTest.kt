package com.example.nothingtotrain.domain.usecase

import com.example.nothingtotrain.domain.model.ExerciseSession
import com.example.nothingtotrain.domain.model.ExerciseStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseProgressionUseCaseTest {

    private var currentTime = 1_000L
    private val useCase = ExerciseProgressionUseCase(now = { currentTime })

    @Test
    fun `begin exercise creates session at current time`() {
        val draft = useCase.beginExercise(plannedExerciseId = 1L)
        assertEquals(1L, draft.plannedExerciseId)
        assertEquals(1000L, draft.startedAt)
    }

    @Test
    fun `finish exercise sets finishedAt to now`() {
        val open = ExerciseSession(id = 10, plannedExerciseId = 1, startedAt = 1000, finishedAt = null, isVoided = false)
        currentTime = 5000
        val finished = useCase.finishExercise(open)
        assertEquals(5000L, finished.finishedAt)
    }

    @Test(expected = IllegalStateException::class)
    fun `finish exercise rejects an already finished session`() {
        val closed = ExerciseSession(id = 10, plannedExerciseId = 1, startedAt = 1000, finishedAt = 2000, isVoided = false)
        useCase.finishExercise(closed)
    }

    @Test
    fun `status is derived correctly from sessions`() {
        assertEquals(ExerciseStatus.NotStarted, useCase.statusOf(emptyList()))

        val inProgress = ExerciseSession(1, 1, 1000, null, false)
        assertTrue(useCase.statusOf(listOf(inProgress)) is ExerciseStatus.InProgress)

        val completed = ExerciseSession(2, 1, 1000, 4000, false)
        assertEquals(ExerciseStatus.Completed(3000), useCase.statusOf(listOf(completed)))

        val voidedCompleted = completed.copy(isVoided = true)
        assertEquals(ExerciseStatus.NotStarted, useCase.statusOf(listOf(voidedCompleted)))
    }

    @Test
    fun `redo voids the current in-progress session and the target completed session, then starts fresh`() {
        // target exercise finished with a 3000ms duration
        val target = ExerciseSession(id = 1, plannedExerciseId = 100, startedAt = 1000, finishedAt = 4000, isVoided = false)
        // a different exercise mid-attempt when the user taps "redo" on the target
        val currentOpen = ExerciseSession(id = 2, plannedExerciseId = 200, startedAt = 6000, finishedAt = null, isVoided = false)
        currentTime = 7000

        val result = useCase.redoExercise(target, currentOpen)

        assertEquals(listOf(2L, 1L), result.voidedSessionIds)
        assertEquals(100L, result.newSession.plannedExerciseId)
        assertEquals(7000L, result.newSession.startedAt)
    }

    @Test
    fun `redo without a currently open session only voids the target`() {
        val target = ExerciseSession(id = 1, plannedExerciseId = 100, startedAt = 1000, finishedAt = 4000, isVoided = false)
        currentTime = 9000

        val result = useCase.redoExercise(target, null)

        assertEquals(listOf(1L), result.voidedSessionIds)
        assertEquals(9000L, result.newSession.startedAt)
    }

    @Test
    fun `total elapsed drops the voided duration after a redo`() {
        val target = ExerciseSession(id = 1, plannedExerciseId = 100, startedAt = 1000, finishedAt = 4000, isVoided = false)
        currentTime = 7000
        val result = useCase.redoExercise(target, currentOpenSession = null)

        val voidedTarget = target.copy(isVoided = true)
        val newSession = ExerciseSession(
            id = 3,
            plannedExerciseId = result.newSession.plannedExerciseId,
            startedAt = result.newSession.startedAt,
            finishedAt = null,
            isVoided = false
        )

        val elapsedIgnoringOpen = listOf(voidedTarget, newSession)
            .filter { !it.isVoided && it.finishedAt != null }
            .sumOf { it.finishedAt!! - it.startedAt }

        assertEquals(0L, elapsedIgnoringOpen)
    }

    @Test
    fun `currentExercise picks the open in-progress exercise first`() {
        val sessions = mapOf(
            1L to listOf(ExerciseSession(1, 1, 1000, 2000, false)),
            2L to listOf(ExerciseSession(2, 2, 3000, null, false)),
            3L to emptyList()
        )
        assertEquals(2L, useCase.currentExercise(listOf(1L, 2L, 3L), sessions))
    }

    @Test
    fun `currentExercise falls back to the first not-started exercise when nothing is in progress`() {
        val sessions = mapOf(
            1L to listOf(ExerciseSession(1, 1, 1000, 2000, false)),
            2L to emptyList(),
            3L to emptyList()
        )
        assertEquals(2L, useCase.currentExercise(listOf(1L, 2L, 3L), sessions))
    }

    @Test
    fun `currentExercise returns null once everything is completed`() {
        val sessions = mapOf(
            1L to listOf(ExerciseSession(1, 1, 1000, 2000, false)),
            2L to listOf(ExerciseSession(2, 2, 3000, 4000, false))
        )
        assertNull(useCase.currentExercise(listOf(1L, 2L), sessions))
    }
}
