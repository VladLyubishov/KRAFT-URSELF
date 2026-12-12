package com.example.nothingtotrain.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.nothingtotrain.data.entity.WorkoutEntity
import kotlinx.coroutines.flow.Flow

data class WorkoutVolumeRow(
    val date: Long,
    val categoryName: String,
    val status: String,
    val totalVolume: Double
)

@Dao
interface WorkoutDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(workout: WorkoutEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(workouts: List<WorkoutEntity>)

    @Query("SELECT * FROM workouts ORDER BY id")
    suspend fun getAll(): List<WorkoutEntity>

    @Query("DELETE FROM workouts")
    suspend fun deleteAll()

    @Query("SELECT * FROM workouts WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: Long): WorkoutEntity?

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WorkoutEntity?

    @Query("SELECT * FROM workouts WHERE status = 'IN_PROGRESS' AND id != :workoutId LIMIT 1")
    suspend fun getOtherInProgress(workoutId: Long): WorkoutEntity?

    @Query(
        """
        SELECT w.date AS date, w.categoryName AS categoryName, w.status AS status,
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
        SELECT w.date AS date, w.categoryName AS categoryName, w.status AS status,
               COALESCE(SUM(g.setsCount * g.reps * g.weight), 0.0) AS totalVolume
        FROM workouts w
        LEFT JOIN planned_exercises e ON e.workoutId = w.id
        LEFT JOIN planned_set_groups g ON g.plannedExerciseId = e.id
        WHERE w.categoryName = :categoryName
          AND w.date < :beforeDate
          AND w.status = 'FINISHED'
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

    /**
     * Starts (or resumes) a workout. Deliberately refuses to start a FINISHED workout:
     * reopening is a separate, explicit operation in [reopen]. Returns the number of
     * updated rows so callers can detect a rejected transition.
     */
    @Query(
        """
        UPDATE workouts
        SET status = :status, startedAt = :startedAt, finishedAt = NULL
        WHERE id = :id AND status != 'FINISHED'
        """
    )
    suspend fun start(id: Long, status: String, startedAt: Long): Int

    @Query("UPDATE workouts SET status = :status, finishedAt = :finishedAt WHERE id = :id")
    suspend fun finish(id: Long, status: String, finishedAt: Long)

    /**
     * Reopens a finished workout and restores the stopwatch at [startedAt]. The caller
     * computes the value so that an old workout doesn't suddenly show days of elapsed
     * time after a "redo" correction.
     */
    @Query("UPDATE workouts SET status = :status, startedAt = :startedAt, finishedAt = NULL WHERE id = :id")
    suspend fun reopen(id: Long, status: String, startedAt: Long)
}
