package com.martin.fitness

import com.martin.fitness.domain.AnchorProgressionCalculator
import com.martin.fitness.domain.AnchorSetLogPoint
import com.martin.fitness.domain.TrainingCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnchorProgressionCalculatorTest {

    @Test
    fun `swapped anchor still plots Set 1 Epley 1RM under canonical anchor exerciseId`() {
        // Hack / Pendulum (id = 302L) swapped to Smith Machine Squat still stores logs under exerciseId = 302L
        val hackSquatId = 302L
        val logs = listOf(
            AnchorSetLogPoint(
                exerciseId = hackSquatId,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 100.0,
                reps = 6,
                isCompleted = true,
                isWarmup = false,
                completedAtMillis = 1_700_000_000_000L
            ),
            AnchorSetLogPoint(
                exerciseId = hackSquatId,
                weekNumber = 1,
                setNumber = 2,
                weightKg = 85.0,
                reps = 10,
                isCompleted = true,
                isWarmup = false
            )
        )

        val result = AnchorProgressionCalculator.computeWeeklyProgression(hackSquatId, logs)
        val expected1Rm = TrainingCalculators.calculateEpley1Rm(100.0, 6) // 120.0

        assertEquals(1, result.weeklyEpley1Rm.size)
        assertEquals(expected1Rm, result.weeklyEpley1Rm[1]!!, 0.001)
        assertEquals(expected1Rm, result.baseline1Rm!!, 0.001)
        assertEquals(expected1Rm, result.peak1Rm!!, 0.001)
        assertEquals(0.0, result.gainKg!!, 0.001)
        assertEquals(1_700_000_000_000L, result.peakWeekCompletedAtMillis)
    }

    @Test
    fun `anchor with warm-up sets ignores warm-ups and plots first completed working set`() {
        val tBarRowId = 202L
        val logs = listOf(
            // Warm-up sets (negative setNumber and/or isWarmup = true) must be excluded
            AnchorSetLogPoint(
                exerciseId = tBarRowId,
                weekNumber = 1,
                setNumber = -1,
                weightKg = 40.0,
                reps = 8,
                isCompleted = true,
                isWarmup = true
            ),
            AnchorSetLogPoint(
                exerciseId = tBarRowId,
                weekNumber = 1,
                setNumber = -2,
                weightKg = 60.0,
                reps = 4,
                isCompleted = true,
                isWarmup = true
            ),
            // Even if a warm-up somehow had setNumber = 1, isWarmup = true must still exclude it
            AnchorSetLogPoint(
                exerciseId = tBarRowId,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 50.0,
                reps = 10,
                isCompleted = true,
                isWarmup = true
            ),
            // First completed working set
            AnchorSetLogPoint(
                exerciseId = tBarRowId,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 80.0,
                reps = 7,
                isCompleted = true,
                isWarmup = false
            ),
            // Back-off working set (should NOT override Set 1)
            AnchorSetLogPoint(
                exerciseId = tBarRowId,
                weekNumber = 1,
                setNumber = 2,
                weightKg = 67.5,
                reps = 10,
                isCompleted = true,
                isWarmup = false
            )
        )

        val result = AnchorProgressionCalculator.computeWeeklyProgression(tBarRowId, logs)
        val expected1Rm = TrainingCalculators.calculateEpley1Rm(80.0, 7)

        assertEquals(expected1Rm, result.weeklyEpley1Rm[1]!!, 0.001)
        assertEquals(expected1Rm, result.peak1Rm!!, 0.001)
    }

    @Test
    fun `anchor falls back to first completed working set when Set 1 is blank or uncompleted`() {
        val inclineId = 101L
        val logs = listOf(
            AnchorSetLogPoint(
                exerciseId = inclineId,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 90.0,
                reps = 6,
                isCompleted = false,
                isWarmup = false
            ),
            AnchorSetLogPoint(
                exerciseId = inclineId,
                weekNumber = 1,
                setNumber = 2,
                weightKg = 85.0,
                reps = 8,
                isCompleted = true,
                isWarmup = false
            )
        )

        val result = AnchorProgressionCalculator.computeWeeklyProgression(inclineId, logs)
        val expected1Rm = TrainingCalculators.calculateEpley1Rm(85.0, 8)
        assertEquals(expected1Rm, result.weeklyEpley1Rm[1]!!, 0.001)
    }

    @Test
    fun `pull anchor Wide T-Bar Row plots Set 1 Epley 1RM for both default and swapped sessions`() {
        // Seeded Pull anchor: id = 202L ("Chest-Supported Wide T-Bar Row (Machine)")
        val wideTBarRowId = 202L
        val logs = listOf(
            // Week 1: default Wide T-Bar Row (with a warm-up set logged beforehand)
            AnchorSetLogPoint(
                exerciseId = wideTBarRowId,
                weekNumber = 1,
                setNumber = -1,
                weightKg = 35.0,
                reps = 8,
                isCompleted = true,
                isWarmup = true
            ),
            AnchorSetLogPoint(
                exerciseId = wideTBarRowId,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 70.0,
                reps = 7,
                isCompleted = true,
                isWarmup = false
            ),
            AnchorSetLogPoint(
                exerciseId = wideTBarRowId,
                weekNumber = 1,
                setNumber = 2,
                weightKg = 60.0,
                reps = 10,
                isCompleted = true,
                isWarmup = false
            ),
            // Week 2: session-swapped Pull anchor still persists under exerciseId = 202L
            AnchorSetLogPoint(
                exerciseId = wideTBarRowId,
                weekNumber = 2,
                setNumber = 1,
                weightKg = 75.0,
                reps = 7,
                isCompleted = true,
                isWarmup = false
            )
        )

        val result = AnchorProgressionCalculator.computeWeeklyProgression(wideTBarRowId, logs)
        val w1Expected = TrainingCalculators.calculateEpley1Rm(70.0, 7)
        val w2Expected = TrainingCalculators.calculateEpley1Rm(75.0, 7)

        assertEquals(2, result.weeklyEpley1Rm.size)
        assertEquals(w1Expected, result.weeklyEpley1Rm[1]!!, 0.001)
        assertEquals(w2Expected, result.weeklyEpley1Rm[2]!!, 0.001)
        assertEquals(w1Expected, result.baseline1Rm!!, 0.001)
        assertEquals(w2Expected, result.peak1Rm!!, 0.001)
        assertEquals(w2Expected - w1Expected, result.gainKg!!, 0.001)
    }

    @Test
    fun `warm-up only logs produce empty anchor progression`() {
        val rdlId = 602L
        val logs = listOf(
            AnchorSetLogPoint(
                exerciseId = rdlId,
                weekNumber = 1,
                setNumber = -1,
                weightKg = 60.0,
                reps = 6,
                isCompleted = true,
                isWarmup = true
            )
        )

        val result = AnchorProgressionCalculator.computeWeeklyProgression(rdlId, logs)
        assertEquals(0, result.weeklyEpley1Rm.size)
        assertNull(result.baseline1Rm)
        assertNull(result.peak1Rm)
    }

    @Test
    fun `uncompleted draft Set 1 rows do not plot while completed swapped anchors still plot`() {
        val hackSquatId = 301L
        val logs = listOf(
            // Week 1: uncompleted draft (e.g., pre-filled via Fill Last Week) -> must NOT plot
            AnchorSetLogPoint(
                exerciseId = hackSquatId,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 140.0,
                reps = 8,
                isCompleted = false,
                isWarmup = false
            ),
            // Week 2: completed swapped anchor under canonical exerciseId -> MUST plot
            AnchorSetLogPoint(
                exerciseId = hackSquatId,
                weekNumber = 2,
                setNumber = 1,
                weightKg = 120.0,
                reps = 8,
                isCompleted = true,
                isWarmup = false
            )
        )

        val result = AnchorProgressionCalculator.computeWeeklyProgression(hackSquatId, logs)
        assertEquals(1, result.weeklyEpley1Rm.size)
        assertNull(result.weeklyEpley1Rm[1])
        assertEquals(
            TrainingCalculators.calculateEpley1Rm(120.0, 8),
            result.weeklyEpley1Rm[2]!!,
            0.001
        )
    }
}
