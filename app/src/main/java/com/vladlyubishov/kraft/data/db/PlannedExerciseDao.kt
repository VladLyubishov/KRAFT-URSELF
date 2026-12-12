package com.vladlyubishov.kraft.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.vladlyubishov.kraft.data.entity.PlannedExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannedExerciseDao {

    @Insert
    suspend fun insertAll(exercises: List<PlannedExerciseEntity>): List<Long>

    @Query("SELECT * FROM planned_exercises ORDER BY id")
    suspend fun getAll(): List<PlannedExerciseEntity>

    @Query("DELETE FROM planned_exercises WHERE workoutId = :workoutId")
    suspend fun deleteByWorkout(workoutId: Long)

    @Query("SELECT * FROM planned_exercises WHERE workoutId = :workoutId ORDER BY orderIndex")
    fun observeByWorkout(workoutId: Long): Flow<List<PlannedExerciseEntity>>
}
