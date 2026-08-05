package com.example.nothingtotrain.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.nothingtotrain.data.entity.WorkoutEntity
import kotlinx.coroutines.flow.Flow

data class WorkoutVolumeRow(
    val date: Long,
    val categoryName: String,
    val totalVolume: Double
)

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insert(workout: WorkoutEntity): Long

    @Query("SELECT * FROM workouts WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: Long): WorkoutEntity?

    @Query(
        """
        SELECT w.date AS date, w.categoryName AS categoryName,
               COALESCE(SUM(g.setsCount * g.reps * g.weight), 0.0) AS totalVolume
        FROM workouts w
        LEFT JOIN planned_exercises e ON e.workoutId = w.id
        LEFT JOIN planned_set_groups g ON g.plannedExerciseId = e.id
        WHERE w.date BETWEEN :startDate AND :endDate
        GROUP BY w.id
        """
    )
    fun observeVolumesInRange(startDate: Long, endDate: Long): Flow<List<WorkoutVolumeRow>>

    @Query(
        """
        SELECT w.date AS date, w.categoryName AS categoryName,
               COALESCE(SUM(g.setsCount * g.reps * g.weight), 0.0) AS totalVolume
        FROM workouts w
        LEFT JOIN planned_exercises e ON e.workoutId = w.id
        LEFT JOIN planned_set_groups g ON g.plannedExerciseId = e.id
        WHERE w.categoryName = :categoryName AND w.date < :beforeDate
        GROUP BY w.id
        ORDER BY w.date DESC
        LIMIT 1
        """
    )
    suspend fun getPreviousVolumeByCategory(categoryName: String, beforeDate: Long): WorkoutVolumeRow?

    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observeById(id: Long): Flow<WorkoutEntity?>

    @Query("UPDATE workouts SET categoryName = :categoryName WHERE id = :id")
    suspend fun updateCategoryName(id: Long, categoryName: String)

    @Query("SELECT DISTINCT categoryName FROM workouts WHERE categoryName != '' ORDER BY categoryName")
    fun observeDistinctCategoryNames(): Flow<List<String>>

    @Query("UPDATE workouts SET status = :status, startedAt = :startedAt WHERE id = :id")
    suspend fun start(id: Long, status: String, startedAt: Long)

    @Query("UPDATE workouts SET status = :status, finishedAt = :finishedAt WHERE id = :id")
    suspend fun finish(id: Long, status: String, finishedAt: Long)

    @Query("UPDATE workouts SET status = :status, finishedAt = NULL WHERE id = :id")
    suspend fun reopen(id: Long, status: String)
}
