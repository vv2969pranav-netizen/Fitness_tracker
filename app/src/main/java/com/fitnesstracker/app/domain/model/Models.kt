package com.fitnesstracker.app.domain.model

import com.fitnesstracker.app.domain.calculator.OneRepMax

data class UserSettings(
    val startTab: AppTab = AppTab.TODAY,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val defaultRestSeconds: Int = DEFAULT_REST_SECONDS
) {
    companion object {
        const val DEFAULT_REST_SECONDS = 90
    }
}

data class Exercise(
    val id: Long,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    val isCustom: Boolean = false
)

data class Routine(
    val id: Long,
    val name: String,
    val notes: String = "",
    val createdAt: Long,
    val lastUsedAt: Long = 0L,
    val exerciseCount: Int = 0,
    val totalTargetSets: Int = 0
)

data class RoutineExerciseDetail(
    val id: Long,
    val routineId: Long,
    val exercise: Exercise,
    val sortOrder: Int,
    val targetSets: Int,
    val targetReps: Int
)

data class RoutineDetail(
    val routine: Routine,
    val exercises: List<RoutineExerciseDetail>
)

data class WorkoutSession(
    val id: Long,
    val routineId: Long? = null,
    val name: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val notes: String = "",
    val completedSetCount: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val prCount: Int = 0
) {
    val isInProgress: Boolean
        get() = endedAt == null

    fun durationMs(nowMillis: Long = System.currentTimeMillis()): Long {
        val end = endedAt ?: nowMillis
        return (end - startedAt).coerceAtLeast(0L)
    }
}

data class WorkoutSet(
    val id: Long,
    val sessionId: Long,
    val exerciseId: Long,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val rpe: Double? = null,
    val isWarmup: Boolean = false,
    val isCompleted: Boolean = false,
    val isPr: Boolean = false,
    val completedAt: Long? = null
) {
    val estimatedOneRepMaxKg: Double
        get() = if (isWarmup) 0.0 else OneRepMax.estimateEpley(weightKg, reps)

    val volumeKg: Double
        get() = if (isWarmup || !isCompleted) 0.0 else weightKg * reps
}

data class WorkoutExerciseGroup(
    val exercise: Exercise,
    val sets: List<WorkoutSet>,
    val previousSets: List<WorkoutSet> = emptyList()
)

data class WorkoutSessionDetail(
    val session: WorkoutSession,
    val exerciseGroups: List<WorkoutExerciseGroup>
)

data class CardioSession(
    val id: Long,
    val activityType: CardioActivityType,
    val isGps: Boolean,
    val startedAt: Long,
    val durationMs: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double = 0.0,
    val avgPaceSecPerKm: Int = 0,
    val notes: String = ""
)

data class CardioPoint(
    val id: Long = 0L,
    val sessionId: Long = 0L,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val timestamp: Long
)

data class CardioSplit(
    val id: Long = 0L,
    val sessionId: Long = 0L,
    val splitIndex: Int,
    val distanceMeters: Double,
    val durationMs: Long,
    val paceSecPerKm: Int
)

data class CardioSessionDetail(
    val session: CardioSession,
    val points: List<CardioPoint>,
    val splits: List<CardioSplit>
)

data class BodyMeasurement(
    val id: Long,
    val recordedAt: Long,
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armLeftCm: Double? = null,
    val armRightCm: Double? = null,
    val thighCm: Double? = null,
    val notes: String = ""
)

data class ProgressPhoto(
    val id: Long,
    val recordedAt: Long,
    val relativePath: String,
    val angleTag: PhotoAngle,
    val weightKgAtCapture: Double? = null,
    val notes: String = ""
)

data class TimeSeriesPoint(
    val timestampMillis: Long,
    val value: Double,
    val label: String = ""
)

data class WeeklyBarPoint(
    val weekStartMillis: Long,
    val label: String,
    val value: Double
)
