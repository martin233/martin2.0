package com.martin.fitness

import com.martin.fitness.domain.ProgressionCalculator
import com.martin.fitness.domain.ProgressionSetSample
import com.martin.fitness.domain.RepRangeBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressionCalculatorTest {

    @Test
    fun parseRepRange_handlesAllProgramFormats() {
        assertEquals(RepRangeBounds(5, 7), ProgressionCalculator.parseRepRange("5–7"))
        assertEquals(RepRangeBounds(10, 12), ProgressionCalculator.parseRepRange("3×10–12"))
        assertEquals(RepRangeBounds(8, 10), ProgressionCalculator.parseRepRange("3×8–10/arm"))
        assertEquals(RepRangeBounds(8, 10), ProgressionCalculator.parseRepRange("3×8–10/leg"))
        assertEquals(RepRangeBounds(15, 20), ProgressionCalculator.parseRepRange("2×15–20"))
        assertEquals(RepRangeBounds(8, 10), ProgressionCalculator.parseRepRange("8-10"))
    }

    @Test
    fun straightSet_requiresAllWorkingSetsToHitCeiling() {
        val fullHit = listOf(
            ProgressionSetSample(1, 40.0, 12, 2.0, isCompleted = true),
            ProgressionSetSample(2, 40.0, 12, 2.0, isCompleted = true),
            ProgressionSetSample(3, 40.0, 13, 2.0, isCompleted = true)
        )
        val rec = ProgressionCalculator.evaluateProgression(
            sets = fullHit,
            isTopSetAnchor = false,
            expectedWorkingSets = 3,
            repSchemeLabel = "3×10–12",
            topSetRepRange = null,
            weekNumber = 2, // target RIR = 2.0
            weightStepKg = 2.5,
            isSwappedSession = false
        )
        assertNotNull(rec)
        assertEquals(42.5, rec!!.suggestedNextWeightKg, 0.001)
        assertEquals(2.5, rec.bumpKg, 0.001)
        assertEquals(10, rec.targetLowerReps)

        // Partial hit (Set 3 only got 11 reps) -> no bump
        val partialHit = listOf(
            ProgressionSetSample(1, 40.0, 12, 2.0, isCompleted = true),
            ProgressionSetSample(2, 40.0, 12, 2.0, isCompleted = true),
            ProgressionSetSample(3, 40.0, 11, 2.0, isCompleted = true)
        )
        assertNull(
            ProgressionCalculator.evaluateProgression(
                sets = partialHit,
                isTopSetAnchor = false,
                expectedWorkingSets = 3,
                repSchemeLabel = "3×10–12",
                topSetRepRange = null,
                weekNumber = 2,
                weightStepKg = 2.5,
                isSwappedSession = false
            )
        )
    }

    @Test
    fun topSetAnchor_evaluatesSet1AgainstTopSetCeilingOnly() {
        val anchorSets = listOf(
            ProgressionSetSample(1, 100.0, 7, 2.0, isCompleted = true),
            ProgressionSetSample(2, 85.0, 9, 2.0, isCompleted = true),
            ProgressionSetSample(3, 85.0, 8, 2.0, isCompleted = true)
        )
        val rec = ProgressionCalculator.evaluateProgression(
            sets = anchorSets,
            isTopSetAnchor = true,
            expectedWorkingSets = 3,
            repSchemeLabel = "1×5–7 Top + 2×8–10 Back-Off (-15%)",
            topSetRepRange = "5–7",
            weekNumber = 2,
            weightStepKg = 2.5,
            isSwappedSession = false
        )
        assertNotNull(rec)
        assertEquals(102.5, rec!!.suggestedNextWeightKg, 0.001)
        assertEquals(5, rec.targetLowerReps)
        assertEquals(7, rec.targetUpperReps)
    }

    @Test
    fun rirGating_blocksOvershootAndAllowsBlankRir() {
        // Week 2 target RIR is 2.0 -> logged RIR 1.0 overshot effort -> blocked
        val overshot = listOf(
            ProgressionSetSample(1, 80.0, 10, 1.0, isCompleted = true),
            ProgressionSetSample(2, 80.0, 10, 2.0, isCompleted = true)
        )
        assertNull(
            ProgressionCalculator.evaluateProgression(
                sets = overshot,
                isTopSetAnchor = false,
                expectedWorkingSets = 2,
                repSchemeLabel = "2×8–10",
                topSetRepRange = null,
                weekNumber = 2,
                weightStepKg = 2.5,
                isSwappedSession = false
            )
        )

        // Blank RIR evaluates on reps alone -> passes
        val blankRir = listOf(
            ProgressionSetSample(1, 80.0, 10, null, isCompleted = true),
            ProgressionSetSample(2, 80.0, 10, null, isCompleted = true)
        )
        val rec = ProgressionCalculator.evaluateProgression(
            sets = blankRir,
            isTopSetAnchor = false,
            expectedWorkingSets = 2,
            repSchemeLabel = "2×8–10",
            topSetRepRange = null,
            weekNumber = 2,
            weightStepKg = 2.5,
            isSwappedSession = false
        )
        assertNotNull(rec)
        assertEquals(82.5, rec!!.suggestedNextWeightKg, 0.001)
    }

    @Test
    fun warmupSwappedDeloadAndCustomSteps_behaveCorrectly() {
        val setsWithWarmup = listOf(
            ProgressionSetSample(-1, 20.0, 15, 4.0, isCompleted = true, isWarmup = true),
            ProgressionSetSample(1, 30.0, 12, 3.0, isCompleted = true, isWarmup = false)
        )
        // Expected 2 working sets, but only 1 working set + 1 warm-up -> warm-up excluded -> null
        assertNull(
            ProgressionCalculator.evaluateProgression(
                sets = setsWithWarmup,
                isTopSetAnchor = false,
                expectedWorkingSets = 2,
                repSchemeLabel = "2×10–12",
                topSetRepRange = null,
                weekNumber = 1,
                weightStepKg = 1.25,
                isSwappedSession = false
            )
        )

        val validSets = listOf(
            ProgressionSetSample(1, 30.0, 12, 3.0, isCompleted = true),
            ProgressionSetSample(2, 30.0, 12, 3.0, isCompleted = true)
        )
        // Swapped session -> null
        assertNull(
            ProgressionCalculator.evaluateProgression(
                sets = validSets,
                isTopSetAnchor = false,
                expectedWorkingSets = 2,
                repSchemeLabel = "2×10–12",
                topSetRepRange = null,
                weekNumber = 1,
                weightStepKg = 1.25,
                isSwappedSession = true
            )
        )
        // Deload week (W7) -> null
        assertNull(
            ProgressionCalculator.evaluateProgression(
                sets = validSets,
                isTopSetAnchor = false,
                expectedWorkingSets = 2,
                repSchemeLabel = "2×10–12",
                topSetRepRange = null,
                weekNumber = 7,
                weightStepKg = 1.25,
                isSwappedSession = false
            )
        )
        // Custom 1.25 kg and 5 kg increments
        val recSmall = ProgressionCalculator.evaluateProgression(
            sets = validSets,
            isTopSetAnchor = false,
            expectedWorkingSets = 2,
            repSchemeLabel = "2×10–12",
            topSetRepRange = null,
            weekNumber = 1,
            weightStepKg = 1.25,
            isSwappedSession = false
        )
        assertEquals(31.25, recSmall!!.suggestedNextWeightKg, 0.001)

        val recLarge = ProgressionCalculator.evaluateProgression(
            sets = validSets,
            isTopSetAnchor = false,
            expectedWorkingSets = 2,
            repSchemeLabel = "2×10–12",
            topSetRepRange = null,
            weekNumber = 1,
            weightStepKg = 5.0,
            isSwappedSession = false
        )
        assertEquals(35.0, recLarge!!.suggestedNextWeightKg, 0.001)
    }

    @Test
    fun straightSetFatigueDropSet_doesNotRecommendWeightBump() {
        val dropSets = listOf(
            ProgressionSetSample(1, 40.0, 12, 2.0, isCompleted = true),
            ProgressionSetSample(2, 35.0, 12, 2.0, isCompleted = true),
            ProgressionSetSample(3, 30.0, 12, 2.0, isCompleted = true)
        )
        assertNull(
            ProgressionCalculator.evaluateProgression(
                sets = dropSets,
                isTopSetAnchor = false,
                expectedWorkingSets = 3,
                repSchemeLabel = "3×10–12",
                topSetRepRange = null,
                weekNumber = 2,
                weightStepKg = 2.5,
                isSwappedSession = false
            )
        )
    }
}
