package com.martin.fitness.domain

import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToLong

data class BodyweightPoint(
    val dateIso: String, // "YYYY-MM-DD"
    val weightKg: Double
)

/**
 * Pure Kotlin relative strength calculator (`Epley 1RM / Bodyweight`).
 * Safely handles missing, empty, or zero bodyweight entries.
 */
object RelativeStrengthCalculator {

    /**
     * Resolves the closest valid bodyweight entry on or before [liftDateIso] (ISO-8601 "YYYY-MM-DD").
     * If [liftDateIso] is null or no entry exists on/before that date, falls back to the latest valid entry.
     */
    fun resolveBodyweightForDate(
        logs: List<BodyweightPoint>,
        liftDateIso: String? = null
    ): Double? {
        val valid = logs
            .filter { it.weightKg > 0.0 && it.dateIso.isNotBlank() }
            .sortedBy { it.dateIso }
        if (valid.isEmpty()) return null

        if (!liftDateIso.isNullOrBlank()) {
            val onOrBefore = valid.lastOrNull { it.dateIso <= liftDateIso }
            if (onOrBefore != null) return onOrBefore.weightKg
        }
        return valid.last().weightKg
    }

    fun calculateRatio(
        epley1RmKg: Double,
        bodyweightKg: Double?
    ): Double? {
        val bw = bodyweightKg?.takeIf { it > 0.0 } ?: return null
        if (epley1RmKg <= 0.0) return null
        return ((epley1RmKg / bw) * 100.0).roundToLong() / 100.0
    }

    fun formatRatio(ratio: Double): String =
        String.format(Locale.US, "%.2f× BW", ratio)

    /**
     * Computes recent trend delta vs ~7 days prior (closest entry on or before latestDate - 7 days,
     * falling back to earliest prior entry if all entries are within 7 days).
     */
    fun calculateSevenDayDelta(logs: List<BodyweightPoint>): Double? {
        val valid = logs
            .filter { it.weightKg > 0.0 && it.dateIso.isNotBlank() }
            .sortedBy { it.dateIso }
        if (valid.size < 2) return null

        val latest = valid.last()
        val cutoffIso = runCatching {
            LocalDate.parse(latest.dateIso).minusDays(7).toString()
        }.getOrNull()

        val reference = if (cutoffIso != null) {
            valid.dropLast(1).lastOrNull { it.dateIso <= cutoffIso } ?: valid.first()
        } else {
            valid.first()
        }

        val delta = latest.weightKg - reference.weightKg
        return (delta * 10.0).roundToLong() / 10.0
    }
}
