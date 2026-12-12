package com.example.nothingtotrain.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.nothingtotrain.data.entity.ExerciseSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseSessionDao {

    @Insert
    suspend fun insert(session: ExerciseSessionEntity): Long

    @Insert
    suspend fun insertAll(sessions: List<ExerciseSessionEntity>)

    @Query("SELECT * FROM exercise_sessions ORDER BY id")
    suspend fun getAll(): List<ExerciseSessionEntity>

    @Query("UPDATE exercise_sessions SET finishedAt = :finishedAt WHERE id = :id")
    suspend fun finish(id: Long, finishedAt: Long)

    @Query("UPDATE exercise_sessions SET isVoided = 1 WHERE id IN (:ids)")
    suspend fun voidSessions(ids: List<Long>)

    /**
     * Closes any running exercise when the user finishes a workout early, so a FINISHED
     * workout can never keep an open session (which would make the status unreachable).
     */
    @Query(
        """
        UPDATE exercise_sessions SET finishedAt = :finishedAt
        WHERE isVoided = 0 AND finishedAt IS NULL
          AND plannedExerciseId IN (SELECT id FROM planned_exercises WHERE workoutId = :workoutId)
        """
    )
    suspend fun finishAllOpen(workoutId: Long, finishedAt: Long)

    @Query(
        """
        SELECT es.* FROM exercise_sessions es
        INNER JOIN planned_exercises pe ON es.plannedExerciseId = pe.id
        WHERE pe.workoutId = :workoutId
        """
    )
    fun observeByWorkout(workoutId: Long): Flow<List<ExerciseSessionEntity>>

    @Query(
        """
        SELECT * FROM exercise_sessions
        WHERE plannedExerciseId = :plannedExerciseId
          AND isVoided = 0 AND finishedAt IS NULL
        ORDER BY startedAt
        LIMIT 1
        """
    )
    suspend fun getOpenSession(plannedExerciseId: Long): ExerciseSessionEntity?

    @Query(
        """
        SELECT * FROM exercise_sessions
        WHERE plannedExerciseId = :plannedExerciseId
          AND isVoided = 0 AND finishedAt IS NOT NULL
        ORDER BY finishedAt DESC
        LIMIT 1
        """
    )
    suspend fun getLatestCompletedSession(plannedExerciseId: Long): ExerciseSessionEntity?

    @Query(
        """
        SELECT es.* FROM exercise_sessions es
        INNER JOIN planned_exercises pe ON es.plannedExerciseId = pe.id
        WHERE pe.workoutId = :workoutId
          AND es.isVoided = 0 AND es.finishedAt IS NULL
        ORDER BY es.startedAt
        LIMIT 1
        """
    )
    suspend fun getAnyOpenSession(workoutId: Long): ExerciseSessionEntity?

    @Query(
        """
        SELECT COUNT(*) FROM exercise_sessions es
        INNER JOIN planned_exercises pe ON es.plannedExerciseId = pe.id
        WHERE pe.workoutId = :workoutId
        """
    )
    suspend fun countByWorkout(workoutId: Long): Int

    /** Idempotent start: a second tap on "Приступить" must not create a second open session. */
    @Transaction
    suspend fun beginIfNotOpen(session: ExerciseSessionEntity): Long {
        val existing = getOpenSession(session.plannedExerciseId)
        return existing?.id ?: insert(session)
    }

    @Transaction
    suspend fun redo(voidedIds: List<Long>, newSession: ExerciseSessionEntity) {
        voidSessions(voidedIds)
        insert(newSession)
    }
}
