package com.martin.fitness.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure Epley estimated 1RM calculator formatted cleanly for OPPO Sans 4.0 tabular numerals (`tnum`).
 */
object Estimated1RmCalculator {

    /**
     * Computes live Epley e1RM: `kg * (1.0 + reps / 30.0)`.
     * Returns exact `weightKg` when `reps == 1`, or `null` when either input is missing or non-positive.
     */
    fun calculate(weightKg: Double?, reps: Int?): Double? {
        if (weightKg == null || reps == null || !weightKg.isFinite() || weightKg <= 0.0 || reps <= 0) return null
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps.toDouble() / 30.0)
    }

    /**
     * Formats an Epley e1RM value for compact tabular display:
     * - `"91"` when whole (within 0.05 of an integer)
     * - `"93.3"` to 1 decimal place otherwise
     * - `"—"` when blank / zero / invalid
     */
    fun format(weightKg: Double?, reps: Int?): String {
        val value = calculate(weightKg, reps) ?: return "—"
        return formatValue(value)
    }

    fun formatValue(value: Double?): String {
        if (value == null || value <= 0.0 || value.isNaN() || value.isInfinite()) return "—"
        val roundedTenth = (value * 10.0).roundToInt() / 10.0
        val nearestInt = roundedTenth.roundToInt()
        return if (abs(roundedTenth - nearestInt) < 0.05) {
            nearestInt.toString()
        } else {
            String.format(Locale.US, "%.1f", roundedTenth)
        }
    }
}
