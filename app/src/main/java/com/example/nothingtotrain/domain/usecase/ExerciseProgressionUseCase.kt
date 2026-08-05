package com.example.nothingtotrain.domain.usecase

import com.example.nothingtotrain.domain.model.ExerciseSession
import com.example.nothingtotrain.domain.model.ExerciseStatus

data class NewExerciseSession(
    val plannedExerciseId: Long,
    val startedAt: Long
)

data class RedoResult(
    val voidedSessionIds: List<Long>,
    val newSession: NewExerciseSession
)

/**
 * Pure state-machine logic for exercise progression during a workout.
 * No Android/Room dependencies so it is directly unit-testable; [now] is injected
 * so tests can control time.
 */
class ExerciseProgressionUseCase(private val now: () -> Long = { System.currentTimeMillis() }) {

    /** Status of one exercise, derived from its (non-deleted) sessions. */
    fun statusOf(sessions: List<ExerciseSession>): ExerciseStatus {
        val open = sessions.firstOrNull { !it.isVoided && it.finishedAt == null }
        if (open != null) return ExerciseStatus.InProgress(open.startedAt)

        val completed = sessions
            .filter { !it.isVoided && it.finishedAt != null }
            .maxByOrNull { it.finishedAt!! }
        if (completed != null) return ExerciseStatus.Completed(completed.finishedAt!! - completed.startedAt)

        return ExerciseStatus.NotStarted
    }

    /**
     * The exercise that should be highlighted as "current": the in-progress one if any,
     * otherwise the first (lowest order) not-started one, otherwise null once everything
     * is completed. Ordering of [orderedExerciseIds] must already reflect plan order.
     */
    fun currentExercise(
        orderedExerciseIds: List<Long>,
        sessionsByExercise: Map<Long, List<ExerciseSession>>
    ): Long? {
        for (id in orderedExerciseIds) {
            if (statusOf(sessionsByExercise[id].orEmpty()) is ExerciseStatus.InProgress) return id
        }
        for (id in orderedExerciseIds) {
            if (statusOf(sessionsByExercise[id].orEmpty()) is ExerciseStatus.NotStarted) return id
        }
        return null
    }

    fun beginExercise(plannedExerciseId: Long): NewExerciseSession =
        NewExerciseSession(plannedExerciseId, now())

    fun finishExercise(openSession: ExerciseSession): ExerciseSession {
        check(!openSession.isVoided && openSession.finishedAt == null) {
            "Session ${openSession.id} is not open"
        }
        return openSession.copy(finishedAt = now())
    }

    /**
     * Redo flow: annul whatever exercise is currently in progress (its time was never
     * recorded, so nothing to subtract) and void the completed session being redone
     * (its duration drops out of the total automatically since totals are summed over
     * non-voided sessions). A fresh session starts for the target exercise.
     */
    fun redoExercise(
        targetCompletedSession: ExerciseSession,
        currentOpenSession: ExerciseSession?
    ): RedoResult {
        check(!targetCompletedSession.isVoided && targetCompletedSession.finishedAt != null) {
            "Session ${targetCompletedSession.id} is not a completed session"
        }
        val voided = buildList {
            if (currentOpenSession != null) add(currentOpenSession.id)
            add(targetCompletedSession.id)
        }
        return RedoResult(
            voidedSessionIds = voided,
            newSession = NewExerciseSession(targetCompletedSession.plannedExerciseId, now())
        )
    }
}
