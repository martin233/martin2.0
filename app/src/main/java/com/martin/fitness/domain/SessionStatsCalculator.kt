package com.martin.fitness.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class SessionSetTonnagePoint(
    val weightKg: Double?,
    val reps: Int?,
    val isCompleted: Boolean,
    val isWarmup: Boolean = false
)

data class TonnageDelta(
    val deltaKg: Double,
    val deltaPercent: Double
) {
    fun formatSummary(): String {
        val sign = if (deltaKg >= 0.0) "+" else ""
        val kgStr = if (abs(deltaKg) >= 1000.0) {
            String.format(Locale.US, "%s%,.0f kg", sign, deltaKg)
        } else {
            "$sign${TrainingCalculators.formatWeight(deltaKg)} kg"
        }
        return String.format(Locale.US, "%s (%s%.1f%%)", kgStr, sign, deltaPercent)
    }
}

/**
 * Pure Kotlin session tonnage & duration statistics calculator.
 * Strictly excludes warm-up sets (`isWarmup == true`) and incomplete sets from tonnage.
 */
object SessionStatsCalculator {

    fun calculateWorkingTonnageKg(sets: List<SessionSetTonnagePoint>): Double {
        val sum = sets.sumOf { set ->
            if (!set.isCompleted || set.isWarmup) {
                0.0
            } else {
                val w = set.weightKg?.takeIf { it > 0.0 } ?: 0.0
                val r = set.reps?.takeIf { it > 0 } ?: 0
                w * r
            }
        }
        return (sum * 10.0).roundToLong() / 10.0
    }

    fun calculateTonnageDelta(
        currentTonnageKg: Double,
        previousWeekTonnageKg: Double?
    ): TonnageDelta? {
        val prev = previousWeekTonnageKg?.takeIf { it > 0.0 } ?: return null
        if (currentTonnageKg <= 0.0) return null
        val delta = ((currentTonnageKg - prev) * 10.0).roundToLong() / 10.0
        val pct = ((delta / prev) * 100.0 * 10.0).roundToLong() / 10.0
        return TonnageDelta(deltaKg = delta, deltaPercent = pct)
    }

    fun formatDurationShort(durationSeconds: Int): String {
        val totalMinutes = (durationSeconds.coerceAtLeast(0) + 30) / 60
        if (totalMinutes < 60) return "${totalMinutes.coerceAtLeast(1)}m"
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (mins == 0) "${hours}h" else "${hours}h ${mins}m"
    }
}
