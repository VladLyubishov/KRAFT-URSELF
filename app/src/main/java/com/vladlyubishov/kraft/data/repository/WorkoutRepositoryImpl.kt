package com.vladlyubishov.kraft.data.repository

import androidx.room.withTransaction
import com.vladlyubishov.kraft.data.db.AppDatabase
import com.vladlyubishov.kraft.data.db.CategoryDao
import com.vladlyubishov.kraft.data.db.ExerciseCatalogDao
import com.vladlyubishov.kraft.data.db.ExerciseSessionDao
import com.vladlyubishov.kraft.data.db.PlannedExerciseDao
import com.vladlyubishov.kraft.data.db.PlannedSetGroupDao
import com.vladlyubishov.kraft.data.db.WorkoutDao
import com.vladlyubishov.kraft.data.entity.CategoryEntity
import com.vladlyubishov.kraft.data.entity.ExerciseCatalogEntity
import com.vladlyubishov.kraft.data.entity.ExerciseSessionEntity
import com.vladlyubishov.kraft.data.entity.PlannedExerciseEntity
import com.vladlyubishov.kraft.data.entity.PlannedSetGroupEntity
import com.vladlyubishov.kraft.data.entity.WorkoutEntity
import com.vladlyubishov.kraft.domain.model.BackupLimits
import com.vladlyubishov.kraft.domain.model.Category
import com.vladlyubishov.kraft.domain.model.DayWorkoutSummary
import com.vladlyubishov.kraft.domain.model.ExerciseCatalogItem
import com.vladlyubishov.kraft.domain.model.ExerciseSession
import com.vladlyubishov.kraft.domain.model.ExerciseStatus
import com.vladlyubishov.kraft.domain.model.ImportResult
import com.vladlyubishov.kraft.domain.model.PlannedExercise
import com.vladlyubishov.kraft.domain.model.PlannedExerciseDraft
import com.vladlyubishov.kraft.domain.model.PlannedSetGroup
import com.vladlyubishov.kraft.domain.model.SavePlanResult
import com.vladlyubishov.kraft.domain.model.StartWorkoutResult
import com.vladlyubishov.kraft.domain.model.Workout
import com.vladlyubishov.kraft.domain.model.WorkoutStatus
import com.vladlyubishov.kraft.domain.usecase.ExerciseProgressionUseCase
import com.vladlyubishov.kraft.domain.usecase.WorkoutPlanValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class WorkoutRepositoryImpl(
    private val database: AppDatabase,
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

    override suspend fun addCategory(name: String): Boolean = categoryDao.ensureExists(name)

    override suspend fun renameCategory(id: Long, newName: String): Boolean =
        categoryDao.rename(id, newName)

    override suspend fun deleteCategory(id: Long) {
        categoryDao.delete(id)
    }

    override fun observeExerciseSuggestions(): Flow<List<String>> =
        exerciseCatalogDao.observeAll().map { list -> list.map { it.name } }

    override fun observeExerciseCatalog(): Flow<List<ExerciseCatalogItem>> =
        exerciseCatalogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addExerciseCatalogItem(name: String): Boolean =
        exerciseCatalogDao.ensureExists(name)

    override suspend fun renameExerciseCatalogItem(id: Long, newName: String): Boolean =
        exerciseCatalogDao.rename(id, newName)

    override suspend fun deleteExerciseCatalogItem(id: Long) {
        exerciseCatalogDao.deleteById(id)
    }

    override suspend fun getWorkout(date: LocalDate): Workout? =
        workoutDao.getByDate(date.toEpochDay())?.toDomain()

    override suspend fun getOrCreateWorkout(date: LocalDate): Workout {
        val epochDay = date.toEpochDay()
        workoutDao.getByDate(epochDay)?.let { return it.toDomain() }

        val insertedId = workoutDao.insert(
            WorkoutEntity(date = epochDay, status = WorkoutStatus.PLANNED.name)
        )
        val entity = if (insertedId == -1L) {
            workoutDao.getByDate(epochDay)
        } else {
            workoutDao.getById(insertedId)
        }
        return requireNotNull(entity) { "Could not create workout for $date" }.toDomain()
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
                    if (row == null || row.categoryName.isBlank()) {
                        summaries += DayWorkoutSummary(
                            date = date,
                            categoryName = "",
                            status = WorkoutStatus.PLANNED,
                            totalVolume = 0.0,
                            previousVolume = null
                        )
                    } else {
                        val status = WorkoutStatus.fromStorage(row.status)
                        // "vs прошлый раз" is meaningful only for completed workouts; a planned
                        // or in-progress workout must not become the baseline for the next one.
                        val previous = if (status == WorkoutStatus.FINISHED) {
                            workoutDao.getPreviousVolumeByCategory(row.categoryName, row.date)
                        } else {
                            null
                        }
                        summaries += DayWorkoutSummary(
                            date = date,
                            categoryName = row.categoryName,
                            status = status,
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

    override suspend fun savePlan(
        workoutId: Long,
        categoryName: String,
        exercises: List<PlannedExerciseDraft>
    ): SavePlanResult {
        val trimmedCategory = categoryName.trim()
        val normalizedExercises = exercises
            .map { it.copy(name = it.name.trim()) }
            .filter { it.name.isNotEmpty() }

        if (WorkoutPlanValidator.validate(trimmedCategory, normalizedExercises) != null) {
            return SavePlanResult.INVALID
        }

        return database.withTransaction {
            val workout = workoutDao.getById(workoutId) ?: return@withTransaction SavePlanResult.LOCKED
            val historyExists = exerciseSessionDao.countByWorkout(workoutId) > 0
            if (WorkoutStatus.fromStorage(workout.status) != WorkoutStatus.PLANNED || historyExists) {
                // The plan owns exercise ids; recreating it cascades into exercise_sessions.
                // Once a workout has started, editing the plan is forbidden.
                return@withTransaction SavePlanResult.LOCKED
            }

            workoutDao.updateCategoryName(workoutId, trimmedCategory)
            categoryDao.ensureExists(trimmedCategory)
            normalizedExercises.forEach { exerciseCatalogDao.ensureExists(it.name) }

            plannedExerciseDao.deleteByWorkout(workoutId)
            val exerciseIds = plannedExerciseDao.insertAll(
                normalizedExercises.mapIndexed { index, draft ->
                    PlannedExerciseEntity(workoutId = workoutId, name = draft.name, orderIndex = index)
                }
            )
            val setGroups = normalizedExercises.flatMapIndexed { exerciseIndex, draft ->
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
            SavePlanResult.SUCCESS
        }
    }

    override suspend fun startWorkout(workoutId: Long): StartWorkoutResult =
        database.withTransaction {
            val workout = workoutDao.getById(workoutId)
                ?: return@withTransaction StartWorkoutResult.NOT_FOUND
            val status = WorkoutStatus.fromStorage(workout.status)
            if (status == WorkoutStatus.FINISHED) {
                return@withTransaction StartWorkoutResult.FINISHED
            }

            // Only one workout can be in progress: the foreground timer service handles one
            // id, and two running stopwatches would fight over the same notification. The
            // check and the update share a transaction so two fast taps cannot both pass it.
            if (status == WorkoutStatus.PLANNED &&
                workoutDao.getOtherInProgress(workoutId) != null
            ) {
                return@withTransaction StartWorkoutResult.ANOTHER_ACTIVE
            }

            // Resuming an active workout must keep its original start so the stopwatch does
            // not jump back to zero when the user re-enters the session screen.
            val startedAt = if (status == WorkoutStatus.IN_PROGRESS) {
                workout.startedAt ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
            if (workoutDao.start(workoutId, WorkoutStatus.IN_PROGRESS.name, startedAt) > 0) {
                StartWorkoutResult.STARTED
            } else {
                StartWorkoutResult.NOT_FOUND
            }
        }

    override suspend fun finishWorkout(workoutId: Long) {
        database.withTransaction {
            val workout = workoutDao.getById(workoutId) ?: return@withTransaction
            if (WorkoutStatus.fromStorage(workout.status) != WorkoutStatus.IN_PROGRESS) {
                return@withTransaction
            }
            val finishedAt = System.currentTimeMillis()
            // A workout must not stay FINISHED with an exercise still marked "in progress".
            exerciseSessionDao.finishAllOpen(workoutId, finishedAt)
            workoutDao.finish(workoutId, WorkoutStatus.FINISHED.name, finishedAt)
        }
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
        exerciseSessionDao.beginIfNotOpen(
            ExerciseSessionEntity(plannedExerciseId = draft.plannedExerciseId, startedAt = draft.startedAt)
        )
    }

    override suspend fun finishExercise(workoutId: Long, plannedExerciseId: Long) {
        // Idempotent: a double tap must not throw NoSuchElementException.
        val open = exerciseSessionDao.getOpenSession(plannedExerciseId) ?: return
        val finished = progression.finishExercise(open.toDomain())
        exerciseSessionDao.finish(finished.id, finished.finishedAt ?: return)
        finishWorkoutIfAllCompleted(workoutId)
    }

    override suspend fun redoExercise(workoutId: Long, plannedExerciseId: Long): Boolean =
        database.withTransaction {
            val workout = workoutDao.getById(workoutId) ?: return@withTransaction false
            if (WorkoutStatus.fromStorage(workout.status) == WorkoutStatus.PLANNED) {
                return@withTransaction true
            }
            val target = exerciseSessionDao.getLatestCompletedSession(plannedExerciseId)
                ?: return@withTransaction true
            val currentOpen = exerciseSessionDao.getAnyOpenSession(workoutId)
            val result = progression.redoExercise(target.toDomain(), currentOpen?.toDomain())

            if (WorkoutStatus.fromStorage(workout.status) == WorkoutStatus.FINISHED) {
                if (workoutDao.getOtherInProgress(workoutId) != null) {
                    return@withTransaction false
                }
                // Resume the stopwatch at the elapsed time it had when the workout finished,
                // instead of showing days of wall-clock time for an old workout.
                val previousElapsed = if (workout.finishedAt != null && workout.startedAt != null) {
                    (workout.finishedAt - workout.startedAt).coerceAtLeast(0L)
                } else {
                    0L
                }
                val resumedStartedAt = (result.newSession.startedAt - previousElapsed).coerceAtLeast(0L)
                workoutDao.reopen(workoutId, WorkoutStatus.IN_PROGRESS.name, resumedStartedAt)
            }

            exerciseSessionDao.redo(
                result.voidedSessionIds,
                ExerciseSessionEntity(
                    plannedExerciseId = result.newSession.plannedExerciseId,
                    startedAt = result.newSession.startedAt
                )
            )
            true
        }

    override suspend fun exportData(): String = database.withTransaction {
        val workouts = workoutDao.getAll()
        val exercises = plannedExerciseDao.getAll()
        val setGroups = plannedSetGroupDao.getAll()
        val sessions = exerciseSessionDao.getAll()
        val categories = categoryDao.getAll()
        val catalog = exerciseCatalogDao.getAll()

        JSONObject()
            .put("format", BACKUP_FORMAT)
            .put("exportedAt", System.currentTimeMillis())
            .put("categories", JSONArray().apply {
                categories.forEach { category ->
                    put(
                        JSONObject()
                            .put("id", category.id)
                            .put("name", category.name)
                    )
                }
            })
            .put("exerciseCatalog", JSONArray().apply {
                catalog.forEach { item ->
                    put(
                        JSONObject()
                            .put("id", item.id)
                            .put("name", item.name)
                    )
                }
            })
            .put("workouts", JSONArray().apply {
                workouts.forEach { workout ->
                    put(
                        JSONObject()
                            .put("id", workout.id)
                            .put("date", workout.date)
                            .put("categoryName", workout.categoryName)
                            .put("status", workout.status)
                            .put("startedAt", workout.startedAt ?: JSONObject.NULL)
                            .put("finishedAt", workout.finishedAt ?: JSONObject.NULL)
                    )
                }
            })
            .put("plannedExercises", JSONArray().apply {
                exercises.forEach { exercise ->
                    put(
                        JSONObject()
                            .put("id", exercise.id)
                            .put("workoutId", exercise.workoutId)
                            .put("name", exercise.name)
                            .put("orderIndex", exercise.orderIndex)
                    )
                }
            })
            .put("plannedSetGroups", JSONArray().apply {
                setGroups.forEach { group ->
                    put(
                        JSONObject()
                            .put("id", group.id)
                            .put("plannedExerciseId", group.plannedExerciseId)
                            .put("orderIndex", group.orderIndex)
                            .put("setsCount", group.setsCount)
                            .put("reps", group.reps)
                            .put("weight", group.weight)
                    )
                }
            })
            .put("exerciseSessions", JSONArray().apply {
                sessions.forEach { session ->
                    put(
                        JSONObject()
                            .put("id", session.id)
                            .put("plannedExerciseId", session.plannedExerciseId)
                            .put("startedAt", session.startedAt)
                            .put("finishedAt", session.finishedAt ?: JSONObject.NULL)
                            .put("isVoided", session.isVoided)
                    )
                }
            })
            .toString(2)
    }

    override suspend fun importData(json: String): ImportResult {
        if (json.length > BackupLimits.MAX_CHARS) return ImportResult.INVALID
        val backup = try {
            parseBackup(json)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ImportResult.INVALID
        }

        return try {
            database.withTransaction {
                // Deleting workouts cascades into exercises, set groups and sessions.
                workoutDao.deleteAll()
                categoryDao.deleteAll()
                exerciseCatalogDao.deleteAll()

                if (backup.categories.isNotEmpty()) categoryDao.insertAll(backup.categories)
                if (backup.catalog.isNotEmpty()) exerciseCatalogDao.insertAll(backup.catalog)
                if (backup.workouts.isNotEmpty()) workoutDao.insertAll(backup.workouts)
                if (backup.exercises.isNotEmpty()) plannedExerciseDao.insertAll(backup.exercises)
                if (backup.setGroups.isNotEmpty()) plannedSetGroupDao.insertAll(backup.setGroups)
                if (backup.sessions.isNotEmpty()) exerciseSessionDao.insertAll(backup.sessions)
            }
            ImportResult.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // withTransaction rolls the deletes and inserts back.
            ImportResult.INVALID
        }
    }

    private data class Backup(
        val categories: List<CategoryEntity>,
        val catalog: List<ExerciseCatalogEntity>,
        val workouts: List<WorkoutEntity>,
        val exercises: List<PlannedExerciseEntity>,
        val setGroups: List<PlannedSetGroupEntity>,
        val sessions: List<ExerciseSessionEntity>
    )

    private fun parseBackup(json: String): Backup {
        val root = JSONObject(json)
        require(root.getInt("format") == BACKUP_FORMAT) { "Unsupported backup format" }

        val categories = root.optJSONArray("categories").objects().map { item ->
            CategoryEntity(id = item.getLong("id"), name = item.getString("name"))
        }
        val catalog = root.optJSONArray("exerciseCatalog").objects().map { item ->
            ExerciseCatalogEntity(id = item.getLong("id"), name = item.getString("name"))
        }
        val workouts = root.optJSONArray("workouts").objects().map { item ->
            WorkoutEntity(
                id = item.getLong("id"),
                date = item.getLong("date"),
                categoryName = item.optString("categoryName", ""),
                status = WorkoutStatus.fromStorage(item.getString("status")).name,
                startedAt = item.nullableLong("startedAt"),
                finishedAt = item.nullableLong("finishedAt")
            )
        }
        val exercises = root.optJSONArray("plannedExercises").objects().map { item ->
            PlannedExerciseEntity(
                id = item.getLong("id"),
                workoutId = item.getLong("workoutId"),
                name = item.getString("name"),
                orderIndex = item.optInt("orderIndex", 0)
            )
        }
        val setGroups = root.optJSONArray("plannedSetGroups").objects().map { item ->
            PlannedSetGroupEntity(
                id = item.getLong("id"),
                plannedExerciseId = item.getLong("plannedExerciseId"),
                orderIndex = item.optInt("orderIndex", 0),
                setsCount = item.getInt("setsCount"),
                reps = item.getInt("reps"),
                weight = item.getDouble("weight")
            )
        }
        val sessions = root.optJSONArray("exerciseSessions").objects().map { item ->
            ExerciseSessionEntity(
                id = item.getLong("id"),
                plannedExerciseId = item.getLong("plannedExerciseId"),
                startedAt = item.getLong("startedAt"),
                finishedAt = item.nullableLong("finishedAt"),
                isVoided = item.optBoolean("isVoided", false)
            )
        }
        return Backup(categories, catalog, workouts, exercises, setGroups, sessions)
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun JSONObject.nullableLong(key: String): Long? =
        if (isNull(key)) null else getLong(key)

    private suspend fun finishWorkoutIfAllCompleted(workoutId: Long) {
        val exerciseIds = plannedExerciseDao.observeByWorkout(workoutId).first().map { it.id }
        if (exerciseIds.isEmpty()) return
        val sessionsByExercise = exerciseSessionDao.observeByWorkout(workoutId).first()
            .map { it.toDomain() }
            .groupBy { it.plannedExerciseId }
        val allCompleted = exerciseIds.all { id ->
            progression.statusOf(sessionsByExercise[id].orEmpty()) is ExerciseStatus.Completed
        }
        if (!allCompleted) return

        val workout = workoutDao.getById(workoutId) ?: return
        if (WorkoutStatus.fromStorage(workout.status) != WorkoutStatus.FINISHED) {
            workoutDao.finish(workoutId, WorkoutStatus.FINISHED.name, System.currentTimeMillis())
        }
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
        status = WorkoutStatus.fromStorage(status),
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

    private companion object {
        const val BACKUP_FORMAT = 1
    }
}
