package com.fitnesstracker.app.domain.calculator

import com.fitnesstracker.app.domain.model.UnitSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lossless SI conversion and formatting helpers.
 * Storage stays strictly in SI (kg, meters, cm, sec/km); conversion occurs at the UI boundary.
 */
object UnitConverter {
    const val KG_TO_LB = 2.2046226218487757
    const val METERS_PER_KM = 1000.0
    const val METERS_PER_MILE = 1609.344
    const val CM_PER_INCH = 2.54
    const val FEET_PER_METER = 3.280839895013123

    fun kgToDisplay(kg: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> kg
            UnitSystem.IMPERIAL -> kg * KG_TO_LB
        }
    }

    fun displayToKg(value: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> value
            UnitSystem.IMPERIAL -> value / KG_TO_LB
        }
    }

    fun metersToDisplayDistance(meters: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> meters / METERS_PER_KM
            UnitSystem.IMPERIAL -> meters / METERS_PER_MILE
        }
    }

    fun displayDistanceToMeters(value: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> value * METERS_PER_KM
            UnitSystem.IMPERIAL -> value * METERS_PER_MILE
        }
    }

    fun cmToDisplay(cm: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> cm
            UnitSystem.IMPERIAL -> cm / CM_PER_INCH
        }
    }

    fun displayToCm(value: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> value
            UnitSystem.IMPERIAL -> value * CM_PER_INCH
        }
    }

    fun metersToDisplayElevation(meters: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> meters
            UnitSystem.IMPERIAL -> meters * FEET_PER_METER
        }
    }

    fun paceSecPerKmToDisplay(secPerKm: Int, unitSystem: UnitSystem): Int {
        if (secPerKm <= 0) return 0
        return when (unitSystem) {
            UnitSystem.METRIC -> secPerKm
            UnitSystem.IMPERIAL -> (secPerKm * (METERS_PER_MILE / METERS_PER_KM)).roundToInt()
        }
    }

    fun formatPace(secPerKm: Int, unitSystem: UnitSystem): String {
        val unit = paceUnit(unitSystem)
        val displaySec = paceSecPerKmToDisplay(secPerKm, unitSystem)
        if (displaySec <= 0) return "--:-- $unit"
        val minutes = displaySec / 60
        val seconds = displaySec % 60
        return String.format(Locale.US, "%d:%02d %s", minutes, seconds, unit)
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatWeight(kg: Double, unitSystem: UnitSystem, includeUnit: Boolean = true): String {
        val value = kgToDisplay(kg, unitSystem)
        val rounded = (value * 10.0).roundToInt() / 10.0
        val number = if (abs(rounded - rounded.toLong()) < 1e-6) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
        return if (includeUnit) "$number ${weightUnit(unitSystem)}" else number
    }

    fun formatDistance(meters: Double, unitSystem: UnitSystem, includeUnit: Boolean = true): String {
        val value = metersToDisplayDistance(meters, unitSystem)
        val number = String.format(Locale.US, "%.2f", value)
        return if (includeUnit) "$number ${distanceUnit(unitSystem)}" else number
    }

    fun formatLength(cm: Double, unitSystem: UnitSystem, includeUnit: Boolean = true): String {
        val value = cmToDisplay(cm, unitSystem)
        val number = String.format(Locale.US, "%.1f", value)
        return if (includeUnit) "$number ${lengthUnit(unitSystem)}" else number
    }

    fun weightUnit(unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "kg"
        UnitSystem.IMPERIAL -> "lb"
    }

    fun distanceUnit(unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "km"
        UnitSystem.IMPERIAL -> "mi"
    }

    fun lengthUnit(unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "cm"
        UnitSystem.IMPERIAL -> "in"
    }

    fun elevationUnit(unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "m"
        UnitSystem.IMPERIAL -> "ft"
    }

    fun paceUnit(unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "/km"
        UnitSystem.IMPERIAL -> "/mi"
    }
}
