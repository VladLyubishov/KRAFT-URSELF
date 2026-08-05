package com.example.nothingtotrain.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.nothingtotrain.data.entity.CategoryEntity
import com.example.nothingtotrain.data.entity.ExerciseCatalogEntity
import com.example.nothingtotrain.data.entity.ExerciseSessionEntity
import com.example.nothingtotrain.data.entity.PlannedExerciseEntity
import com.example.nothingtotrain.data.entity.PlannedSetGroupEntity
import com.example.nothingtotrain.data.entity.WorkoutEntity

@Database(
    entities = [
        WorkoutEntity::class,
        PlannedExerciseEntity::class,
        PlannedSetGroupEntity::class,
        ExerciseSessionEntity::class,
        CategoryEntity::class,
        ExerciseCatalogEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao
    abstract fun plannedExerciseDao(): PlannedExerciseDao
    abstract fun plannedSetGroupDao(): PlannedSetGroupDao
    abstract fun exerciseSessionDao(): ExerciseSessionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun exerciseCatalogDao(): ExerciseCatalogDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        // Versions 4 (Category) and 5 (ExerciseCatalog) were never shipped separately, so a
        // single migration from 3 straight to 5 covers every real device. Any future schema
        // change MUST ship its own Migration(N, N + 1) here instead of relying on a destructive
        // fallback — that's what used to wipe workouts/categories/exercises on every update.
        private val MIGRATION_3_5 = object : Migration(3, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categories` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exercise_catalog` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_exercise_catalog_name` ON `exercise_catalog` (`name`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nothingtotrain.db"
                )
                    .addMigrations(MIGRATION_3_5)
                    .build().also { instance = it }
            }
    }
}
