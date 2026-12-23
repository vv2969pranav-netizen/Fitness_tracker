package com.fitnesstracker.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.fitnesstracker.app.data.local.entity.ExerciseSetRecord
import com.fitnesstracker.app.data.local.entity.RoutineEntity
import com.fitnesstracker.app.data.local.entity.RoutineExerciseEntity
import com.fitnesstracker.app.data.local.entity.RoutineExerciseWithExercise
import com.fitnesstracker.app.data.local.entity.RoutineWithStats
import com.fitnesstracker.app.data.local.entity.SessionVolumeRow
import com.fitnesstracker.app.data.local.entity.WorkoutSessionEntity
import com.fitnesstracker.app.data.local.entity.WorkoutSessionWithStats
import com.fitnesstracker.app.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    // ── Routines ────────────────────────────────────────────────────────────

    @Query(
        """
        SELECT r.*,
               COUNT(re.id) AS exerciseCount,
               COALESCE(SUM(re.targetSets), 0) AS totalTargetSets
        FROM routines r
        LEFT JOIN routine_exercises re ON re.routineId = r.id
        GROUP BY r.id
        ORDER BY r.lastUsedAt DESC, r.createdAt DESC
        """
    )
    fun observeRoutinesWithStats(): Flow<List<RoutineWithStats>>

    @Query("SELECT * FROM routines WHERE id = :routineId LIMIT 1")
    fun observeRoutineById(routineId: Long): Flow<RoutineEntity?>

    @Query("SELECT * FROM routines WHERE id = :routineId LIMIT 1")
    suspend fun getRoutineById(routineId: Long): RoutineEntity?

    @Query(
        """
        SELECT re.*,
               e.name AS exerciseName,
               e.muscleGroup AS muscleGroup,
               e.equipment AS equipment,
               e.isCustom AS isCustom
        FROM routine_exercises re
        INNER JOIN exercises e ON e.id = re.exerciseId
        WHERE re.routineId = :routineId
        ORDER BY re.sortOrder ASC
        """
    )
    fun observeRoutineExercises(routineId: Long): Flow<List<RoutineExerciseWithExercise>>

    @Query(
        """
        SELECT re.*,
               e.name AS exerciseName,
               e.muscleGroup AS muscleGroup,
               e.equipment AS equipment,
               e.isCustom AS isCustom
        FROM routine_exercises re
        INNER JOIN exercises e ON e.id = re.exerciseId
        WHERE re.routineId = :routineId
        ORDER BY re.sortOrder ASC
        """
    )
    suspend fun getRoutineExercises(routineId: Long): List<RoutineExerciseWithExercise>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Query("UPDATE routines SET lastUsedAt = :lastUsedAt WHERE id = :routineId")
    suspend fun updateRoutineLastUsed(routineId: Long, lastUsedAt: Long)

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutineById(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercises(items: List<RoutineExerciseEntity>)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteRoutineExercises(routineId: Long)

    @Transaction
    suspend fun replaceRoutineExercises(routineId: Long, items: List<RoutineExerciseEntity>) {
        deleteRoutineExercises(routineId)
        if (items.isNotEmpty()) {
            insertRoutineExercises(items)
        }
    }

    // ── Workout Sessions ────────────────────────────────────────────────────

    @Query(
        """
        SELECT ws.*,
               COUNT(CASE WHEN s.isCompleted = 1 AND s.isWarmup = 0 THEN 1 END) AS completedSetCount,
               COALESCE(SUM(CASE WHEN s.isCompleted = 1 AND s.isWarmup = 0 THEN s.weightKg * s.reps ELSE 0 END), 0.0) AS totalVolumeKg,
               COUNT(CASE WHEN s.isCompleted = 1 AND s.isPr = 1 THEN 1 END) AS prCount
        FROM workout_sessions ws
        LEFT JOIN workout_sets s ON s.sessionId = ws.id
        WHERE ws.endedAt IS NULL
        GROUP BY ws.id
        ORDER BY ws.startedAt DESC
        LIMIT 1
        """
    )
    fun observeActiveSession(): Flow<WorkoutSessionWithStats?>

    @Query("SELECT * FROM workout_sessions WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveSession(): WorkoutSessionEntity?

    @Query(
        """
        SELECT ws.*,
               COUNT(CASE WHEN s.isCompleted = 1 AND s.isWarmup = 0 THEN 1 END) AS completedSetCount,
               COALESCE(SUM(CASE WHEN s.isCompleted = 1 AND s.isWarmup = 0 THEN s.weightKg * s.reps ELSE 0 END), 0.0) AS totalVolumeKg,
               COUNT(CASE WHEN s.isCompleted = 1 AND s.isPr = 1 THEN 1 END) AS prCount
        FROM workout_sessions ws
        LEFT JOIN workout_sets s ON s.sessionId = ws.id
        WHERE ws.endedAt IS NOT NULL
        GROUP BY ws.id
        ORDER BY ws.startedAt DESC
        LIMIT :limit
        """
    )
    fun observeCompletedSessions(limit: Int): Flow<List<WorkoutSessionWithStats>>

    @Query(
        """
        SELECT ws.*,
               COUNT(CASE WHEN s.isCompleted = 1 AND s.isWarmup = 0 THEN 1 END) AS completedSetCount,
               COALESCE(SUM(CASE WHEN s.isCompleted = 1 AND s.isWarmup = 0 THEN s.weightKg * s.reps ELSE 0 END), 0.0) AS totalVolumeKg,
               COUNT(CASE WHEN s.isCompleted = 1 AND s.isPr = 1 THEN 1 END) AS prCount
        FROM workout_sessions ws
        LEFT JOIN workout_sets s ON s.sessionId = ws.id
        WHERE ws.id = :sessionId
        GROUP BY ws.id
        LIMIT 1
        """
    )
    fun observeSessionWithStats(sessionId: Long): Flow<WorkoutSessionWithStats?>

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    // ── Workout Sets ────────────────────────────────────────────────────────

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY id ASC")
    fun observeSetsForSession(sessionId: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getSetsForSession(sessionId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE id = :setId LIMIT 1")
    suspend fun getSetById(setId: Long): WorkoutSetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteSetById(setId: Long)

    @Query("DELETE FROM workout_sets WHERE sessionId = :sessionId AND exerciseId = :exerciseId")
    suspend fun deleteSetsForExerciseInSession(sessionId: Long, exerciseId: Long)

    @Query(
        """
        SELECT ws.sessionId
        FROM workout_sets ws
        INNER JOIN workout_sessions s ON s.id = ws.sessionId
        WHERE ws.exerciseId = :exerciseId
          AND ws.isCompleted = 1
          AND s.endedAt IS NOT NULL
          AND s.id != :excludeSessionId
        ORDER BY s.startedAt DESC
        LIMIT 1
        """
    )
    suspend fun getLastCompletedSessionIdForExercise(
        exerciseId: Long,
        excludeSessionId: Long
    ): Long?

    @Query(
        """
        SELECT * FROM workout_sets
        WHERE sessionId = :sessionId
          AND exerciseId = :exerciseId
          AND isCompleted = 1
        ORDER BY setNumber ASC, id ASC
        """
    )
    suspend fun getCompletedSetsForExerciseInSession(
        sessionId: Long,
        exerciseId: Long
    ): List<WorkoutSetEntity>

    @Query(
        """
        SELECT ws.*
        FROM workout_sets ws
        INNER JOIN workout_sessions s ON s.id = ws.sessionId
        WHERE ws.exerciseId = :exerciseId
          AND ws.isCompleted = 1
          AND ws.isWarmup = 0
          AND s.endedAt IS NOT NULL
          AND ws.id != :excludeSetId
        """
    )
    suspend fun getHistoricalCompletedWorkingSets(
        exerciseId: Long,
        excludeSetId: Long
    ): List<WorkoutSetEntity>

    // ── Analytics / Aggregations ────────────────────────────────────────────

    @Query(
        """
        SELECT ws.id AS sessionId,
               ws.startedAt AS startedAt,
               COALESCE(SUM(CASE WHEN s.isCompleted = 1 AND s.isWarmup = 0 THEN s.weightKg * s.reps ELSE 0 END), 0.0) AS volumeKg
        FROM workout_sessions ws
        LEFT JOIN workout_sets s ON s.sessionId = ws.id
        WHERE ws.endedAt IS NOT NULL
          AND ws.startedAt >= :sinceMillis
        GROUP BY ws.id
        ORDER BY ws.startedAt ASC
        """
    )
    fun observeSessionVolumesSince(sinceMillis: Long): Flow<List<SessionVolumeRow>>

    @Query(
        """
        SELECT ws.id AS sessionId,
               ws.startedAt AS sessionStartedAt,
               s.weightKg AS weightKg,
               s.reps AS reps,
               s.isWarmup AS isWarmup,
               s.isCompleted AS isCompleted
        FROM workout_sets s
        INNER JOIN workout_sessions ws ON ws.id = s.sessionId
        WHERE s.exerciseId = :exerciseId
          AND s.isCompleted = 1
          AND s.isWarmup = 0
          AND ws.endedAt IS NOT NULL
          AND ws.startedAt >= :sinceMillis
        ORDER BY ws.startedAt ASC
        """
    )
    fun observeExerciseSetRecordsSince(
        exerciseId: Long,
        sinceMillis: Long
    ): Flow<List<ExerciseSetRecord>>
}
