package com.fitnesstracker.app.ui.train

import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.UnitSystem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal object TrainFormatters {
    private val SHORT_DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val FULL_DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

    fun formatDate(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return "Never"
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> date.format(SHORT_DATE_FORMATTER)
            else -> date.format(FULL_DATE_FORMATTER)
        }
    }

    fun formatWeightInput(kg: Double, unitSystem: UnitSystem): String {
        if (kg <= 0.0) return ""
        val value = UnitConverter.kgToDisplay(kg, unitSystem)
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.toLong()) < 1e-6) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun formatVolume(volumeKg: Double, unitSystem: UnitSystem): String {
        val displayValue = UnitConverter.kgToDisplay(volumeKg, unitSystem)
        val unit = UnitConverter.weightUnit(unitSystem)
        val rounded = displayValue.roundToInt()
        return String.format(Locale.US, "%,d %s", rounded, unit)
    }

    fun formatPrevSet(weightKg: Double, reps: Int, unitSystem: UnitSystem): String {
        if (weightKg <= 0.0 && reps <= 0) return "--"
        val weight = UnitConverter.formatWeight(weightKg, unitSystem, includeUnit = false)
        return "$weight×$reps"
    }

    fun formatElapsedTimer(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun plural(count: Int, singular: String, plural: String = "${singular}s"): String {
        return if (count == 1) "$count $singular" else "$count $plural"
    }
}
