package com.example.nothingtotrain.data.repository

import com.example.nothingtotrain.data.db.CategoryDao
import com.example.nothingtotrain.data.db.ExerciseCatalogDao
import com.example.nothingtotrain.data.db.ExerciseSessionDao
import com.example.nothingtotrain.data.db.PlannedExerciseDao
import com.example.nothingtotrain.data.db.PlannedSetGroupDao
import com.example.nothingtotrain.data.db.WorkoutDao
import com.example.nothingtotrain.data.entity.CategoryEntity
import com.example.nothingtotrain.data.entity.ExerciseCatalogEntity
import com.example.nothingtotrain.data.entity.ExerciseSessionEntity
import com.example.nothingtotrain.data.entity.PlannedExerciseEntity
import com.example.nothingtotrain.data.entity.PlannedSetGroupEntity
import com.example.nothingtotrain.data.entity.WorkoutEntity
import com.example.nothingtotrain.domain.model.Category
import com.example.nothingtotrain.domain.model.DayWorkoutSummary
import com.example.nothingtotrain.domain.model.ExerciseCatalogItem
import com.example.nothingtotrain.domain.model.ExerciseSession
import com.example.nothingtotrain.domain.model.ExerciseStatus
import com.example.nothingtotrain.domain.model.PlannedExercise
import com.example.nothingtotrain.domain.model.PlannedExerciseDraft
import com.example.nothingtotrain.domain.model.PlannedSetGroup
import com.example.nothingtotrain.domain.model.Workout
import com.example.nothingtotrain.domain.model.WorkoutStatus
import com.example.nothingtotrain.domain.usecase.ExerciseProgressionUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class WorkoutRepositoryImpl(
    private val workoutDao: WorkoutDao,
    private val plannedExerciseDao: PlannedExerciseDao,
    private val plannedSetGroupDao: PlannedSetGroupDao,
    private val exerciseSessionDao: ExerciseSessionDao,
    private val categoryDao: CategoryDao,
    private val exerciseCatalogDao: ExerciseCatalogDao,
    private val progression: ExerciseProgressionUseCase = ExerciseProgressionUseCase()
) : WorkoutRepository {

    override fun observeCategorySuggestions(): Flow<List<String>> =
        categoryDao.observeAll().map { list -> list.map { it.name } }

    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addCategory(name: String) {
        categoryDao.ensureExists(name)
    }

    override suspend fun renameCategory(id: Long, newName: String) {
        categoryDao.rename(id, newName)
    }

    override suspend fun deleteCategory(id: Long) {
        categoryDao.delete(id)
    }

    override fun observeExerciseSuggestions(): Flow<List<String>> =
        exerciseCatalogDao.observeAll().map { list -> list.map { it.name } }

    override fun observeExerciseCatalog(): Flow<List<ExerciseCatalogItem>> =
        exerciseCatalogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addExerciseCatalogItem(name: String) {
        exerciseCatalogDao.ensureExists(name)
    }

    override suspend fun renameExerciseCatalogItem(id: Long, newName: String) {
        exerciseCatalogDao.rename(id, newName)
    }

    override suspend fun deleteExerciseCatalogItem(id: Long) {
        exerciseCatalogDao.deleteById(id)
    }

    override suspend fun getOrCreateWorkout(date: LocalDate): Workout {
        val epochDay = date.toEpochDay()
        workoutDao.getByDate(epochDay)?.let { return it.toDomain() }
        val id = workoutDao.insert(
            WorkoutEntity(date = epochDay, status = WorkoutStatus.PLANNED.name)
        )
        return Workout(id = id, date = date, categoryName = "", status = WorkoutStatus.PLANNED)
    }

    override fun observeWorkout(workoutId: Long): Flow<Workout?> =
        workoutDao.observeById(workoutId).map { it?.toDomain() }

    override fun observeWeekSummaries(weekStart: LocalDate, weekEnd: LocalDate): Flow<List<DayWorkoutSummary>> =
        workoutDao.observeVolumesInRange(weekStart.toEpochDay(), weekEnd.toEpochDay())
            .map { rows ->
                val rowsByDate = rows.associateBy { LocalDate.ofEpochDay(it.date) }
                val summaries = mutableListOf<DayWorkoutSummary>()
                var date = weekStart
                while (!date.isAfter(weekEnd)) {
                    val row = rowsByDate[date]
                    summaries += if (row == null || row.categoryName.isBlank()) {
                        DayWorkoutSummary(date = date, categoryName = "", totalVolume = 0.0, previousVolume = null)
                    } else {
                        val previous = workoutDao.getPreviousVolumeByCategory(row.categoryName, row.date)
                        DayWorkoutSummary(
                            date = date,
                            categoryName = row.categoryName,
                            totalVolume = row.totalVolume,
                            previousVolume = previous?.totalVolume
                        )
                    }
                    date = date.plusDays(1)
                }
                summaries
            }

    override fun observePlannedExercises(workoutId: Long): Flow<List<PlannedExercise>> =
        combine(
            plannedExerciseDao.observeByWorkout(workoutId),
            plannedSetGroupDao.observeByWorkout(workoutId)
        ) { exercises, groups ->
            val groupsByExercise = groups.groupBy { it.plannedExerciseId }
            exercises.map { exercise ->
                exercise.toDomain(groupsByExercise[exercise.id].orEmpty().map { it.toDomain() })
            }
        }

    override suspend fun savePlan(workoutId: Long, categoryName: String, exercises: List<PlannedExerciseDraft>) {
        val trimmedCategory = categoryName.trim()
        workoutDao.updateCategoryName(workoutId, trimmedCategory)
        if (trimmedCategory.isNotEmpty()) categoryDao.ensureExists(trimmedCategory)
        exercises.forEach { draft ->
            if (draft.name.isNotBlank()) exerciseCatalogDao.ensureExists(draft.name)
        }
        plannedExerciseDao.deleteByWorkout(workoutId)
        val exerciseIds = plannedExerciseDao.insertAll(
            exercises.mapIndexed { index, draft ->
                PlannedExerciseEntity(workoutId = workoutId, name = draft.name, orderIndex = index)
            }
        )
        val setGroups = exercises.flatMapIndexed { exerciseIndex, draft ->
            draft.setGroups.mapIndexed { groupIndex, group ->
                PlannedSetGroupEntity(
                    plannedExerciseId = exerciseIds[exerciseIndex],
                    orderIndex = groupIndex,
                    setsCount = group.setsCount,
                    reps = group.reps,
                    weight = group.weight
                )
            }
        }
        if (setGroups.isNotEmpty()) plannedSetGroupDao.insertAll(setGroups)
    }

    override suspend fun startWorkout(workoutId: Long) {
        // Preserve the original startedAt if the workout is already running (e.g. "Продолжить
        // тренировку") so re-entering the screen doesn't reset the stopwatch.
        val existingStartedAt = workoutDao.observeById(workoutId).first()?.startedAt
        workoutDao.start(workoutId, WorkoutStatus.IN_PROGRESS.name, existingStartedAt ?: System.currentTimeMillis())
    }

    override fun observeExerciseSessions(workoutId: Long): Flow<List<ExerciseSession>> =
        exerciseSessionDao.observeByWorkout(workoutId).map { list -> list.map { it.toDomain() } }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeElapsedMs(workoutId: Long): Flow<Long> =
        workoutDao.observeById(workoutId).flatMapLatest { workout ->
            val startedAt = workout?.startedAt
            when {
                startedAt == null -> flowOf(0L)
                workout.finishedAt != null -> flowOf(workout.finishedAt - startedAt)
                else -> tickerFlow().map { System.currentTimeMillis() - startedAt }
            }
        }

    override suspend fun beginExercise(plannedExerciseId: Long) {
        val draft = progression.beginExercise(plannedExerciseId)
        exerciseSessionDao.insert(
            ExerciseSessionEntity(plannedExerciseId = draft.plannedExerciseId, startedAt = draft.startedAt)
        )
    }

    override suspend fun finishExercise(workoutId: Long, plannedExerciseId: Long) {
        val sessions = exerciseSessionDao.observeByWorkout(workoutId).first().map { it.toDomain() }
        val open = sessions.first {
            it.plannedExerciseId == plannedExerciseId && !it.isVoided && it.finishedAt == null
        }
        val finished = progression.finishExercise(open)
        exerciseSessionDao.finish(finished.id, finished.finishedAt!!)
        finishWorkoutIfAllCompleted(workoutId)
    }

    override suspend fun redoExercise(workoutId: Long, plannedExerciseId: Long) {
        val sessions = exerciseSessionDao.observeByWorkout(workoutId).first().map { it.toDomain() }
        val target = sessions
            .filter { it.plannedExerciseId == plannedExerciseId && !it.isVoided && it.finishedAt != null }
            .maxByOrNull { it.finishedAt!! }
            ?: error("No completed session to redo for exercise $plannedExerciseId")
        val currentOpen = sessions.firstOrNull { !it.isVoided && it.finishedAt == null }
        val result = progression.redoExercise(target, currentOpen)
        exerciseSessionDao.redo(
            result.voidedSessionIds,
            ExerciseSessionEntity(
                plannedExerciseId = result.newSession.plannedExerciseId,
                startedAt = result.newSession.startedAt
            )
        )
        // Redoing an exercise after the workout was auto-finished reopens it; the overall
        // stopwatch keeps running from its original startedAt, it is never reset here.
        workoutDao.reopen(workoutId, WorkoutStatus.IN_PROGRESS.name)
    }

    private suspend fun finishWorkoutIfAllCompleted(workoutId: Long) {
        val exerciseIds = plannedExerciseDao.observeByWorkout(workoutId).first().map { it.id }
        if (exerciseIds.isEmpty()) return
        val sessionsByExercise = exerciseSessionDao.observeByWorkout(workoutId).first()
            .map { it.toDomain() }
            .groupBy { it.plannedExerciseId }
        val allCompleted = exerciseIds.all { id ->
            progression.statusOf(sessionsByExercise[id].orEmpty()) is ExerciseStatus.Completed
        }
        if (allCompleted) workoutDao.finish(workoutId, WorkoutStatus.FINISHED.name, System.currentTimeMillis())
    }

    private fun tickerFlow(periodMs: Long = 1000L): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(periodMs)
        }
    }

    private fun WorkoutEntity.toDomain() = Workout(
        id = id,
        date = LocalDate.ofEpochDay(date),
        categoryName = categoryName,
        status = WorkoutStatus.valueOf(status),
        startedAt = startedAt,
        finishedAt = finishedAt
    )

    private fun PlannedExerciseEntity.toDomain(setGroups: List<PlannedSetGroup>) = PlannedExercise(
        id = id,
        workoutId = workoutId,
        name = name,
        orderIndex = orderIndex,
        setGroups = setGroups
    )

    private fun PlannedSetGroupEntity.toDomain() = PlannedSetGroup(
        id = id,
        orderIndex = orderIndex,
        setsCount = setsCount,
        reps = reps,
        weight = weight
    )

    private fun ExerciseSessionEntity.toDomain() = ExerciseSession(
        id = id,
        plannedExerciseId = plannedExerciseId,
        startedAt = startedAt,
        finishedAt = finishedAt,
        isVoided = isVoided
    )

    private fun CategoryEntity.toDomain() = Category(id = id, name = name)

    private fun ExerciseCatalogEntity.toDomain() = ExerciseCatalogItem(id = id, name = name)
}
