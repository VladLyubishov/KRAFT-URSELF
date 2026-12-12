package com.vladlyubishov.kraft.util

import android.content.Context
import com.vladlyubishov.kraft.data.db.AppDatabase
import com.vladlyubishov.kraft.data.repository.WorkoutRepository
import com.vladlyubishov.kraft.data.repository.WorkoutRepositoryImpl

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
