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

    @Query("UPDATE exercise_sessions SET finishedAt = :finishedAt WHERE id = :id")
    suspend fun finish(id: Long, finishedAt: Long)

    @Query("UPDATE exercise_sessions SET isVoided = 1 WHERE id IN (:ids)")
    suspend fun voidSessions(ids: List<Long>)

    @Query(
        """
        SELECT es.* FROM exercise_sessions es
        INNER JOIN planned_exercises pe ON es.plannedExerciseId = pe.id
        WHERE pe.workoutId = :workoutId
        """
    )
    fun observeByWorkout(workoutId: Long): Flow<List<ExerciseSessionEntity>>

    @Transaction
    suspend fun redo(voidedIds: List<Long>, newSession: ExerciseSessionEntity) {
        voidSessions(voidedIds)
        insert(newSession)
    }
}
