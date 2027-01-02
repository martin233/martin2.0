package com.martin.fitness.domain

import kotlin.math.roundToInt
import kotlin.math.roundToLong

object TrainingCalculators {

    /**
     * Computes suggested -15% back-off load rounded to the nearest 2.5 kg.
     * Halfway values round half-up (e.g., 1.25 kg -> 2.5 kg).
     */
    fun calculateBackOffWeight(
        topSetWeightKg: Double,
        reductionFraction: Double = 0.15,
        incrementKg: Double = 2.5
    ): Double {
        if (!topSetWeightKg.isFinite() || !reductionFraction.isFinite() || !incrementKg.isFinite()) return 0.0
        if (topSetWeightKg <= 0.0 || incrementKg <= 0.0) return 0.0
        val raw = topSetWeightKg * (1.0 - reductionFraction)
        val steps = kotlin.math.floor((raw / incrementKg) + 0.5)
        return (steps * incrementKg).coerceAtLeast(incrementKg)
    }

    /**
     * Epley 1RM formula: Weight * (1 + Reps / 30.0).
     * Edge case: reps == 1 returns exact Weight; invalid weight/reps returns 0.0.
     */
    fun calculateEpley1Rm(weightKg: Double, reps: Int): Double {
        if (!weightKg.isFinite() || weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps.toDouble() / 30.0)
    }

    /**
     * Returns true if a completed set strictly beats the previous best Epley 1RM in [historicalSets].
     * - First-time baselines (no valid historical sets) return false.
     * - Exact or Epley-equivalent ties return false.
     * - Rep-PRs at the same weight (or heavier weight at equal/higher 1RM) return true.
     */
    fun isNewPr(
        currentWeight: Double,
        currentReps: Int,
        historicalSets: List<HistoricalSetPoint>,
        isWarmup: Boolean = false
    ): Boolean {
        if (isWarmup) return false
        val current1Rm = calculateEpley1Rm(currentWeight, currentReps)
        if (current1Rm <= 0.0) return false

        val bestHistorical1Rm = historicalSets
            .asSequence()
            .filter { !it.isWarmup }
            .map { calculateEpley1Rm(it.weightKg, it.reps) }
            .filter { it > 0.0 }
            .maxOrNull() ?: return false

        return current1Rm > bestHistorical1Rm + 1e-6
    }

    /**
     * Computes a suggested warm-up ramp weight (e.g. 50% or 75% of target Set 1 load)
     * rounded to the exercise's configured weight step.
     */
    fun calculateWarmupWeight(
        workingTargetKg: Double,
        fraction: Double,
        stepKg: Double = 2.5
    ): Double {
        if (workingTargetKg <= 0.0 || fraction <= 0.0 || stepKg <= 0.0) return 0.0
        val raw = workingTargetKg * fraction
        val steps = kotlin.math.floor((raw / stepKg) + 0.5)
        return (steps * stepKg).coerceAtLeast(stepKg)
    }

    /**
     * Audits completed working sets across all 15 muscle groups, strictly excluding warm-up sets.
     */
    fun auditCompletedWorkingSets(sets: List<CompletedSetVolumePoint>): VolumeAuditResult {
        val workingItems = sets
            .filter { !it.isWarmup }
            .map { VolumeSetItem(it.muscleGroup, 1) }
        return auditWeeklyVolume(workingItems)
    }

    /**
     * Computes skip-proof weekly and cumulative weight deltas across weeks.
     * Blank weeks yield null deltas and do not break comparison for subsequent logged weeks.
     */
    fun calculateSkipProofWeightDeltas(
        entries: List<WeeklyWeightPoint>
    ): List<WeeklyWeightDelta> {
        val sorted = entries.sortedBy { it.weekNumber }
        var firstLogged: Double? = null
        var mostRecentLogged: Double? = null

        return sorted.map { point ->
            val current = point.fastedWeightKg
            if (current == null) {
                WeeklyWeightDelta(
                    weekNumber = point.weekNumber,
                    fastedWeightKg = null,
                    weeklyDeltaKg = null,
                    totalDeltaKg = null
                )
            } else {
                val weeklyDelta = mostRecentLogged?.let { roundToTenth(current - it) }
                val totalDelta = firstLogged?.let { roundToTenth(current - it) }
                if (firstLogged == null) {
                    firstLogged = current
                }
                mostRecentLogged = current
                WeeklyWeightDelta(
                    weekNumber = point.weekNumber,
                    fastedWeightKg = current,
                    weeklyDeltaKg = weeklyDelta,
                    totalDeltaKg = totalDelta
                )
            }
        }
    }

    /**
     * Audits total weekly sets across all 15 muscle groups against Min/Max optimal bounds.
     */
    fun auditWeeklyVolume(exercises: List<VolumeSetItem>): VolumeAuditResult {
        val grouped = exercises.groupBy { it.muscleGroup }
            .mapValues { (_, items) -> items.sumOf { it.setsCount.coerceAtLeast(0) } }

        val perMuscle = MuscleGroup.entries.map { muscle ->
            val sets = grouped[muscle] ?: 0
            val status = when {
                sets < muscle.minSets -> VolumeStatus.LOW
                sets > muscle.maxSets -> VolumeStatus.HIGH
                else -> VolumeStatus.OPTIMAL
            }
            MuscleVolumeAuditItem(
                muscleGroup = muscle,
                sets = sets,
                minSets = muscle.minSets,
                maxSets = muscle.maxSets,
                status = status
            )
        }

        return VolumeAuditResult(
            totalWeeklySets = perMuscle.sumOf { it.sets },
            perMuscle = perMuscle
        )
    }

    /**
     * Evaluates plyometric ground contacts: >20 amber warning, >25 red stop warning.
     */
    fun evaluatePlyoContacts(sets: Int?, reps: Int?): PlyoContactEvaluation {
        val total = ((sets ?: 0).coerceAtLeast(0)) * ((reps ?: 0).coerceAtLeast(0))
        return when {
            total > 25 -> PlyoContactEvaluation(
                totalContacts = total,
                status = PlyoContactStatus.DANGER_RED,
                warningMessage = "$total contacts (>25): Excessive CNS/tendon load — cut volume now."
            )
            total > 20 -> PlyoContactEvaluation(
                totalContacts = total,
                status = PlyoContactStatus.WARNING_AMBER,
                warningMessage = "$total contacts (>20): Above target 20-contact cap — prioritize crispness."
            )
            else -> PlyoContactEvaluation(
                totalContacts = total,
                status = PlyoContactStatus.SAFE,
                warningMessage = null
            )
        }
    }

    /**
     * 7-Week RIR Wave specification.
     */
    fun weekWaveSpec(week: Int): WeekWaveSpec = when (week.coerceIn(1, 7)) {
        1 -> WeekWaveSpec(
            weekNumber = 1,
            rirTarget = "3 RIR",
            phaseTitle = "Calibration",
            guidance = "Dial in machine seats & loads at 3 RIR. Skip shock plyos & sprints.",
            skipSprints = true,
            skipPlyo = true,
            optionalReducedPlyo = false,
            partialsActive = false,
            isDeload = false,
            deloadWeightFactor = 1.0,
            deloadSetRetention = 1.0
        )
        2 -> WeekWaveSpec(
            weekNumber = 2,
            rirTarget = "2 RIR",
            phaseTitle = "Accumulation I",
            guidance = "Progressive load/reps at 2 RIR. Sprints & Plyo Primer active.",
            skipSprints = false,
            skipPlyo = false,
            optionalReducedPlyo = false,
            partialsActive = false,
            isDeload = false,
            deloadWeightFactor = 1.0,
            deloadSetRetention = 1.0
        )
        3 -> WeekWaveSpec(
            weekNumber = 3,
            rirTarget = "2 RIR",
            phaseTitle = "Accumulation II",
            guidance = "Beat W2 numbers at 2 RIR. Keep plyos crisp (≤20 contacts).",
            skipSprints = false,
            skipPlyo = false,
            optionalReducedPlyo = false,
            partialsActive = false,
            isDeload = false,
            deloadWeightFactor = 1.0,
            deloadSetRetention = 1.0
        )
        4 -> WeekWaveSpec(
            weekNumber = 4,
            rirTarget = "1 RIR",
            phaseTitle = "Intensification I",
            guidance = "Push working sets to 1 RIR. Maintain strict execution & -15% back-offs.",
            skipSprints = false,
            skipPlyo = false,
            optionalReducedPlyo = false,
            partialsActive = false,
            isDeload = false,
            deloadWeightFactor = 1.0,
            deloadSetRetention = 1.0
        )
        5 -> WeekWaveSpec(
            weekNumber = 5,
            rirTarget = "1 RIR",
            phaseTitle = "Intensification II",
            guidance = "1 RIR + Lengthened Partials (+4–5 reps) unlocked on tagged isolations.",
            skipSprints = false,
            skipPlyo = false,
            optionalReducedPlyo = false,
            partialsActive = true,
            isDeload = false,
            deloadWeightFactor = 1.0,
            deloadSetRetention = 1.0
        )
        6 -> WeekWaveSpec(
            weekNumber = 6,
            rirTarget = "0–1 RIR",
            phaseTitle = "Peak Week",
            guidance = "0–1 RIR peak effort + Lengthened Partials (+4–5). Skip sprints; optional 2×3 plyo.",
            skipSprints = true,
            skipPlyo = false,
            optionalReducedPlyo = true,
            partialsActive = true,
            isDeload = false,
            deloadWeightFactor = 1.0,
            deloadSetRetention = 1.0
        )
        else -> WeekWaveSpec(
            weekNumber = 7,
            rirTarget = "3–4 RIR",
            phaseTitle = "Deload",
            guidance = "Keep ~85% weight, cut sets ~40%, 3–4 RIR. Easy Zone 2 only — skip sprints & plyos.",
            skipSprints = true,
            skipPlyo = true,
            optionalReducedPlyo = false,
            partialsActive = false,
            isDeload = true,
            deloadWeightFactor = 0.85,
            deloadSetRetention = 0.60
        )
    }

    /**
     * Effective target sets for a given week (cuts ~40% in W7 Deload).
     */
    fun effectiveSetsForWeek(baseSets: Int, weekNumber: Int): Int {
        val spec = weekWaveSpec(weekNumber)
        if (!spec.isDeload) return baseSets
        return (baseSets * spec.deloadSetRetention).roundToInt().coerceAtLeast(1)
    }

    /**
     * Strips legacy inline alternative suffixes (such as `(Alt: DB RDL)`) from persisted
     * exercise plan names so older Room v7 installs display clean titles without a DB migration.
     */
    fun cleanExerciseDisplayName(rawName: String): String =
        rawName
            .replace(Regex("\\s*\\(Alt:\\s*DB RDL\\)", RegexOption.IGNORE_CASE), "")
            .trim()

    data class SplitExerciseTitle(
        val baseName: String,
        val equipmentSuffix: String?
    )

    private val TRAILING_PAREN_REGEX = Regex("""^(.*?)\s*(\([^()]+\))$""")

    /**
     * Splits a trailing parenthetical equipment tag (e.g., `"Seated Leg Curl (Machine)"` ->
     * `baseName = "Seated Leg Curl"`, `equipmentSuffix = "(Machine)"`) so Focused Mode can style
     * the equipment tag at a muted weight and size while highlighting the core lift name.
     */
    fun splitTrailingEquipmentTag(rawName: String): SplitExerciseTitle {
        val cleaned = cleanExerciseDisplayName(rawName)
        val match = TRAILING_PAREN_REGEX.matchEntire(cleaned)
        if (match != null) {
            val base = match.groupValues[1].trim()
            val suffix = match.groupValues[2].trim()
            if (base.isNotEmpty() && suffix.length >= 3) {
                return SplitExerciseTitle(baseName = base, equipmentSuffix = suffix)
            }
        }
        return SplitExerciseTitle(baseName = cleaned, equipmentSuffix = null)
    }

    fun stepWeight(currentKg: Double?, deltaKg: Double): Double {
        val base = currentKg ?: 0.0
        return roundToHundredth((base + deltaKg).coerceAtLeast(0.0))
    }

    fun stepReps(currentReps: Int?, deltaReps: Int): Int {
        val base = currentReps ?: 0
        return (base + deltaReps).coerceAtLeast(0)
    }

    fun formatWeight(weightKg: Double): String {
        val roundedHundredths = (weightKg * 100.0).roundToLong()
        val whole = roundedHundredths / 100L
        val frac = kotlin.math.abs(roundedHundredths % 100L)
        return when {
            frac == 0L -> whole.toString()
            frac % 10L == 0L -> "$whole.${frac / 10L}"
            else -> String.format(java.util.Locale.US, "%d.%02d", whole, frac)
        }
    }

    fun formatDelta(deltaKg: Double): String {
        val rounded = roundToTenth(deltaKg)
        val sign = if (rounded > 0.0) "+" else ""
        return "$sign${String.format(java.util.Locale.US, "%.1f", rounded)} kg"
    }

    private fun roundToTenth(value: Double): Double =
        (value * 10.0).roundToLong() / 10.0

    private fun roundToHundredth(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0
}
