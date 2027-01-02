package com.martin.fitness.domain

import kotlin.math.roundToLong

data class RepRangeBounds(
    val minReps: Int,
    val maxReps: Int
)

data class ProgressionSetSample(
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int?,
    val rir: Double?,
    val isCompleted: Boolean,
    val isWarmup: Boolean = false
)

data class ProgressionRecommendation(
    val currentBaseWeightKg: Double,
    val bumpKg: Double,
    val suggestedNextWeightKg: Double,
    val targetLowerReps: Int,
    val targetUpperReps: Int,
    val reason: String
)

/**
 * Pure Kotlin Smart Double-Progression engine.
 *
 * Rules:
 * - Excludes warm-ups (`isWarmup == true`), swapped sessions, and Deload weeks.
 * - Top-Set Anchors: evaluates Set 1 against the top-set rep ceiling (e.g., 7 in `5–7`).
 * - Straight-Set Exercises: requires ALL planned working sets (`expectedWorkingSets`) to be
 *   completed and meet/exceed the rep ceiling (e.g., 12 in `10–12`).
 * - RIR Gating: requires `loggedRir >= weekTargetMinRir` when RIR is logged; blank (`null`) RIR
 *   evaluates on reps alone so blank RIR never blocks progression.
 */
object ProgressionCalculator {

    private val leadingSetsRegex = Regex("""^\s*\d+\s*[×xX]\s*""")
    private val rangeRegex = Regex("""(\d+)\s*[–\-—]\s*(\d+)""")
    private val singleNumberRegex = Regex("""(\d+)""")

    fun parseRepRange(label: String?): RepRangeBounds? {
        if (label.isNullOrBlank()) return null
        val cleaned = leadingSetsRegex.replaceFirst(label.trim(), "")
        val rangeMatch = rangeRegex.find(cleaned)
        if (rangeMatch != null) {
            val lo = rangeMatch.groupValues[1].toIntOrNull() ?: return null
            val hi = rangeMatch.groupValues[2].toIntOrNull() ?: return null
            if (lo <= 0 || hi <= 0) return null
            return RepRangeBounds(minReps = minOf(lo, hi), maxReps = maxOf(lo, hi))
        }
        val single = singleNumberRegex.find(cleaned)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return if (single != null && single > 0) RepRangeBounds(single, single) else null
    }

    /**
     * Minimum RIR required for a week so hitting the rep ceiling doesn't overshoot target effort.
     * Returns null during Deload (Week 7), where progression nudges are suppressed.
     */
    fun weekTargetMinRir(weekNumber: Int): Double? {
        val spec = TrainingCalculators.weekWaveSpec(weekNumber)
        if (spec.isDeload) return null
        return when (spec.weekNumber) {
            1 -> 3.0
            2, 3 -> 2.0
            4, 5 -> 1.0
            6 -> 0.0
            else -> null
        }
    }

    fun evaluateProgression(
        sets: List<ProgressionSetSample>,
        isTopSetAnchor: Boolean,
        expectedWorkingSets: Int,
        repSchemeLabel: String,
        topSetRepRange: String?,
        weekNumber: Int,
        weightStepKg: Double,
        isSwappedSession: Boolean
    ): ProgressionRecommendation? {
        if (isSwappedSession) return null
        val minRequiredRir = weekTargetMinRir(weekNumber) ?: return null // Deload week -> never bump
        val safeStep = weightStepKg.takeIf { it > 0.0 } ?: 2.5

        val workingSets = sets
            .filter { !it.isWarmup && it.setNumber > 0 && it.isCompleted }
            .sortedBy { it.setNumber }
        if (workingSets.isEmpty()) return null

        val targetBounds = if (isTopSetAnchor) {
            parseRepRange(topSetRepRange) ?: parseRepRange(repSchemeLabel)
        } else {
            parseRepRange(repSchemeLabel)
        } ?: return null

        if (isTopSetAnchor) {
            val topSet = workingSets.firstOrNull { it.setNumber == 1 } ?: return null
            val weight = topSet.weightKg?.takeIf { it > 0.0 } ?: return null
            val reps = topSet.reps ?: return null
            if (reps < targetBounds.maxReps) return null
            if (topSet.rir != null && topSet.rir < minRequiredRir - 1e-6) return null

            val nextWeight = roundToTwoDecimals(weight + safeStep)
            return ProgressionRecommendation(
                currentBaseWeightKg = weight,
                bumpKg = safeStep,
                suggestedNextWeightKg = nextWeight,
                targetLowerReps = targetBounds.minReps,
                targetUpperReps = targetBounds.maxReps,
                reason = "Top set hit $reps reps (≥${targetBounds.maxReps}) within RIR target"
            )
        } else {
            val requiredCount = expectedWorkingSets.coerceAtLeast(1)
            if (workingSets.size < requiredCount) return null
            val evaluatedSets = workingSets.take(requiredCount)
            val baseWeight = evaluatedSets.first().weightKg?.takeIf { it.isFinite() && it > 0.0 } ?: return null

            val allHitCeiling = evaluatedSets.all { set ->
                val w = set.weightKg
                val r = set.reps
                val rirOk = set.rir == null || set.rir >= minRequiredRir - 1e-6
                w != null && w.isFinite() && w >= baseWeight - 1e-6 && r != null && r >= targetBounds.maxReps && rirOk
            }
            if (!allHitCeiling) return null

            val nextWeight = roundToTwoDecimals(baseWeight + safeStep)
            return ProgressionRecommendation(
                currentBaseWeightKg = baseWeight,
                bumpKg = safeStep,
                suggestedNextWeightKg = nextWeight,
                targetLowerReps = targetBounds.minReps,
                targetUpperReps = targetBounds.maxReps,
                reason = "All $requiredCount sets hit ≥${targetBounds.maxReps} reps within RIR target"
            )
        }
    }

    private fun roundToTwoDecimals(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0
}
