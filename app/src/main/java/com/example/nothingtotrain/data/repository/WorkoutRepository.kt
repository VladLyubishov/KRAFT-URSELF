package com.example.nothingtotrain.data.repository

import com.example.nothingtotrain.domain.model.Category
import com.example.nothingtotrain.domain.model.DayWorkoutSummary
import com.example.nothingtotrain.domain.model.ExerciseCatalogItem
import com.example.nothingtotrain.domain.model.ExerciseSession
import com.example.nothingtotrain.domain.model.PlannedExercise
import com.example.nothingtotrain.domain.model.PlannedExerciseDraft
import com.example.nothingtotrain.domain.model.Workout
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface WorkoutRepository {

    fun observeCategorySuggestions(): Flow<List<String>>

    fun observeCategories(): Flow<List<Category>>
    suspend fun addCategory(name: String)
    suspend fun renameCategory(id: Long, newName: String)
    suspend fun deleteCategory(id: Long)

    fun observeExerciseSuggestions(): Flow<List<String>>
    fun observeExerciseCatalog(): Flow<List<ExerciseCatalogItem>>
    suspend fun addExerciseCatalogItem(name: String)
    suspend fun renameExerciseCatalogItem(id: Long, newName: String)
    suspend fun deleteExerciseCatalogItem(id: Long)

    suspend fun getOrCreateWorkout(date: LocalDate): Workout
    fun observeWorkout(workoutId: Long): Flow<Workout?>
    fun observeWeekSummaries(weekStart: LocalDate, weekEnd: LocalDate): Flow<List<DayWorkoutSummary>>

    fun observePlannedExercises(workoutId: Long): Flow<List<PlannedExercise>>
    suspend fun savePlan(workoutId: Long, categoryName: String, exercises: List<PlannedExerciseDraft>)

    suspend fun startWorkout(workoutId: Long)

    fun observeExerciseSessions(workoutId: Long): Flow<List<ExerciseSession>>
    fun observeElapsedMs(workoutId: Long): Flow<Long>

    suspend fun beginExercise(plannedExerciseId: Long)
    suspend fun finishExercise(workoutId: Long, plannedExerciseId: Long)
    suspend fun redoExercise(workoutId: Long, plannedExerciseId: Long)
}
