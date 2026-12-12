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

    @Query("SELECT * FROM categories ORDER BY id")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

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

    /**
     * Renames only future/active workouts. FINISHED workouts keep the category name they
     * were performed under, so editing a dictionary entry cannot rewrite history.
     */
    @Query(
        """
        UPDATE workouts SET categoryName = :newName
        WHERE categoryName = :oldName AND status != 'FINISHED'
        """
    )
    suspend fun renameInWorkouts(oldName: String, newName: String)

    /** Clears the link for planned/active workouts, preserving completed history. */
    @Query(
        """
        UPDATE workouts SET categoryName = ''
        WHERE categoryName = :name AND status != 'FINISHED'
        """
    )
    suspend fun clearInWorkouts(name: String)

    /**
     * Adds the category to the catalog if it doesn't already exist (case-sensitive match).
     * Returns false when the name is blank or already taken, so the UI can explain the
     * no-op instead of silently clearing the input.
     */
    @Transaction
    suspend fun ensureExists(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || getByName(trimmed) != null) return false
        return insert(CategoryEntity(name = trimmed)) != -1L
    }

    /**
     * Renames the category and cascades the new name to future/active workouts. Completed
     * workouts keep their original name as a historical record. Returns false for a
     * blank/duplicate name or a missing category.
     */
    @Transaction
    suspend fun rename(id: Long, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        val current = getById(id) ?: return false
        if (current.name == trimmed || getByName(trimmed) != null) return false
        updateName(id, trimmed)
        renameInWorkouts(current.name, trimmed)
        return true
    }

    /** Deletes the category and clears its name from any workout that referenced it. */
    @Transaction
    suspend fun delete(id: Long) {
        val current = getById(id) ?: return
        clearInWorkouts(current.name)
        deleteById(id)
    }
}
