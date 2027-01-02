package com.martin.fitness.domain

/**
 * Lightweight projection of a persisted set log used to compute 5-Anchor Epley 1RM trends.
 */
data class AnchorSetLogPoint(
    val exerciseId: Long,
    val weekNumber: Int,
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int?,
    val isCompleted: Boolean,
    val isWarmup: Boolean,
    val completedAtMillis: Long? = null
)

data class AnchorWeeklyResult(
    val weeklyEpley1Rm: Map<Int, Double>,
    val baseline1Rm: Double?,
    val peak1Rm: Double?,
    val gainKg: Double?,
    val gainPercent: Double?,
    val peakWeekCompletedAtMillis: Long?
)

/**
 * Pure Kotlin calculator for the 5-Anchor Epley 1RM Dashboard.
 *
 * Rules:
 * - Resolves logs strictly by canonical anchor `exerciseId` (so session-swapped anchors
 *   still plot under their canonical anchor slot).
 * - Strictly excludes warm-up sets (`isWarmup == true` or `setNumber <= 0`).
 * - For each week (1..7), selects the first completed working set (lowest `setNumber > 0`)
 *   with valid `weightKg > 0` and `reps > 0`; uncompleted draft sets are excluded.
 */
object AnchorProgressionCalculator {

    fun computeWeeklyProgression(
        anchorExerciseId: Long,
        logs: List<AnchorSetLogPoint>
    ): AnchorWeeklyResult {
        val workingLogs = logs
            .filter {
                val w = it.weightKg ?: 0.0
                it.exerciseId == anchorExerciseId &&
                    !it.isWarmup &&
                    it.setNumber > 0 &&
                    w.isFinite() &&
                    w > 0.0 &&
                    (it.reps ?: 0) > 0
            }
            .sortedWith(compareBy<AnchorSetLogPoint> { it.weekNumber }.thenBy { it.setNumber })

        val chosenByWeek = linkedMapOf<Int, AnchorSetLogPoint>()
        val weeklyEpley = linkedMapOf<Int, Double>()

        for (week in 1..7) {
            val weekLogs = workingLogs.filter { it.weekNumber == week }
            if (weekLogs.isEmpty()) continue
            val chosen = weekLogs.firstOrNull { it.isCompleted } ?: continue
            val w = chosen.weightKg ?: continue
            val r = chosen.reps ?: continue
            chosenByWeek[week] = chosen
            weeklyEpley[week] = TrainingCalculators.calculateEpley1Rm(w, r)
        }

        val sortedValues = weeklyEpley.entries.sortedBy { it.key }.map { it.value }
        val baseline = sortedValues.firstOrNull()
        val peakEntry = weeklyEpley.maxByOrNull { it.value }
        val peak = peakEntry?.value
        val gainKg = if (baseline != null && peak != null) peak - baseline else null
        val gainPct = if (baseline != null && baseline > 0.0 && gainKg != null) {
            (gainKg / baseline) * 100.0
        } else {
            null
        }
        val peakCompletedAt = peakEntry?.key?.let { chosenByWeek[it]?.completedAtMillis }

        return AnchorWeeklyResult(
            weeklyEpley1Rm = weeklyEpley,
            baseline1Rm = baseline,
            peak1Rm = peak,
            gainKg = gainKg,
            gainPercent = gainPct,
            peakWeekCompletedAtMillis = peakCompletedAt
        )
    }
}
