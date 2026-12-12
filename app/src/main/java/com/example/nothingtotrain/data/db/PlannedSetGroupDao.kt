package com.example.nothingtotrain.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.nothingtotrain.data.entity.PlannedSetGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannedSetGroupDao {

    @Insert
    suspend fun insertAll(groups: List<PlannedSetGroupEntity>)

    @Query("SELECT * FROM planned_set_groups ORDER BY id")
    suspend fun getAll(): List<PlannedSetGroupEntity>

    @Query(
        """
        SELECT psg.* FROM planned_set_groups psg
        INNER JOIN planned_exercises pe ON psg.plannedExerciseId = pe.id
        WHERE pe.workoutId = :workoutId
        ORDER BY psg.plannedExerciseId, psg.orderIndex
        """
    )
    fun observeByWorkout(workoutId: Long): Flow<List<PlannedSetGroupEntity>>
}
