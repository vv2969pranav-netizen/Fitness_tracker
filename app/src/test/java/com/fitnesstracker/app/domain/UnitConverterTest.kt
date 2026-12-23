package com.fitnesstracker.app.domain

import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConverterTest {
    @Test
    fun `weight round trip is lossless for both unit systems`() {
        val originalKg = 82.5
        assertEquals(originalKg, UnitConverter.displayToKg(UnitConverter.kgToDisplay(originalKg, UnitSystem.METRIC), UnitSystem.METRIC), 1e-9)
        assertEquals(originalKg, UnitConverter.displayToKg(UnitConverter.kgToDisplay(originalKg, UnitSystem.IMPERIAL), UnitSystem.IMPERIAL), 1e-9)
        assertEquals(220.46226, UnitConverter.kgToDisplay(100.0, UnitSystem.IMPERIAL), 1e-4)
    }

    @Test
    fun `distance round trip is lossless`() {
        val meters = 5432.1
        assertEquals(5.4321, UnitConverter.metersToDisplayDistance(meters, UnitSystem.METRIC), 1e-9)
        assertEquals(meters, UnitConverter.displayDistanceToMeters(UnitConverter.metersToDisplayDistance(meters, UnitSystem.IMPERIAL), UnitSystem.IMPERIAL), 1e-9)
        assertEquals(1.0, UnitConverter.metersToDisplayDistance(1609.344, UnitSystem.IMPERIAL), 1e-9)
    }

    @Test
    fun `length round trip is lossless`() {
        val cm = 84.0
        assertEquals(cm, UnitConverter.displayToCm(UnitConverter.cmToDisplay(cm, UnitSystem.METRIC), UnitSystem.METRIC), 1e-9)
        assertEquals(cm, UnitConverter.displayToCm(UnitConverter.cmToDisplay(cm, UnitSystem.IMPERIAL), UnitSystem.IMPERIAL), 1e-9)
        assertEquals(10.0, UnitConverter.cmToDisplay(25.4, UnitSystem.IMPERIAL), 1e-9)
    }

    @Test
    fun `elevation converts meters to feet`() {
        assertEquals(100.0, UnitConverter.metersToDisplayElevation(100.0, UnitSystem.METRIC), 1e-9)
        assertEquals(328.084, UnitConverter.metersToDisplayElevation(100.0, UnitSystem.IMPERIAL), 1e-3)
    }

    @Test
    fun `pace conversion and formatting`() {
        assertEquals(300, UnitConverter.paceSecPerKmToDisplay(300, UnitSystem.METRIC))
        assertEquals(483, UnitConverter.paceSecPerKmToDisplay(300, UnitSystem.IMPERIAL))
        assertEquals("5:00 /km", UnitConverter.formatPace(300, UnitSystem.METRIC))
        assertEquals("8:03 /mi", UnitConverter.formatPace(300, UnitSystem.IMPERIAL))
        assertEquals("--:-- /km", UnitConverter.formatPace(0, UnitSystem.METRIC))
        assertEquals("--:-- /mi", UnitConverter.formatPace(-10, UnitSystem.IMPERIAL))
    }

    @Test
    fun `duration formatting handles minutes and hours`() {
        assertEquals("0:00", UnitConverter.formatDuration(0L))
        assertEquals("0:45", UnitConverter.formatDuration(45_000L))
        assertEquals("12:04", UnitConverter.formatDuration(724_000L))
        assertEquals("1:02:05", UnitConverter.formatDuration(3_725_000L))
    }

    @Test
    fun `weight distance and unit label formatting`() {
        assertEquals("80 kg", UnitConverter.formatWeight(80.0, UnitSystem.METRIC))
        assertEquals("82.5 kg", UnitConverter.formatWeight(82.5, UnitSystem.METRIC))
        assertEquals("82.5", UnitConverter.formatWeight(82.5, UnitSystem.METRIC, includeUnit = false))
        assertEquals("5.25 km", UnitConverter.formatDistance(5250.0, UnitSystem.METRIC))
        assertEquals("3.11 mi", UnitConverter.formatDistance(5000.0, UnitSystem.IMPERIAL))
        assertEquals("kg", UnitConverter.weightUnit(UnitSystem.METRIC))
        assertEquals("lb", UnitConverter.weightUnit(UnitSystem.IMPERIAL))
        assertEquals("km", UnitConverter.distanceUnit(UnitSystem.METRIC))
        assertEquals("mi", UnitConverter.distanceUnit(UnitSystem.IMPERIAL))
        assertEquals("cm", UnitConverter.lengthUnit(UnitSystem.METRIC))
        assertEquals("in", UnitConverter.lengthUnit(UnitSystem.IMPERIAL))
        assertEquals("m", UnitConverter.elevationUnit(UnitSystem.METRIC))
        assertEquals("ft", UnitConverter.elevationUnit(UnitSystem.IMPERIAL))
        assertEquals("/km", UnitConverter.paceUnit(UnitSystem.METRIC))
        assertEquals("/mi", UnitConverter.paceUnit(UnitSystem.IMPERIAL))
    }
}
