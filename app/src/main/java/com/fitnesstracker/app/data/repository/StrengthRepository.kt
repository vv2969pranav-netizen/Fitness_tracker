package com.fitnesstracker.app.data.repository

import com.fitnesstracker.app.data.local.dao.ExerciseDao
import com.fitnesstracker.app.data.local.dao.WorkoutDao
import com.fitnesstracker.app.data.local.entity.ExerciseEntity
import com.fitnesstracker.app.data.local.entity.RoutineEntity
import com.fitnesstracker.app.data.local.entity.RoutineExerciseEntity
import com.fitnesstracker.app.data.local.entity.RoutineExerciseWithExercise
import com.fitnesstracker.app.data.local.entity.RoutineWithStats
import com.fitnesstracker.app.data.local.entity.WorkoutSessionEntity
import com.fitnesstracker.app.data.local.entity.WorkoutSessionWithStats
import com.fitnesstracker.app.data.local.entity.WorkoutSetEntity
import com.fitnesstracker.app.domain.calculator.OneRepMax
import com.fitnesstracker.app.domain.model.Equipment
import com.fitnesstracker.app.domain.model.Exercise
import com.fitnesstracker.app.domain.model.MuscleGroup
import com.fitnesstracker.app.domain.model.Routine
import com.fitnesstracker.app.domain.model.RoutineDetail
import com.fitnesstracker.app.domain.model.RoutineExerciseDetail
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.domain.model.TimeSeriesPoint
import com.fitnesstracker.app.domain.model.WeeklyBarPoint
import com.fitnesstracker.app.domain.model.WorkoutExerciseGroup
import com.fitnesstracker.app.domain.model.WorkoutSession
import com.fitnesstracker.app.domain.model.WorkoutSessionDetail
import com.fitnesstracker.app.domain.model.WorkoutSet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class RoutineExerciseInput(
    val exerciseId: Long,
    val targetSets: Int,
    val targetReps: Int
)

@Singleton
class StrengthRepository @Inject constructor(
    private val exerciseDao: ExerciseDao,
    private val workoutDao: WorkoutDao
) {
    // ── Exercises ───────────────────────────────────────────────────────────

    fun observeExercises(
        query: String = "",
        muscleGroup: MuscleGroup? = null
    ): Flow<List<Exercise>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty() && muscleGroup == null) {
            exerciseDao.observeAll().map { list -> list.map { it.toDomain() } }
        } else {
            exerciseDao.observeFiltered(trimmed, muscleGroup?.name)
                .map { list -> list.map { it.toDomain() } }
        }
    }

    suspend fun getExerciseById(id: Long): Exercise? = exerciseDao.getById(id)?.toDomain()

    suspend fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment
    ): Result<Exercise> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Exercise name is required"))
        }
        val existing = exerciseDao.getByName(trimmed)
        if (existing != null) {
            return Result.failure(IllegalStateException("Exercise already exists"))
        }
        val entity = ExerciseEntity(
            name = trimmed,
            muscleGroup = muscleGroup.name,
            equipment = equipment.name,
            isCustom = true
        )
        val id = exerciseDao.insert(entity)
        return Result.success(entity.copy(id = id).toDomain())
    }

    suspend fun deleteCustomExercise(exercise: Exercise): Boolean {
        if (!exercise.isCustom) return false
        exerciseDao.delete(exercise.toEntity())
        return true
    }

    // ── Routines ────────────────────────────────────────────────────────────

    fun observeRoutines(): Flow<List<Routine>> {
        return workoutDao.observeRoutinesWithStats().map { list -> list.map { it.toDomain() } }
    }

    fun observeRoutineDetail(routineId: Long): Flow<RoutineDetail?> {
        return combine(
            workoutDao.observeRoutineById(routineId),
            workoutDao.observeRoutineExercises(routineId)
        ) { routineEntity, items ->
            routineEntity ?: return@combine null
            val details = items.map { it.toDomain() }
            RoutineDetail(
                routine = Routine(
                    id = routineEntity.id,
                    name = routineEntity.name,
                    notes = routineEntity.notes,
                    createdAt = routineEntity.createdAt,
                    lastUsedAt = routineEntity.lastUsedAt,
                    exerciseCount = details.size,
                    totalTargetSets = details.sumOf { it.targetSets }
                ),
                exercises = details
            )
        }
    }

    suspend fun getRoutineDetail(routineId: Long): RoutineDetail? {
        val routineEntity = workoutDao.getRoutineById(routineId) ?: return null
        val details = workoutDao.getRoutineExercises(routineId).map { it.toDomain() }
        return RoutineDetail(
            routine = Routine(
                id = routineEntity.id,
                name = routineEntity.name,
                notes = routineEntity.notes,
                createdAt = routineEntity.createdAt,
                lastUsedAt = routineEntity.lastUsedAt,
                exerciseCount = details.size,
                totalTargetSets = details.sumOf { it.targetSets }
            ),
            exercises = details
        )
    }

    suspend fun saveRoutine(
        id: Long = 0L,
        name: String,
        notes: String = "",
        exercises: List<RoutineExerciseInput>
    ): Long {
        val now = System.currentTimeMillis()
        val cleanName = name.trim().ifEmpty { "Untitled Routine" }
        val routineId = if (id > 0L) {
            val existing = workoutDao.getRoutineById(id)
            if (existing != null) {
                workoutDao.updateRoutine(existing.copy(name = cleanName, notes = notes.trim()))
                id
            } else {
                workoutDao.insertRoutine(
                    RoutineEntity(name = cleanName, notes = notes.trim(), createdAt = now)
                )
            }
        } else {
            workoutDao.insertRoutine(
                RoutineEntity(name = cleanName, notes = notes.trim(), createdAt = now)
            )
        }

        val items = exercises.mapIndexed { index, input ->
            RoutineExerciseEntity(
                routineId = routineId,
                exerciseId = input.exerciseId,
                sortOrder = index,
                targetSets = input.targetSets.coerceAtLeast(1),
                targetReps = input.targetReps.coerceAtLeast(1)
            )
        }
        workoutDao.replaceRoutineExercises(routineId, items)
        return routineId
    }

    suspend fun deleteRoutine(routineId: Long) {
        workoutDao.deleteRoutineById(routineId)
    }

    // ── Workouts ────────────────────────────────────────────────────────────

    fun observeActiveSession(): Flow<WorkoutSession?> {
        return workoutDao.observeActiveSession().map { it?.toDomain() }
    }

    fun observeCompletedSessions(limit: Int = 50): Flow<List<WorkoutSession>> {
        return workoutDao.observeCompletedSessions(limit).map { list -> list.map { it.toDomain() } }
    }

    fun observeSessionDetail(sessionId: Long): Flow<WorkoutSessionDetail?> {
        if (sessionId <= 0L) return flowOf(null)
        return combine(
            workoutDao.observeSessionWithStats(sessionId),
            workoutDao.observeSetsForSession(sessionId)
        ) { sessionWithStats, setEntities ->
            sessionWithStats ?: return@combine null
            val orderedExerciseIds = setEntities.map { it.exerciseId }.distinct()
            val exerciseMap = if (orderedExerciseIds.isEmpty()) {
                emptyMap()
            } else {
                exerciseDao.getByIds(orderedExerciseIds).associate { it.id to it.toDomain() }
            }

            val groupedByExercise = setEntities.groupBy { it.exerciseId }
            val groups = orderedExerciseIds.mapNotNull { exerciseId ->
                val exercise = exerciseMap[exerciseId] ?: return@mapNotNull null
                val sets = groupedByExercise[exerciseId]
                    .orEmpty()
                    .sortedWith(compareBy({ it.setNumber }, { it.id }))
                    .map { it.toDomain() }
                val previousSets = getPreviousCompletedSets(exerciseId, excludeSessionId = sessionId)
                WorkoutExerciseGroup(
                    exercise = exercise,
                    sets = sets,
                    previousSets = previousSets
                )
            }

            WorkoutSessionDetail(
                session = sessionWithStats.toDomain(),
                exerciseGroups = groups
            )
        }
    }

    suspend fun startEmptyWorkout(name: String = "Workout"): Long {
        val existing = workoutDao.getActiveSession()
        if (existing != null) return existing.id
        return workoutDao.insertSession(
            WorkoutSessionEntity(
                routineId = null,
                name = name.trim().ifEmpty { "Workout" },
                startedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun startWorkoutFromRoutine(routineId: Long): Long {
        val existing = workoutDao.getActiveSession()
        if (existing != null) return existing.id

        val routine = workoutDao.getRoutineById(routineId) ?: return startEmptyWorkout()
        val now = System.currentTimeMillis()
        val sessionId = workoutDao.insertSession(
            WorkoutSessionEntity(
                routineId = routine.id,
                name = routine.name,
                startedAt = now
            )
        )
        workoutDao.updateRoutineLastUsed(routine.id, now)

        val routineExercises = workoutDao.getRoutineExercises(routineId)
        val initialSets = mutableListOf<WorkoutSetEntity>()
        for (item in routineExercises) {
            val prevSets = getPreviousCompletedSets(
                exerciseId = item.routineExercise.exerciseId,
                excludeSessionId = sessionId
            )
            val setCount = item.routineExercise.targetSets.coerceAtLeast(1)
            for (setIndex in 1..setCount) {
                val prevMatch = prevSets.getOrNull(setIndex - 1)
                initialSets.add(
                    WorkoutSetEntity(
                        sessionId = sessionId,
                        exerciseId = item.routineExercise.exerciseId,
                        setNumber = setIndex,
                        weightKg = prevMatch?.weightKg ?: 0.0,
                        reps = prevMatch?.reps ?: item.routineExercise.targetReps,
                        isWarmup = false,
                        isCompleted = false,
                        isPr = false
                    )
                )
            }
        }
        if (initialSets.isNotEmpty()) {
            workoutDao.insertSets(initialSets)
        }
        return sessionId
    }

    suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long): Long {
        val prevSets = getPreviousCompletedSets(exerciseId, excludeSessionId = sessionId)
        val firstPrev = prevSets.firstOrNull()
        val existingSets = workoutDao.getSetsForSession(sessionId).filter { it.exerciseId == exerciseId }
        val nextSetNumber = (existingSets.maxOfOrNull { it.setNumber } ?: 0) + 1
        return workoutDao.insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = exerciseId,
                setNumber = nextSetNumber,
                weightKg = firstPrev?.weightKg ?: 0.0,
                reps = firstPrev?.reps ?: 8,
                isWarmup = false,
                isCompleted = false,
                isPr = false
            )
        )
    }

    suspend fun removeExerciseFromSession(sessionId: Long, exerciseId: Long) {
        workoutDao.deleteSetsForExerciseInSession(sessionId, exerciseId)
    }

    suspend fun addSet(
        sessionId: Long,
        exerciseId: Long,
        weightKg: Double? = null,
        reps: Int? = null,
        isWarmup: Boolean = false
    ): Long {
        val existing = workoutDao.getSetsForSession(sessionId)
            .filter { it.exerciseId == exerciseId }
            .sortedBy { it.setNumber }
        val last = existing.lastOrNull()
        val nextNumber = (last?.setNumber ?: 0) + 1
        val prevFallback = if (last == null) {
            getPreviousCompletedSets(exerciseId, excludeSessionId = sessionId).getOrNull(nextNumber - 1)
        } else {
            null
        }
        return workoutDao.insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = exerciseId,
                setNumber = nextNumber,
                weightKg = (weightKg ?: last?.weightKg ?: prevFallback?.weightKg ?: 0.0).coerceAtLeast(0.0),
                reps = (reps ?: last?.reps ?: prevFallback?.reps ?: 8).coerceAtLeast(0),
                isWarmup = isWarmup,
                isCompleted = false,
                isPr = false
            )
        )
    }

    suspend fun updateSet(set: WorkoutSet) {
        workoutDao.updateSet(set.toEntity())
    }

    /**
     * Toggles completion for a set and evaluates Epley est. 1RM PR status against all
     * prior completed working sets for the same exercise (including earlier sets in the
     * current session).
     */
    suspend fun completeSet(
        setId: Long,
        weightKg: Double,
        reps: Int,
        rpe: Double? = null,
        isWarmup: Boolean = false,
        completed: Boolean = true
    ): WorkoutSet? {
        val current = workoutDao.getSetById(setId) ?: return null
        val sanitizedWeight = weightKg.coerceAtLeast(0.0)
        val sanitizedReps = reps.coerceAtLeast(0)

        val isPr = if (completed && !isWarmup && sanitizedWeight > 0.0 && sanitizedReps > 0) {
            val historicalBest = getHistoricalBestOneRepMax(
                exerciseId = current.exerciseId,
                excludeSetId = current.id,
                currentSessionId = current.sessionId
            )
            historicalBest > 0.0 && OneRepMax.isNewPr(sanitizedWeight, sanitizedReps, historicalBest)
        } else {
            false
        }

        val updated = current.copy(
            weightKg = sanitizedWeight,
            reps = sanitizedReps,
            rpe = rpe,
            isWarmup = isWarmup,
            isCompleted = completed,
            isPr = isPr,
            completedAt = if (completed) System.currentTimeMillis() else null
        )
        workoutDao.updateSet(updated)
        return updated.toDomain()
    }

    suspend fun deleteSet(setId: Long) {
        val target = workoutDao.getSetById(setId) ?: return
        workoutDao.deleteSetById(setId)
        val remaining = workoutDao.getSetsForSession(target.sessionId)
            .filter { it.exerciseId == target.exerciseId }
            .sortedWith(compareBy({ it.setNumber }, { it.id }))
        remaining.forEachIndexed { index, entity ->
            val expected = index + 1
            if (entity.setNumber != expected) {
                workoutDao.updateSet(entity.copy(setNumber = expected))
            }
        }
    }

    suspend fun updateSessionMetadata(sessionId: Long, name: String, notes: String) {
        val session = workoutDao.getSessionById(sessionId) ?: return
        workoutDao.updateSession(
            session.copy(
                name = name.trim().ifEmpty { session.name },
                notes = notes.trim()
            )
        )
    }

    suspend fun finishWorkout(sessionId: Long, endedAt: Long = System.currentTimeMillis()) {
        val session = workoutDao.getSessionById(sessionId) ?: return
        workoutDao.updateSession(session.copy(endedAt = endedAt))
        session.routineId?.let { routineId ->
            workoutDao.updateRoutineLastUsed(routineId, endedAt)
        }
    }

    suspend fun discardWorkout(sessionId: Long) {
        workoutDao.deleteSessionById(sessionId)
    }

    suspend fun getPreviousCompletedSets(
        exerciseId: Long,
        excludeSessionId: Long
    ): List<WorkoutSet> {
        val prevSessionId = workoutDao.getLastCompletedSessionIdForExercise(
            exerciseId = exerciseId,
            excludeSessionId = excludeSessionId
        ) ?: return emptyList()
        return workoutDao.getCompletedSetsForExerciseInSession(
            sessionId = prevSessionId,
            exerciseId = exerciseId
        ).map { it.toDomain() }
    }

    // ── Analytics ───────────────────────────────────────────────────────────

    fun observeWeeklyVolume(range: TimeRange): Flow<List<WeeklyBarPoint>> {
        val sinceMillis = range.startEpochMillis()
        return workoutDao.observeSessionVolumesSince(sinceMillis).map { rows ->
            val zone = ZoneId.systemDefault()
            rows.groupBy { row ->
                val date = Instant.ofEpochMilli(row.startedAt).atZone(zone).toLocalDate()
                date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }.entries
                .sortedBy { it.key }
                .map { (weekStart, weekRows) ->
                    WeeklyBarPoint(
                        weekStartMillis = weekStart.atStartOfDay(zone).toInstant().toEpochMilli(),
                        label = weekStart.format(WEEK_LABEL_FORMATTER),
                        value = weekRows.sumOf { it.volumeKg }
                    )
                }
        }
    }

    fun observeExerciseOneRepMaxSeries(
        exerciseId: Long,
        range: TimeRange
    ): Flow<List<TimeSeriesPoint>> {
        val sinceMillis = range.startEpochMillis()
        return workoutDao.observeExerciseSetRecordsSince(exerciseId, sinceMillis).map { records ->
            val zone = ZoneId.systemDefault()
            records.groupBy { it.sessionId }.values
                .mapNotNull { sessionRecords ->
                    val best = sessionRecords.maxOfOrNull {
                        OneRepMax.estimateEpley(it.weightKg, it.reps)
                    } ?: 0.0
                    if (best <= 0.0) return@mapNotNull null
                    val ts = sessionRecords.first().sessionStartedAt
                    val label = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
                        .format(DATE_LABEL_FORMATTER)
                    TimeSeriesPoint(timestampMillis = ts, value = best, label = label)
                }
                .sortedBy { it.timestampMillis }
        }
    }

    fun observeExerciseVolumeSeries(
        exerciseId: Long,
        range: TimeRange
    ): Flow<List<TimeSeriesPoint>> {
        val sinceMillis = range.startEpochMillis()
        return workoutDao.observeExerciseSetRecordsSince(exerciseId, sinceMillis).map { records ->
            val zone = ZoneId.systemDefault()
            records.groupBy { it.sessionId }.values
                .mapNotNull { sessionRecords ->
                    val volume = sessionRecords.sumOf { it.weightKg * it.reps }
                    if (volume <= 0.0) return@mapNotNull null
                    val ts = sessionRecords.first().sessionStartedAt
                    val label = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
                        .format(DATE_LABEL_FORMATTER)
                    TimeSeriesPoint(timestampMillis = ts, value = volume, label = label)
                }
                .sortedBy { it.timestampMillis }
        }
    }

    private suspend fun getHistoricalBestOneRepMax(
        exerciseId: Long,
        excludeSetId: Long,
        currentSessionId: Long
    ): Double {
        val priorCompleted = workoutDao.getHistoricalCompletedWorkingSets(exerciseId, excludeSetId)
        val sameSessionCompleted = workoutDao.getSetsForSession(currentSessionId)
            .filter {
                it.exerciseId == exerciseId &&
                    it.id != excludeSetId &&
                    it.isCompleted &&
                    !it.isWarmup
            }
        return (priorCompleted + sameSessionCompleted).maxOfOrNull {
            OneRepMax.estimateEpley(it.weightKg, it.reps)
        } ?: 0.0
    }

    companion object {
        private val WEEK_LABEL_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.US)
        private val DATE_LABEL_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.US)
    }
}

private fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    muscleGroup = MuscleGroup.fromName(muscleGroup),
    equipment = Equipment.fromName(equipment),
    isCustom = isCustom
)

private fun Exercise.toEntity() = ExerciseEntity(
    id = id,
    name = name,
    muscleGroup = muscleGroup.name,
    equipment = equipment.name,
    isCustom = isCustom
)

private fun RoutineWithStats.toDomain() = Routine(
    id = routine.id,
    name = routine.name,
    notes = routine.notes,
    createdAt = routine.createdAt,
    lastUsedAt = routine.lastUsedAt,
    exerciseCount = exerciseCount,
    totalTargetSets = totalTargetSets
)

private fun RoutineExerciseWithExercise.toDomain() = RoutineExerciseDetail(
    id = routineExercise.id,
    routineId = routineExercise.routineId,
    exercise = Exercise(
        id = routineExercise.exerciseId,
        name = exerciseName,
        muscleGroup = MuscleGroup.fromName(muscleGroup),
        equipment = Equipment.fromName(equipment),
        isCustom = isCustom
    ),
    sortOrder = routineExercise.sortOrder,
    targetSets = routineExercise.targetSets,
    targetReps = routineExercise.targetReps
)

private fun WorkoutSessionWithStats.toDomain() = WorkoutSession(
    id = session.id,
    routineId = session.routineId,
    name = session.name,
    startedAt = session.startedAt,
    endedAt = session.endedAt,
    notes = session.notes,
    completedSetCount = completedSetCount,
    totalVolumeKg = totalVolumeKg,
    prCount = prCount
)

private fun WorkoutSetEntity.toDomain() = WorkoutSet(
    id = id,
    sessionId = sessionId,
    exerciseId = exerciseId,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    rpe = rpe,
    isWarmup = isWarmup,
    isCompleted = isCompleted,
    isPr = isPr,
    completedAt = completedAt
)

private fun WorkoutSet.toEntity() = WorkoutSetEntity(
    id = id,
    sessionId = sessionId,
    exerciseId = exerciseId,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    rpe = rpe,
    isWarmup = isWarmup,
    isCompleted = isCompleted,
    isPr = isPr,
    completedAt = completedAt
)
