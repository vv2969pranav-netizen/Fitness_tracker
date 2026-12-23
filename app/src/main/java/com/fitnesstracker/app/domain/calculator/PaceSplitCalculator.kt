package com.fitnesstracker.app.domain.calculator

import com.fitnesstracker.app.domain.model.CardioPoint
import com.fitnesstracker.app.domain.model.CardioSplit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class CardioSummary(
    val distanceMeters: Double,
    val elevationGainMeters: Double,
    val avgPaceSecPerKm: Int,
    val splits: List<CardioSplit>
)

/**
 * Computes GPS distance (Haversine), noise-filtered elevation gain, average pace,
 * and automatic per-km splits strictly in SI meters.
 */
object PaceSplitCalculator {
    const val EARTH_RADIUS_METERS = 6_371_000.0
    const val MAX_ACCURACY_METERS = 25f
    const val ELEVATION_NOISE_THRESHOLD_METERS = 1.5
    const val SPLIT_DISTANCE_METERS = 1000.0
    const val MIN_PARTIAL_SPLIT_METERS = 50.0

    fun haversineMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val sinLat = sin(dLat / 2.0)
        val sinLon = sin(dLon / 2.0)
        val a = sinLat * sinLat + cos(rLat1) * cos(rLat2) * sinLon * sinLon
        val c = 2.0 * atan2(sqrt(a.coerceIn(0.0, 1.0)), sqrt((1.0 - a).coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_METERS * c
    }

    fun filterAccuratePoints(
        points: List<CardioPoint>,
        maxAccuracyMeters: Float = MAX_ACCURACY_METERS
    ): List<CardioPoint> {
        return points
            .filter { point ->
                point.accuracyMeters.isFinite() &&
                    point.accuracyMeters >= 0f &&
                    point.accuracyMeters < maxAccuracyMeters &&
                    point.latitude.isFinite() &&
                    point.longitude.isFinite()
            }
            .sortedBy { it.timestamp }
    }

    fun totalDistanceMeters(points: List<CardioPoint>): Double {
        val filtered = filterAccuratePoints(points)
        if (filtered.size < 2) return 0.0
        var total = 0.0
        for (i in 1 until filtered.size) {
            val prev = filtered[i - 1]
            val curr = filtered[i]
            total += haversineMeters(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
        }
        return total
    }

    fun positiveElevationGainMeters(
        points: List<CardioPoint>,
        noiseThresholdMeters: Double = ELEVATION_NOISE_THRESHOLD_METERS
    ): Double {
        val filtered = filterAccuratePoints(points)
        if (filtered.size < 2) return 0.0
        var gain = 0.0
        var baselineAlt = filtered.first().altitudeMeters
        for (i in 1 until filtered.size) {
            val alt = filtered[i].altitudeMeters
            if (!alt.isFinite()) continue
            val delta = alt - baselineAlt
            if (delta > noiseThresholdMeters) {
                gain += delta
                baselineAlt = alt
            } else if (delta < -noiseThresholdMeters) {
                baselineAlt = alt
            }
        }
        return gain
    }

    fun averagePaceSecPerKm(distanceMeters: Double, durationMs: Long): Int {
        if (distanceMeters <= 0.0 || durationMs <= 0L) return 0
        val km = distanceMeters / SPLIT_DISTANCE_METERS
        val seconds = durationMs / 1000.0
        return (seconds / km).roundToInt().coerceAtLeast(0)
    }

    fun computeSplits(
        points: List<CardioPoint>,
        sessionId: Long = 0L,
        splitDistanceMeters: Double = SPLIT_DISTANCE_METERS
    ): List<CardioSplit> {
        if (splitDistanceMeters <= 0.0) return emptyList()
        val filtered = filterAccuratePoints(points)
        if (filtered.size < 2) return emptyList()

        val splits = mutableListOf<CardioSplit>()
        var cumulativeDist = 0.0
        var splitStartDist = 0.0
        var splitStartTime = filtered.first().timestamp
        var splitIndex = 1

        for (i in 1 until filtered.size) {
            val prev = filtered[i - 1]
            val curr = filtered[i]
            val segDist = haversineMeters(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
            if (segDist <= 0.0) continue

            val segDuration = (curr.timestamp - prev.timestamp).coerceAtLeast(0L)
            val prevCumulative = cumulativeDist
            cumulativeDist += segDist

            var nextThreshold = splitStartDist + splitDistanceMeters
            while (cumulativeDist >= nextThreshold) {
                val distIntoSeg = nextThreshold - prevCumulative
                val fraction = (distIntoSeg / segDist).coerceIn(0.0, 1.0)
                val crossingTime = prev.timestamp + (segDuration * fraction).roundToLong()
                val splitDurationMs = (crossingTime - splitStartTime).coerceAtLeast(0L)

                splits.add(
                    CardioSplit(
                        sessionId = sessionId,
                        splitIndex = splitIndex,
                        distanceMeters = splitDistanceMeters,
                        durationMs = splitDurationMs,
                        paceSecPerKm = averagePaceSecPerKm(splitDistanceMeters, splitDurationMs)
                    )
                )

                splitIndex += 1
                splitStartDist = nextThreshold
                splitStartTime = crossingTime
                nextThreshold = splitStartDist + splitDistanceMeters
            }
        }

        val remainingDist = cumulativeDist - splitStartDist
        if (remainingDist >= MIN_PARTIAL_SPLIT_METERS) {
            val lastTime = filtered.last().timestamp
            val partialDurationMs = (lastTime - splitStartTime).coerceAtLeast(0L)
            splits.add(
                CardioSplit(
                    sessionId = sessionId,
                    splitIndex = splitIndex,
                    distanceMeters = remainingDist,
                    durationMs = partialDurationMs,
                    paceSecPerKm = averagePaceSecPerKm(remainingDist, partialDurationMs)
                )
            )
        }

        return splits
    }

    fun summarize(
        points: List<CardioPoint>,
        durationMs: Long,
        sessionId: Long = 0L
    ): CardioSummary {
        val distance = totalDistanceMeters(points)
        val elevation = positiveElevationGainMeters(points)
        val avgPace = averagePaceSecPerKm(distance, durationMs)
        val splits = computeSplits(points, sessionId = sessionId)
        return CardioSummary(
            distanceMeters = distance,
            elevationGainMeters = elevation,
            avgPaceSecPerKm = avgPace,
            splits = splits
        )
    }
}
