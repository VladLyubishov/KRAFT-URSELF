package com.example.nothingtotrain.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.nothingtotrain.data.entity.WorkoutEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insert(workout: WorkoutEntity): Long

    @Query("SELECT * FROM workouts WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: Long): WorkoutEntity?

    @Query("SELECT * FROM workouts WHERE date BETWEEN :startDate AND :endDate")
    fun observeInRange(startDate: Long, endDate: Long): Flow<List<WorkoutEntity>>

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
