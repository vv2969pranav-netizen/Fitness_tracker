package com.fitnesstracker.app.data.repository

import android.net.Uri
import com.fitnesstracker.app.data.local.dao.BodyDao
import com.fitnesstracker.app.data.local.entity.BodyMeasurementEntity
import com.fitnesstracker.app.data.local.entity.ProgressPhotoEntity
import com.fitnesstracker.app.data.storage.PhotoStorage
import com.fitnesstracker.app.domain.model.BodyMeasurement
import com.fitnesstracker.app.domain.model.PhotoAngle
import com.fitnesstracker.app.domain.model.ProgressPhoto
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.domain.model.TimeSeriesPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BodyRepository @Inject constructor(
    private val bodyDao: BodyDao,
    private val photoStorage: PhotoStorage
) {
    // ── Body Measurements ───────────────────────────────────────────────────

    fun observeMeasurements(): Flow<List<BodyMeasurement>> {
        return bodyDao.observeAllMeasurements().map { list -> list.map { it.toDomain() } }
    }

    fun observeLatestMeasurement(): Flow<BodyMeasurement?> {
        return bodyDao.observeLatestMeasurement().map { it?.toDomain() }
    }

    fun observeLatestWeight(): Flow<BodyMeasurement?> {
        return bodyDao.observeLatestWeight().map { it?.toDomain() }
    }

    fun observeWeightSeries(range: TimeRange): Flow<List<TimeSeriesPoint>> {
        val sinceMillis = range.startEpochMillis()
        return bodyDao.observeWeightsSince(sinceMillis).map { rows ->
            val zone = ZoneId.systemDefault()
            rows.mapNotNull { row ->
                val weight = row.weightKg ?: return@mapNotNull null
                val label = Instant.ofEpochMilli(row.recordedAt).atZone(zone).toLocalDate()
                    .format(DATE_LABEL_FORMATTER)
                TimeSeriesPoint(
                    timestampMillis = row.recordedAt,
                    value = weight,
                    label = label
                )
            }
        }
    }

    suspend fun saveMeasurement(measurement: BodyMeasurement): Long {
        val entity = measurement.toEntity()
        return if (entity.id > 0L) {
            bodyDao.updateMeasurement(entity)
            entity.id
        } else {
            bodyDao.insertMeasurement(entity)
        }
    }

    suspend fun deleteMeasurement(id: Long) {
        bodyDao.deleteMeasurementById(id)
    }

    // ── Progress Photos ─────────────────────────────────────────────────────

    fun observePhotos(angleFilter: PhotoAngle? = null): Flow<List<ProgressPhoto>> {
        val source = if (angleFilter == null) {
            bodyDao.observeAllPhotos()
        } else {
            bodyDao.observePhotosByAngle(angleFilter.name)
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    suspend fun getPhotoById(id: Long): ProgressPhoto? = bodyDao.getPhotoById(id)?.toDomain()

    suspend fun addPhoto(
        relativePath: String,
        angleTag: PhotoAngle,
        recordedAt: Long = System.currentTimeMillis(),
        weightKgAtCapture: Double? = null,
        notes: String = ""
    ): Long {
        return bodyDao.insertPhoto(
            ProgressPhotoEntity(
                recordedAt = recordedAt,
                relativePath = relativePath,
                angleTag = angleTag.name,
                weightKgAtCapture = weightKgAtCapture,
                notes = notes.trim()
            )
        )
    }

    suspend fun importPhoto(
        sourceUri: Uri,
        angleTag: PhotoAngle,
        weightKgAtCapture: Double? = null,
        notes: String = ""
    ): ProgressPhoto? {
        val relativePath = photoStorage.copyFromUri(sourceUri) ?: return null
        val now = System.currentTimeMillis()
        val id = addPhoto(
            relativePath = relativePath,
            angleTag = angleTag,
            recordedAt = now,
            weightKgAtCapture = weightKgAtCapture,
            notes = notes
        )
        return ProgressPhoto(
            id = id,
            recordedAt = now,
            relativePath = relativePath,
            angleTag = angleTag,
            weightKgAtCapture = weightKgAtCapture,
            notes = notes.trim()
        )
    }

    suspend fun deletePhoto(photo: ProgressPhoto) {
        bodyDao.deletePhotoById(photo.id)
        photoStorage.deleteFile(photo.relativePath)
    }

    fun resolvePhotoFile(relativePath: String): File? = photoStorage.resolveFile(relativePath)

    companion object {
        private val DATE_LABEL_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.US)
    }
}

private fun BodyMeasurementEntity.toDomain() = BodyMeasurement(
    id = id,
    recordedAt = recordedAt,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    waistCm = waistCm,
    chestCm = chestCm,
    armLeftCm = armLeftCm,
    armRightCm = armRightCm,
    thighCm = thighCm,
    notes = notes
)

private fun BodyMeasurement.toEntity() = BodyMeasurementEntity(
    id = id,
    recordedAt = recordedAt,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    waistCm = waistCm,
    chestCm = chestCm,
    armLeftCm = armLeftCm,
    armRightCm = armRightCm,
    thighCm = thighCm,
    notes = notes.trim()
)

private fun ProgressPhotoEntity.toDomain() = ProgressPhoto(
    id = id,
    recordedAt = recordedAt,
    relativePath = relativePath,
    angleTag = PhotoAngle.fromName(angleTag),
    weightKgAtCapture = weightKgAtCapture,
    notes = notes
)
