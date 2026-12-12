package com.example.nothingtotrain.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.nothingtotrain.data.entity.ExerciseCatalogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseCatalogDao {

    @Query("SELECT * FROM exercise_catalog ORDER BY name")
    fun observeAll(): Flow<List<ExerciseCatalogEntity>>

    @Query("SELECT * FROM exercise_catalog ORDER BY id")
    suspend fun getAll(): List<ExerciseCatalogEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<ExerciseCatalogEntity>)

    @Query("DELETE FROM exercise_catalog")
    suspend fun deleteAll()

    @Query("SELECT * FROM exercise_catalog WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExerciseCatalogEntity?

    @Query("SELECT * FROM exercise_catalog WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): ExerciseCatalogEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: ExerciseCatalogEntity): Long

    @Query("UPDATE exercise_catalog SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String)

    @Query("DELETE FROM exercise_catalog WHERE id = :id")
    suspend fun deleteById(id: Long)

    /**
     * Adds the exercise to the catalog if it doesn't already exist (case-sensitive match).
     * Returns false when the name is blank or already taken.
     */
    @Transaction
    suspend fun ensureExists(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || getByName(trimmed) != null) return false
        return insert(ExerciseCatalogEntity(name = trimmed)) != -1L
    }

    /**
     * Renames the catalog entry. This only affects future suggestions - exercises already
     * saved in past workouts keep their original name, since they're a historical record.
     * Returns false for a blank/duplicate name or a missing entry.
     */
    @Transaction
    suspend fun rename(id: Long, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        val current = getById(id) ?: return false
        if (current.name == trimmed || getByName(trimmed) != null) return false
        updateName(id, trimmed)
        return true
    }
}
