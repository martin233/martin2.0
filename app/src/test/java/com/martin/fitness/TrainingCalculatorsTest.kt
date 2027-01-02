package com.martin.fitness

import androidx.compose.ui.unit.dp
import com.martin.fitness.domain.CompletedSetVolumePoint
import com.martin.fitness.domain.Estimated1RmCalculator
import com.martin.fitness.domain.HistoricalSetPoint
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.PlyoContactStatus
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WeeklyWeightPoint
import com.martin.fitness.ui.theme.AppStyleTokens
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.timer.RestTimerClockMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingCalculatorsTest {

    @Test
    fun backOffCalculator_roundsToNearest2Point5Kg() {
        // 100 * 0.85 = 85.0 -> 85.0
        assertEquals(85.0, TrainingCalculators.calculateBackOffWeight(100.0), 0.001)
        // 90 * 0.85 = 76.5 -> nearest 2.5 is 77.5
        assertEquals(77.5, TrainingCalculators.calculateBackOffWeight(90.0), 0.001)
        // 82.5 * 0.85 = 70.125 -> nearest 2.5 is 70.0
        assertEquals(70.0, TrainingCalculators.calculateBackOffWeight(82.5), 0.001)
        // 115 * 0.85 = 97.75 -> nearest 2.5 is 97.5
        assertEquals(97.5, TrainingCalculators.calculateBackOffWeight(115.0), 0.001)
        // 60 * 0.85 = 51.0 -> nearest 2.5 is 50.0
        assertEquals(50.0, TrainingCalculators.calculateBackOffWeight(60.0), 0.001)
        // Zero / negative edge case
        assertEquals(0.0, TrainingCalculators.calculateBackOffWeight(0.0), 0.001)
        assertEquals(0.0, TrainingCalculators.calculateBackOffWeight(-20.0), 0.001)
    }

    @Test
    fun backOffCalculator_respectsCustomStepsClampsPositiveFloorAndGuardsNonFinite() {
        // Custom 1.25 kg step: 80 * 0.85 = 68.0 -> nearest 1.25 is 67.5; 50 * 0.85 = 42.5 -> 42.5; 45 * 0.85 = 38.25 -> 38.75
        assertEquals(67.5, TrainingCalculators.calculateBackOffWeight(80.0, incrementKg = 1.25), 0.001)
        assertEquals(38.75, TrainingCalculators.calculateBackOffWeight(45.0, incrementKg = 1.25), 0.001)
        // Custom 5.0 kg step: 110 * 0.85 = 93.5 -> nearest 5.0 is 95.0
        assertEquals(95.0, TrainingCalculators.calculateBackOffWeight(110.0, incrementKg = 5.0), 0.001)
        // Positive load lower-clamp: 1.25 * 0.85 = 1.0625 (< 1.25) must clamp to incrementKg (2.5), never 0.0
        assertEquals(2.5, TrainingCalculators.calculateBackOffWeight(1.25, incrementKg = 2.5), 0.001)
        // NaN / Infinity guards
        assertEquals(0.0, TrainingCalculators.calculateBackOffWeight(Double.NaN), 0.001)
        assertEquals(0.0, TrainingCalculators.calculateBackOffWeight(Double.POSITIVE_INFINITY), 0.001)
        assertEquals(0.0, TrainingCalculators.calculateBackOffWeight(100.0, incrementKg = Double.NaN), 0.001)
    }

    @Test
    fun epley1Rm_handlesStandardRepsAndRepsEqualsOneEdgeCase() {
        // Edge case: reps == 1 must return exact Weight
        assertEquals(120.0, TrainingCalculators.calculateEpley1Rm(120.0, 1), 0.0001)
        // Standard Epley: 100 * (1 + 6/30) = 120.0
        assertEquals(120.0, TrainingCalculators.calculateEpley1Rm(100.0, 6), 0.0001)
        // 80 * (1 + 10/30) = 106.6667
        assertEquals(106.6667, TrainingCalculators.calculateEpley1Rm(80.0, 10), 0.001)
        // Invalid & non-finite inputs
        assertEquals(0.0, TrainingCalculators.calculateEpley1Rm(100.0, 0), 0.0001)
        assertEquals(0.0, TrainingCalculators.calculateEpley1Rm(0.0, 8), 0.0001)
        assertEquals(0.0, TrainingCalculators.calculateEpley1Rm(Double.NaN, 8), 0.0001)
        assertEquals(0.0, TrainingCalculators.calculateEpley1Rm(Double.POSITIVE_INFINITY, 8), 0.0001)
        assertNull(Estimated1RmCalculator.calculate(Double.NaN, 8))
        assertNull(Estimated1RmCalculator.calculate(Double.POSITIVE_INFINITY, 8))
    }

    @Test
    fun skipProofWeightDeltas_handlesBlankIntermediateWeeks() {
        val entries = listOf(
            WeeklyWeightPoint(1, 82.0),
            WeeklyWeightPoint(2, null),       // skipped week
            WeeklyWeightPoint(3, null),       // skipped week
            WeeklyWeightPoint(4, 82.6),       // compares to W1 (82.0) -> +0.6 weekly, +0.6 total
            WeeklyWeightPoint(5, 82.9),       // compares to W4 (82.6) -> +0.3 weekly, +0.9 total
            WeeklyWeightPoint(6, null),       // skipped week
            WeeklyWeightPoint(7, 82.4)        // compares to W5 (82.9) -> -0.5 weekly, +0.4 total
        )

        val deltas = TrainingCalculators.calculateSkipProofWeightDeltas(entries)
        assertEquals(7, deltas.size)

        // Week 1: baseline -> null deltas
        assertNull(deltas[0].weeklyDeltaKg)
        assertNull(deltas[0].totalDeltaKg)

        // Weeks 2-3: blank -> null deltas
        assertNull(deltas[1].weeklyDeltaKg)
        assertNull(deltas[1].totalDeltaKg)
        assertNull(deltas[2].weeklyDeltaKg)
        assertNull(deltas[2].totalDeltaKg)

        // Week 4: skips W2-3 and compares to W1
        assertEquals(0.6, deltas[3].weeklyDeltaKg!!, 0.001)
        assertEquals(0.6, deltas[3].totalDeltaKg!!, 0.001)

        // Week 5: compares to W4 and W1
        assertEquals(0.3, deltas[4].weeklyDeltaKg!!, 0.001)
        assertEquals(0.9, deltas[4].totalDeltaKg!!, 0.001)

        // Week 6: blank
        assertNull(deltas[5].weeklyDeltaKg)
        assertNull(deltas[5].totalDeltaKg)

        // Week 7: skips W6 and compares to W5 & W1
        assertEquals(-0.5, deltas[6].weeklyDeltaKg!!, 0.001)
        assertEquals(0.4, deltas[6].totalDeltaKg!!, 0.001)
    }

    @Test
    fun plyoContactsAndWaveRules_enforceThresholdsAndPartialsWindow() {
        assertEquals(PlyoContactStatus.SAFE, TrainingCalculators.evaluatePlyoContacts(4, 5).status)
        assertEquals(PlyoContactStatus.WARNING_AMBER, TrainingCalculators.evaluatePlyoContacts(4, 6).status)
        assertEquals(PlyoContactStatus.DANGER_RED, TrainingCalculators.evaluatePlyoContacts(6, 5).status)

        // Lengthened Partials strictly active in W5-W6 only
        for (week in 1..7) {
            val spec = TrainingCalculators.weekWaveSpec(week)
            if (week == 5 || week == 6) {
                assertTrue("Week $week should enable lengthened partials", spec.partialsActive)
            } else {
                assertFalse("Week $week should NOT enable lengthened partials", spec.partialsActive)
            }
        }
    }

    @Test
    fun restTimerClockMath_computesDriftFreeRemainingSecondsFromEndTimestamp() {
        val start = 10_000L
        val end = start + 90_000L // 90s rest
        assertEquals(90, RestTimerClockMath.remainingSecondsFromEnd(end, start))
        // After 30.1 seconds elapsed while screen locked -> 59.9s left -> 60s ceiling
        assertEquals(60, RestTimerClockMath.remainingSecondsFromEnd(end, start + 30_100L))
        // After 89.5 seconds elapsed -> 1s left
        assertEquals(1, RestTimerClockMath.remainingSecondsFromEnd(end, start + 89_500L))
        // At or past end timestamp -> 0s
        assertEquals(0, RestTimerClockMath.remainingSecondsFromEnd(end, end))
        assertEquals(0, RestTimerClockMath.remainingSecondsFromEnd(end, end + 15_000L))

        // Chronometer wall-clock conversion for NotificationCompat.setWhen(...)
        val wallNow = 1_750_000_000_000L
        assertEquals(
            wallNow + 59_900L,
            RestTimerClockMath.computeChronometerTargetWallClockMs(end, start + 30_100L, wallNow)
        )
        assertEquals(
            wallNow,
            RestTimerClockMath.computeChronometerTargetWallClockMs(end, end + 5_000L, wallNow)
        )

        // Countdown label formatting
        assertEquals("1:30", RestTimerClockMath.formatCountdown(90))
        assertEquals("0:05", RestTimerClockMath.formatCountdown(5))
        assertEquals("0:00", RestTimerClockMath.formatCountdown(0))
    }

    @Test
    fun quickSteppers_incrementAndFloorAtZero() {
        assertEquals(2.5, TrainingCalculators.stepWeight(null, 2.5), 0.001)
        assertEquals(82.5, TrainingCalculators.stepWeight(80.0, 2.5), 0.001)
        assertEquals(77.5, TrainingCalculators.stepWeight(80.0, -2.5), 0.001)
        assertEquals(11.25, TrainingCalculators.stepWeight(10.0, 1.25), 0.001)
        assertEquals(0.0, TrainingCalculators.stepWeight(1.0, -2.5), 0.001)

        assertEquals("1.25", TrainingCalculators.formatWeight(1.25))
        assertEquals("11.25", TrainingCalculators.formatWeight(11.25))
        assertEquals("2.5", TrainingCalculators.formatWeight(2.5))
        assertEquals("5", TrainingCalculators.formatWeight(5.0))
        assertEquals(
            "Smith Machine RDL",
            TrainingCalculators.cleanExerciseDisplayName("Smith Machine RDL (Alt: DB RDL)")
        )

        // Trailing parenthetical equipment tag splitter for Focused Mode typography
        val machineSplit = TrainingCalculators.splitTrailingEquipmentTag("Seated Leg Curl (Machine)")
        assertEquals("Seated Leg Curl", machineSplit.baseName)
        assertEquals("(Machine)", machineSplit.equipmentSuffix)

        val cableSplit = TrainingCalculators.splitTrailingEquipmentTag("Face Pull (Cable)")
        assertEquals("Face Pull", cableSplit.baseName)
        assertEquals("(Cable)", cableSplit.equipmentSuffix)

        val legacyCleanedSplit = TrainingCalculators.splitTrailingEquipmentTag("Smith Machine RDL (Alt: DB RDL)")
        assertEquals("Smith Machine RDL", legacyCleanedSplit.baseName)
        assertNull(legacyCleanedSplit.equipmentSuffix)

        val plainSplit = TrainingCalculators.splitTrailingEquipmentTag("Weighted Pull-Up")
        assertEquals("Weighted Pull-Up", plainSplit.baseName)
        assertNull(plainSplit.equipmentSuffix)

        assertEquals(1, TrainingCalculators.stepReps(null, 1))
        assertEquals(9, TrainingCalculators.stepReps(8, 1))
        assertEquals(7, TrainingCalculators.stepReps(8, -1))
        assertEquals(0, TrainingCalculators.stepReps(0, -1))
    }

    @Test
    fun isNewPr_handlesFirstTimeBaselinesTiesAndRepPrsAtSameWeight() {
        // 1. First-time baseline (no prior history) must NOT trigger a PR
        assertFalse(TrainingCalculators.isNewPr(100.0, 6, emptyList()))
        assertFalse(
            TrainingCalculators.isNewPr(
                100.0,
                6,
                listOf(HistoricalSetPoint(0.0, 8), HistoricalSetPoint(100.0, 0))
            )
        )

        val history = listOf(
            HistoricalSetPoint(weightKg = 100.0, reps = 6), // Epley 1RM = 120.0
            HistoricalSetPoint(weightKg = 85.0, reps = 10)  // Epley 1RM = 113.33
        )

        // 2. Exact tie (100x6 == 120.0) -> false
        assertFalse(TrainingCalculators.isNewPr(100.0, 6, history))

        // 3. Epley-equivalent tie (120x1 == 120.0) -> false
        assertFalse(TrainingCalculators.isNewPr(120.0, 1, history))

        // 4. Below previous best -> false
        assertFalse(TrainingCalculators.isNewPr(97.5, 6, history))

        // 5. Rep-PR at the exact same weight (100x7 -> 123.33 > 120.0) -> true
        assertTrue(TrainingCalculators.isNewPr(100.0, 7, history))

        // 6. Weight-PR at same reps (102.5x6 -> 123.0 > 120.0) -> true
        assertTrue(TrainingCalculators.isNewPr(102.5, 6, history))

        // 7. Invalid current inputs -> false
        assertFalse(TrainingCalculators.isNewPr(0.0, 8, history))
        assertFalse(TrainingCalculators.isNewPr(105.0, 0, history))
    }

    @Test
    fun warmupSets_areExcludedFromVolumePrsAnd1RmRampRoundingWorks() {
        val historyWithWarmups = listOf(
            HistoricalSetPoint(weightKg = 100.0, reps = 6, isWarmup = false), // Epley = 120.0
            HistoricalSetPoint(weightKg = 200.0, reps = 10, isWarmup = true)  // Warm-up must be ignored
        )

        // A warm-up set itself can NEVER be flagged as a PR even if heavier than history
        assertFalse(
            TrainingCalculators.isNewPr(
                currentWeight = 150.0,
                currentReps = 8,
                historicalSets = historyWithWarmups,
                isWarmup = true
            )
        )

        // A working set beats real history (120.0) and ignores the bogus 200x10 warm-up in history
        assertTrue(
            TrainingCalculators.isNewPr(
                currentWeight = 105.0,
                currentReps = 6,
                historicalSets = historyWithWarmups,
                isWarmup = false
            )
        )

        // Warm-up sets are strictly excluded from completed weekly volume audit
        val audit = TrainingCalculators.auditCompletedWorkingSets(
            listOf(
                CompletedSetVolumePoint(MuscleGroup.CHEST, isWarmup = true),
                CompletedSetVolumePoint(MuscleGroup.CHEST, isWarmup = true),
                CompletedSetVolumePoint(MuscleGroup.CHEST, isWarmup = false),
                CompletedSetVolumePoint(MuscleGroup.CHEST, isWarmup = false),
                CompletedSetVolumePoint(MuscleGroup.LATS, isWarmup = true),
                CompletedSetVolumePoint(MuscleGroup.LATS, isWarmup = false)
            )
        )
        assertEquals(3, audit.totalWeeklySets)
        assertEquals(2, audit.perMuscle.first { it.muscleGroup == MuscleGroup.CHEST }.sets)
        assertEquals(1, audit.perMuscle.first { it.muscleGroup == MuscleGroup.LATS }.sets)

        // Ramp-up rounding: 50% of 85 kg (42.5) with 2.5 step -> 42.5; 75% of 85 kg (63.75) -> 65.0
        assertEquals(42.5, TrainingCalculators.calculateWarmupWeight(85.0, 0.50, 2.5), 0.001)
        assertEquals(65.0, TrainingCalculators.calculateWarmupWeight(85.0, 0.75, 2.5), 0.001)
        // Cable isolation with 1.25 kg step: 50% of 22.5 (11.25) -> 11.25
        assertEquals(11.25, TrainingCalculators.calculateWarmupWeight(22.5, 0.50, 1.25), 0.001)
    }

    @Test
    fun appStyleTokens_usesColorOs17DefaultsAndLegacyPrefsMigrateSafely() {
        val colorOs = AppStyleTokens()
        assertEquals(22.dp, colorOs.cardCornerRadius)
        assertEquals(0.dp, colorOs.cardBorderWidth)
        assertEquals(14.dp, colorOs.inputCornerRadius)
        assertEquals(18.dp, colorOs.cardPadding)
        assertEquals(14.dp, colorOs.sectionSpacing)

        val migratedMaterialYou = ThemePreferences.parseThemeSettings(
            darkModeRaw = "DARK",
            amoledBlack = true,
            keepScreenAwake = true,
            legacyUiStyleRaw = "MATERIAL_YOU"
        )
        assertEquals(DarkMode.DARK, migratedMaterialYou.darkMode)
        assertTrue(migratedMaterialYou.amoledBlack)
        assertTrue(migratedMaterialYou.keepScreenAwake)

        val migratedStealthInvalidDark = ThemePreferences.parseThemeSettings(
            darkModeRaw = "INVALID_MODE",
            amoledBlack = false,
            keepScreenAwake = false,
            legacyUiStyleRaw = "STEALTH_GYM"
        )
        assertEquals(DarkMode.SYSTEM, migratedStealthInvalidDark.darkMode)
        assertFalse(migratedStealthInvalidDark.amoledBlack)
    }
}
