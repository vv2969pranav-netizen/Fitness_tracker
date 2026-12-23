package com.fitnesstracker.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["muscleGroup"])
    ]
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val isCustom: Boolean = false
)

@Entity(
    tableName = "routines",
    indices = [
        Index(value = ["lastUsedAt"])
    ]
)
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val notes: String = "",
    val createdAt: Long,
    val lastUsedAt: Long = 0L
)

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["routineId"]),
        Index(value = ["exerciseId"])
    ]
)
data class RoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val routineId: Long,
    val exerciseId: Long,
    val sortOrder: Int,
    val targetSets: Int,
    val targetReps: Int
)

@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["routineId"]),
        Index(value = ["startedAt"]),
        Index(value = ["endedAt"])
    ]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val routineId: Long? = null,
    val name: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val notes: String = ""
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["exerciseId"]),
        Index(value = ["completedAt"])
    ]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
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
)

@Entity(
    tableName = "cardio_sessions",
    indices = [
        Index(value = ["startedAt"])
    ]
)
data class CardioSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val activityType: String,
    val isGps: Boolean,
    val startedAt: Long,
    val durationMs: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double = 0.0,
    val avgPaceSecPerKm: Int = 0,
    val notes: String = ""
)

@Entity(
    tableName = "cardio_points",
    foreignKeys = [
        ForeignKey(
            entity = CardioSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"])
    ]
)
data class CardioPointEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sessionId: Long,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val timestamp: Long
)

@Entity(
    tableName = "cardio_splits",
    foreignKeys = [
        ForeignKey(
            entity = CardioSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"])
    ]
)
data class CardioSplitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sessionId: Long,
    val splitIndex: Int,
    val distanceMeters: Double,
    val durationMs: Long,
    val paceSecPerKm: Int
)

@Entity(
    tableName = "body_measurements",
    indices = [
        Index(value = ["recordedAt"])
    ]
)
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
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

@Entity(
    tableName = "progress_photos",
    indices = [
        Index(value = ["recordedAt"]),
        Index(value = ["angleTag"])
    ]
)
data class ProgressPhotoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val recordedAt: Long,
    val relativePath: String,
    val angleTag: String,
    val weightKgAtCapture: Double? = null,
    val notes: String = ""
)

/** Room projection combining a routine with its exercise count and target set count. */
data class RoutineWithStats(
    @Embedded val routine: RoutineEntity,
    val exerciseCount: Int,
    val totalTargetSets: Int
)

/** Room projection combining a routine_exercise row with its exercise details. */
data class RoutineExerciseWithExercise(
    @Embedded val routineExercise: RoutineExerciseEntity,
    val exerciseName: String,
    val muscleGroup: String,
    val equipment: String,
    val isCustom: Boolean
)

/** Room projection combining a workout session with completed set aggregates. */
data class WorkoutSessionWithStats(
    @Embedded val session: WorkoutSessionEntity,
    val completedSetCount: Int,
    val totalVolumeKg: Double,
    val prCount: Int
)

/** Room projection for per-session training volume aggregation. */
data class SessionVolumeRow(
    val sessionId: Long,
    val startedAt: Long,
    val volumeKg: Double
)

/** Room projection for exercise trend calculation. */
data class ExerciseSetRecord(
    val sessionId: Long,
    val sessionStartedAt: Long,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean,
    val isCompleted: Boolean
)

/** Room projection for cardio distance aggregation over time. */
data class CardioDistanceRow(
    val startedAt: Long,
    val distanceMeters: Double
)
