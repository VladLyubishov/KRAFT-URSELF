package com.example.nothingtotrain.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.nothingtotrain.data.entity.ExerciseSessionEntity
import com.example.nothingtotrain.data.entity.PlannedExerciseEntity
import com.example.nothingtotrain.data.entity.PlannedSetGroupEntity
import com.example.nothingtotrain.data.entity.WorkoutEntity

@Database(
    entities = [
        WorkoutEntity::class,
        PlannedExerciseEntity::class,
        PlannedSetGroupEntity::class,
        ExerciseSessionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao
    abstract fun plannedExerciseDao(): PlannedExerciseDao
    abstract fun plannedSetGroupDao(): PlannedSetGroupDao
    abstract fun exerciseSessionDao(): ExerciseSessionDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nothingtotrain.db"
                )
                    // No migrations yet at this stage of development: recreate the DB on schema bumps.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { instance = it }
            }
    }
}
