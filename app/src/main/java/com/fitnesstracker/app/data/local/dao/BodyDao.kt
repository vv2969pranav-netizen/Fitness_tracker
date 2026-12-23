package com.fitnesstracker.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.fitnesstracker.app.data.local.entity.BodyMeasurementEntity
import com.fitnesstracker.app.data.local.entity.ProgressPhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyDao {
    // ── Measurements ────────────────────────────────────────────────────────

    @Query("SELECT * FROM body_measurements ORDER BY recordedAt DESC")
    fun observeAllMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY recordedAt DESC LIMIT 1")
    fun observeLatestMeasurement(): Flow<BodyMeasurementEntity?>

    @Query("SELECT * FROM body_measurements WHERE weightKg IS NOT NULL ORDER BY recordedAt DESC LIMIT 1")
    fun observeLatestWeight(): Flow<BodyMeasurementEntity?>

    @Query(
        """
        SELECT * FROM body_measurements
        WHERE weightKg IS NOT NULL
          AND recordedAt >= :sinceMillis
        ORDER BY recordedAt ASC
        """
    )
    fun observeWeightsSince(sinceMillis: Long): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements WHERE id = :id LIMIT 1")
    suspend fun getMeasurementById(id: Long): BodyMeasurementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: BodyMeasurementEntity): Long

    @Update
    suspend fun updateMeasurement(measurement: BodyMeasurementEntity)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurementById(id: Long)

    // ── Progress Photos ─────────────────────────────────────────────────────

    @Query("SELECT * FROM progress_photos ORDER BY recordedAt DESC")
    fun observeAllPhotos(): Flow<List<ProgressPhotoEntity>>

    @Query("SELECT * FROM progress_photos WHERE angleTag = :angleTag ORDER BY recordedAt DESC")
    fun observePhotosByAngle(angleTag: String): Flow<List<ProgressPhotoEntity>>

    @Query("SELECT * FROM progress_photos WHERE id = :id LIMIT 1")
    suspend fun getPhotoById(id: Long): ProgressPhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: ProgressPhotoEntity): Long

    @Update
    suspend fun updatePhoto(photo: ProgressPhotoEntity)

    @Query("DELETE FROM progress_photos WHERE id = :id")
    suspend fun deletePhotoById(id: Long)
}
