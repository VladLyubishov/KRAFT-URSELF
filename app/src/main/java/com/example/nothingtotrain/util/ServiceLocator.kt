package com.example.nothingtotrain.util

import android.content.Context
import com.example.nothingtotrain.data.db.AppDatabase
import com.example.nothingtotrain.data.repository.WorkoutRepository
import com.example.nothingtotrain.data.repository.WorkoutRepositoryImpl

class ServiceLocator(context: Context) {

    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val workoutRepository: WorkoutRepository by lazy {
        WorkoutRepositoryImpl(
            database = database,
            workoutDao = database.workoutDao(),
            plannedExerciseDao = database.plannedExerciseDao(),
            plannedSetGroupDao = database.plannedSetGroupDao(),
            exerciseSessionDao = database.exerciseSessionDao(),
            categoryDao = database.categoryDao(),
            exerciseCatalogDao = database.exerciseCatalogDao()
        )
    }
}
