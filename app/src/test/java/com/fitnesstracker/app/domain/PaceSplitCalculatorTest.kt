package com.fitnesstracker.app.domain

import com.fitnesstracker.app.domain.calculator.PaceSplitCalculator
import com.fitnesstracker.app.domain.model.CardioPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaceSplitCalculatorTest {
    @Test
    fun `haversine distance matches known coordinates`() {
        // 1 degree of latitude is ~111.195 km
        val dist = PaceSplitCalculator.haversineMeters(0.0, 0.0, 1.0, 0.0)
        assertEquals(111_194.9, dist, 200.0)

        // Identical coordinates = 0 meters
        assertEquals(0.0, PaceSplitCalculator.haversineMeters(12.9716, 77.5946, 12.9716, 77.5946), 1e-6)
    }

    @Test
    fun `accuracy filter drops noisy gps points`() {
        val points = listOf(
            CardioPoint(latitude = 0.0, longitude = 0.0, accuracyMeters = 8f, timestamp = 0L),
            CardioPoint(latitude = 0.5, longitude = 0.5, accuracyMeters = 25f, timestamp = 1_000L), // filtered (>= 25m)
            CardioPoint(latitude = 0.6, longitude = 0.6, accuracyMeters = 42f, timestamp = 2_000L), // filtered
            CardioPoint(latitude = 0.001, longitude = 0.0, accuracyMeters = 12f, timestamp = 3_000L)
        )
        val filtered = PaceSplitCalculator.filterAccuratePoints(points)
        assertEquals(2, filtered.size)
        assertEquals(0L, filtered[0].timestamp)
        assertEquals(3_000L, filtered[1].timestamp)
    }

    @Test
    fun `elevation gain applies noise threshold and ignores descents`() {
        val points = listOf(
            CardioPoint(latitude = 0.0, longitude = 0.0, altitudeMeters = 100.0, accuracyMeters = 5f, timestamp = 0L),
            CardioPoint(latitude = 0.0, longitude = 0.0, altitudeMeters = 101.0, accuracyMeters = 5f, timestamp = 1_000L), // noise (+1.0 <= 1.5)
            CardioPoint(latitude = 0.0, longitude = 0.0, altitudeMeters = 103.0, accuracyMeters = 5f, timestamp = 2_000L), // +3.0 from baseline 100
            CardioPoint(latitude = 0.0, longitude = 0.0, altitudeMeters = 98.0, accuracyMeters = 5f, timestamp = 3_000L),  // descent resets baseline
            CardioPoint(latitude = 0.0, longitude = 0.0, altitudeMeters = 102.0, accuracyMeters = 5f, timestamp = 4_000L)  // +4.0 from 98
        )
        val gain = PaceSplitCalculator.positiveElevationGainMeters(points)
        assertEquals(7.0, gain, 1e-6)
    }

    @Test
    fun `average pace computes seconds per km`() {
        // 5 km in 25 minutes (1500s) -> 300 sec/km
        assertEquals(300, PaceSplitCalculator.averagePaceSecPerKm(5_000.0, 1_500_000L))
        assertEquals(0, PaceSplitCalculator.averagePaceSecPerKm(0.0, 60_000L))
        assertEquals(0, PaceSplitCalculator.averagePaceSecPerKm(1_000.0, 0L))
    }

    @Test
    fun `computeSplits builds full km splits and trailing partial split`() {
        // 1 degree lat ≈ 111,194.9 m -> 0.0089932 deg ≈ 1000 m
        val metersPerDegLat = PaceSplitCalculator.haversineMeters(0.0, 0.0, 1.0, 0.0)
        val degPer250m = 250.0 / metersPerDegLat

        // Generate 10 steps of 250m = 2500m total at constant 5:00/km (75s per 250m)
        val points = (0..10).map { i ->
            CardioPoint(
                latitude = i * degPer250m,
                longitude = 0.0,
                altitudeMeters = i * 2.0,
                accuracyMeters = 6f,
                timestamp = i * 75_000L
            )
        }

        val splits = PaceSplitCalculator.computeSplits(points, sessionId = 42L)
        assertEquals(3, splits.size)

        // Split 1: 1000m in 300s (5:00/km)
        assertEquals(42L, splits[0].sessionId)
        assertEquals(1, splits[0].splitIndex)
        assertEquals(1000.0, splits[0].distanceMeters, 1e-3)
        assertEquals(300_000L, splits[0].durationMs)
        assertEquals(300, splits[0].paceSecPerKm)

        // Split 2: 1000m in 300s (5:00/km)
        assertEquals(2, splits[1].splitIndex)
        assertEquals(1000.0, splits[1].distanceMeters, 1e-3)
        assertEquals(300_000L, splits[1].durationMs)
        assertEquals(300, splits[1].paceSecPerKm)

        // Split 3 (partial): ~500m in 150s (5:00/km)
        assertEquals(3, splits[2].splitIndex)
        assertEquals(500.0, splits[2].distanceMeters, 1.0)
        assertEquals(150_000L, splits[2].durationMs)
        assertEquals(300, splits[2].paceSecPerKm)

        val summary = PaceSplitCalculator.summarize(points, durationMs = 750_000L, sessionId = 42L)
        assertEquals(2500.0, summary.distanceMeters, 2.0)
        assertEquals(20.0, summary.elevationGainMeters, 1e-6)
        assertEquals(300, summary.avgPaceSecPerKm)
        assertTrue(summary.splits.size == 3)
    }

    @Test
    fun `empty or single point produces zero distance and no splits`() {
        val single = listOf(CardioPoint(latitude = 10.0, longitude = 20.0, accuracyMeters = 5f, timestamp = 1_000L))
        assertEquals(0.0, PaceSplitCalculator.totalDistanceMeters(emptyList()), 1e-6)
        assertEquals(0.0, PaceSplitCalculator.totalDistanceMeters(single), 1e-6)
        assertTrue(PaceSplitCalculator.computeSplits(emptyList()).isEmpty())
        assertTrue(PaceSplitCalculator.computeSplits(single).isEmpty())
    }
}
