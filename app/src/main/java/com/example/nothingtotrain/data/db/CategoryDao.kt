package com.example.nothingtotrain.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.nothingtotrain.data.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY name")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: CategoryEntity): Long

    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE workouts SET categoryName = :newName WHERE categoryName = :oldName")
    suspend fun renameInWorkouts(oldName: String, newName: String)

    @Query("UPDATE workouts SET categoryName = '' WHERE categoryName = :name")
    suspend fun clearInWorkouts(name: String)

    /** Adds the category to the catalog if it doesn't already exist (case-sensitive match). */
    @Transaction
    suspend fun ensureExists(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || getByName(trimmed) != null) return
        insert(CategoryEntity(name = trimmed))
    }

    /** Renames the category and cascades the new name to every workout that used the old one. */
    @Transaction
    suspend fun rename(id: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val current = getById(id) ?: return
        if (current.name == trimmed || getByName(trimmed) != null) return
        updateName(id, trimmed)
        renameInWorkouts(current.name, trimmed)
    }

    /** Deletes the category and clears its name from any workout that referenced it. */
    @Transaction
    suspend fun delete(id: Long) {
        val current = getById(id) ?: return
        clearInWorkouts(current.name)
        deleteById(id)
    }
}
