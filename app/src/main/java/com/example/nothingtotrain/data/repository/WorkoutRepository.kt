package com.example.nothingtotrain.data.repository

import com.example.nothingtotrain.domain.model.Category
import com.example.nothingtotrain.domain.model.DayWorkoutSummary
import com.example.nothingtotrain.domain.model.ExerciseCatalogItem
import com.example.nothingtotrain.domain.model.ExerciseSession
import com.example.nothingtotrain.domain.model.ImportResult
import com.example.nothingtotrain.domain.model.PlannedExercise
import com.example.nothingtotrain.domain.model.PlannedExerciseDraft
import com.example.nothingtotrain.domain.model.SavePlanResult
import com.example.nothingtotrain.domain.model.StartWorkoutResult
import com.example.nothingtotrain.domain.model.Workout
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface WorkoutRepository {

    fun observeCategorySuggestions(): Flow<List<String>>

    fun observeCategories(): Flow<List<Category>>
    suspend fun addCategory(name: String): Boolean
    suspend fun renameCategory(id: Long, newName: String): Boolean
    suspend fun deleteCategory(id: Long)

    fun observeExerciseSuggestions(): Flow<List<String>>
    fun observeExerciseCatalog(): Flow<List<ExerciseCatalogItem>>
    suspend fun addExerciseCatalogItem(name: String): Boolean
    suspend fun renameExerciseCatalogItem(id: Long, newName: String): Boolean
    suspend fun deleteExerciseCatalogItem(id: Long)

    /** An existing workout for [date], or null when the day has never been saved/started. */
    suspend fun getWorkout(date: LocalDate): Workout?
    suspend fun getOrCreateWorkout(date: LocalDate): Workout
    fun observeWorkout(workoutId: Long): Flow<Workout?>
    fun observeWeekSummaries(weekStart: LocalDate, weekEnd: LocalDate): Flow<List<DayWorkoutSummary>>

    fun observePlannedExercises(workoutId: Long): Flow<List<PlannedExercise>>
    suspend fun savePlan(workoutId: Long, categoryName: String, exercises: List<PlannedExerciseDraft>): SavePlanResult

    /** Starts a PLANNED workout or resumes an IN_PROGRESS one. */
    suspend fun startWorkout(workoutId: Long): StartWorkoutResult
    suspend fun finishWorkout(workoutId: Long)

    fun observeExerciseSessions(workoutId: Long): Flow<List<ExerciseSession>>
    fun observeElapsedMs(workoutId: Long): Flow<Long>

    suspend fun beginExercise(plannedExerciseId: Long)
    suspend fun finishExercise(workoutId: Long, plannedExerciseId: Long)

    /** Returns false when reopening a finished workout would create a second active one. */
    suspend fun redoExercise(workoutId: Long, plannedExerciseId: Long): Boolean

    /** Full local backup as a versioned JSON document. */
    suspend fun exportData(): String

    /** Replaces all local data with the contents of a backup. */
    suspend fun importData(json: String): ImportResult
}
