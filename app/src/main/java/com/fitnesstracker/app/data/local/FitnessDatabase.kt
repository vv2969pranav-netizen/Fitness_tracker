package com.fitnesstracker.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitnesstracker.app.data.local.dao.BodyDao
import com.fitnesstracker.app.data.local.dao.CardioDao
import com.fitnesstracker.app.data.local.dao.ExerciseDao
import com.fitnesstracker.app.data.local.dao.WorkoutDao
import com.fitnesstracker.app.data.local.entity.BodyMeasurementEntity
import com.fitnesstracker.app.data.local.entity.CardioPointEntity
import com.fitnesstracker.app.data.local.entity.CardioSessionEntity
import com.fitnesstracker.app.data.local.entity.CardioSplitEntity
import com.fitnesstracker.app.data.local.entity.ExerciseEntity
import com.fitnesstracker.app.data.local.entity.ProgressPhotoEntity
import com.fitnesstracker.app.data.local.entity.RoutineEntity
import com.fitnesstracker.app.data.local.entity.RoutineExerciseEntity
import com.fitnesstracker.app.data.local.entity.WorkoutSessionEntity
import com.fitnesstracker.app.data.local.entity.WorkoutSetEntity

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        CardioSessionEntity::class,
        CardioPointEntity::class,
        CardioSplitEntity::class,
        BodyMeasurementEntity::class,
        ProgressPhotoEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FitnessDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun cardioDao(): CardioDao
    abstract fun bodyDao(): BodyDao

    companion object {
        const val DATABASE_NAME = "fitness_tracker.db"

        /**
         * Deadlock-free synchronous pre-population callback invoked when the database
         * is created for the first time.
         */
        val seedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.beginTransaction()
                try {
                    val sql = """
                        INSERT OR IGNORE INTO exercises (name, muscleGroup, equipment, isCustom)
                        VALUES (?, ?, ?, 0)
                    """.trimIndent()
                    for (exercise in SeedExercises.all) {
                        db.execSQL(
                            sql,
                            arrayOf(
                                exercise.name,
                                exercise.muscleGroup.name,
                                exercise.equipment.name
                            )
                        )
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
    }
}
