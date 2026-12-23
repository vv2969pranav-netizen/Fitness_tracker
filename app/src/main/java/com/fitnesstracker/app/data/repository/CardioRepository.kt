package com.fitnesstracker.app.data.repository

import com.fitnesstracker.app.data.local.dao.CardioDao
import com.fitnesstracker.app.data.local.entity.CardioPointEntity
import com.fitnesstracker.app.data.local.entity.CardioSessionEntity
import com.fitnesstracker.app.data.local.entity.CardioSplitEntity
import com.fitnesstracker.app.domain.calculator.PaceSplitCalculator
import com.fitnesstracker.app.domain.model.CardioActivityType
import com.fitnesstracker.app.domain.model.CardioPoint
import com.fitnesstracker.app.domain.model.CardioSession
import com.fitnesstracker.app.domain.model.CardioSessionDetail
import com.fitnesstracker.app.domain.model.CardioSplit
import com.fitnesstracker.app.domain.model.TimeRange
import com.fitnesstracker.app.domain.model.WeeklyBarPoint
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

@Singleton
class CardioRepository @Inject constructor(
    private val cardioDao: CardioDao
) {
    fun observeAllSessions(): Flow<List<CardioSession>> {
        return cardioDao.observeAllSessions().map { list -> list.map { it.toDomain() } }
    }

    fun observeRecentSessions(limit: Int = 10): Flow<List<CardioSession>> {
        return cardioDao.observeRecentSessions(limit).map { list -> list.map { it.toDomain() } }
    }

    fun observeSessionDetail(sessionId: Long): Flow<CardioSessionDetail?> {
        if (sessionId <= 0L) return flowOf(null)
        return combine(
            cardioDao.observeSessionById(sessionId),
            cardioDao.observePointsForSession(sessionId),
            cardioDao.observeSplitsForSession(sessionId)
        ) { session, points, splits ->
            session ?: return@combine null
            CardioSessionDetail(
                session = session.toDomain(),
                points = points.map { it.toDomain() },
                splits = splits.map { it.toDomain() }
            )
        }
    }

    suspend fun getSessionDetail(sessionId: Long): CardioSessionDetail? {
        val session = cardioDao.getSessionById(sessionId) ?: return null
        val points = cardioDao.getPointsForSession(sessionId).map { it.toDomain() }
        val splits = cardioDao.getSplitsForSession(sessionId).map { it.toDomain() }
        return CardioSessionDetail(
            session = session.toDomain(),
            points = points,
            splits = splits
        )
    }

    suspend fun logManualCardio(
        activityType: CardioActivityType,
        startedAt: Long = System.currentTimeMillis(),
        durationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double = 0.0,
        notes: String = ""
    ): Long {
        val avgPace = PaceSplitCalculator.averagePaceSecPerKm(distanceMeters, durationMs)
        val session = CardioSessionEntity(
            activityType = activityType.name,
            isGps = false,
            startedAt = startedAt,
            durationMs = durationMs.coerceAtLeast(0L),
            distanceMeters = distanceMeters.coerceAtLeast(0.0),
            elevationGainMeters = elevationGainMeters.coerceAtLeast(0.0),
            avgPaceSecPerKm = avgPace,
            notes = notes.trim()
        )
        return cardioDao.insertSession(session)
    }

    /**
     * Computes Haversine distance, noise-filtered elevation gain, average pace, and
     * automatic per-km splits in SI meters before storing the GPS session atomically.
     */
    suspend fun saveGpsSession(
        activityType: CardioActivityType,
        startedAt: Long,
        durationMs: Long,
        points: List<CardioPoint>,
        notes: String = ""
    ): Long {
        val filteredPoints = PaceSplitCalculator.filterAccuratePoints(points)
        val summary = PaceSplitCalculator.summarize(
            points = filteredPoints,
            durationMs = durationMs
        )
        val sessionEntity = CardioSessionEntity(
            activityType = activityType.name,
            isGps = true,
            startedAt = startedAt,
            durationMs = durationMs.coerceAtLeast(0L),
            distanceMeters = summary.distanceMeters,
            elevationGainMeters = summary.elevationGainMeters,
            avgPaceSecPerKm = summary.avgPaceSecPerKm,
            notes = notes.trim()
        )
        val pointEntities = filteredPoints.map { it.toEntity(sessionId = 0L) }
        val splitEntities = summary.splits.map { it.toEntity(sessionId = 0L) }
        return cardioDao.insertCompleteSession(sessionEntity, pointEntities, splitEntities)
    }

    suspend fun deleteSession(sessionId: Long) {
        cardioDao.deleteSessionById(sessionId)
    }

    /**
     * Returns weekly total cardio distance in SI meters for the requested time range.
     */
    fun observeWeeklyDistance(range: TimeRange): Flow<List<WeeklyBarPoint>> {
        val sinceMillis = range.startEpochMillis()
        return cardioDao.observeDistancesSince(sinceMillis).map { rows ->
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
                        value = weekRows.sumOf { it.distanceMeters }
                    )
                }
        }
    }

    companion object {
        private val WEEK_LABEL_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.US)
    }
}

private fun CardioSessionEntity.toDomain() = CardioSession(
    id = id,
    activityType = CardioActivityType.fromName(activityType),
    isGps = isGps,
    startedAt = startedAt,
    durationMs = durationMs,
    distanceMeters = distanceMeters,
    elevationGainMeters = elevationGainMeters,
    avgPaceSecPerKm = avgPaceSecPerKm,
    notes = notes
)

private fun CardioPointEntity.toDomain() = CardioPoint(
    id = id,
    sessionId = sessionId,
    latitude = latitude,
    longitude = longitude,
    altitudeMeters = altitudeMeters,
    accuracyMeters = accuracyMeters,
    timestamp = timestamp
)

private fun CardioPoint.toEntity(sessionId: Long) = CardioPointEntity(
    id = id,
    sessionId = sessionId,
    latitude = latitude,
    longitude = longitude,
    altitudeMeters = altitudeMeters,
    accuracyMeters = accuracyMeters,
    timestamp = timestamp
)

private fun CardioSplitEntity.toDomain() = CardioSplit(
    id = id,
    sessionId = sessionId,
    splitIndex = splitIndex,
    distanceMeters = distanceMeters,
    durationMs = durationMs,
    paceSecPerKm = paceSecPerKm
)

private fun CardioSplit.toEntity(sessionId: Long) = CardioSplitEntity(
    id = id,
    sessionId = sessionId,
    splitIndex = splitIndex,
    distanceMeters = distanceMeters,
    durationMs = durationMs,
    paceSecPerKm = paceSecPerKm
)
