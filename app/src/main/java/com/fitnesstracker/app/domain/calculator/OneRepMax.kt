package com.fitnesstracker.app.domain.calculator

/**
 * Estimates one-repetition maximum (1RM) using the Epley formula.
 * All weights are stored and evaluated in SI kilograms.
 */
object OneRepMax {
    private const val EPLEY_DIVISOR = 30.0
    private const val EPSILON = 1e-6

    fun estimateEpley(weightKg: Double, reps: Int): Double {
        if (reps <= 0 || weightKg <= 0.0 || !weightKg.isFinite()) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / EPLEY_DIVISOR)
    }

    fun isNewPr(weightKg: Double, reps: Int, previousBestOneRepMaxKg: Double): Boolean {
        val candidate = estimateEpley(weightKg, reps)
        return candidate > 0.0 && candidate > previousBestOneRepMaxKg + EPSILON
    }
}
