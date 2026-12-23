package com.fitnesstracker.app.di

import android.content.Context
import androidx.room.Room
import com.fitnesstracker.app.data.local.FitnessDatabase
import com.fitnesstracker.app.data.local.dao.BodyDao
import com.fitnesstracker.app.data.local.dao.CardioDao
import com.fitnesstracker.app.data.local.dao.ExerciseDao
import com.fitnesstracker.app.data.local.dao.WorkoutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideFitnessDatabase(
        @ApplicationContext context: Context
    ): FitnessDatabase {
        return Room.databaseBuilder(
            context,
            FitnessDatabase::class.java,
            FitnessDatabase.DATABASE_NAME
        )
            .addCallback(FitnessDatabase.seedCallback)
            .build()
    }

    @Provides
    fun provideExerciseDao(database: FitnessDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun provideWorkoutDao(database: FitnessDatabase): WorkoutDao = database.workoutDao()

    @Provides
    fun provideCardioDao(database: FitnessDatabase): CardioDao = database.cardioDao()

    @Provides
    fun provideBodyDao(database: FitnessDatabase): BodyDao = database.bodyDao()
}
