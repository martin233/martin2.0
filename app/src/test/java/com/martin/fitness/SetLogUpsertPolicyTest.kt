package com.martin.fitness

import com.martin.fitness.data.repository.SetLogUpsertPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetLogUpsertPolicyTest {

    @Test
    fun fieldOnlyFocusLossFlush_afterCheckOff_preservesIsCompletedTrueAndLatestValues() {
        val checkedAt = 1_750_000_100_000L

        // 1. User taps check-off on Set 1 (explicit isCompleted = true)
        val afterCheckOff = SetLogUpsertPolicy.merge(
            existing = null,
            mesocycleId = 1L,
            weekNumber = 2,
            dayOfWeek = 1,
            exerciseId = 101L,
            setNumber = 1,
            weightKg = 102.5,
            reps = 8,
            rir = 2.0,
            isCompleted = true,
            isWarmup = false,
            nowMillis = checkedAt
        )
        assertTrue(afterCheckOff.isCompleted)
        assertEquals(checkedAt, afterCheckOff.completedAtMillis)
        assertEquals(102.5, afterCheckOff.weightKg!!, 0.001)
        assertEquals(8, afterCheckOff.reps)
        assertEquals(2.0, afterCheckOff.rir!!, 0.001)

        // 2. Trailing focus-loss flush arrives immediately after (isCompleted = null)
        val afterFocusLossFlush = SetLogUpsertPolicy.merge(
            existing = afterCheckOff,
            mesocycleId = 1L,
            weekNumber = 2,
            dayOfWeek = 1,
            exerciseId = 101L,
            setNumber = 1,
            weightKg = 102.5,
            reps = 8,
            rir = 2.0,
            isCompleted = null,
            isWarmup = false,
            nowMillis = checkedAt + 25L
        )
        assertTrue(
            "Field-only focus-loss flush must NEVER overwrite isCompleted back to false",
            afterFocusLossFlush.isCompleted
        )
        assertEquals(checkedAt, afterFocusLossFlush.completedAtMillis)
        assertEquals(102.5, afterFocusLossFlush.weightKg!!, 0.001)
        assertEquals(8, afterFocusLossFlush.reps)
        assertEquals(2.0, afterFocusLossFlush.rir!!, 0.001)
    }

    @Test
    fun fieldEditOnCompletedSet_updatesValuesWithoutClearingCompletion_andExplicitUncheckClearsIt() {
        val checkedAt = 1_750_000_200_000L
        val completed = SetLogUpsertPolicy.merge(
            existing = null,
            mesocycleId = 1L,
            weekNumber = 2,
            dayOfWeek = 1,
            exerciseId = 101L,
            setNumber = 2,
            weightKg = 85.0,
            reps = 10,
            rir = 2.0,
            isCompleted = true,
            isWarmup = false,
            nowMillis = checkedAt
        )

        // Editing reps/weight on an already completed set (isCompleted = null) keeps completion & timestamp
        val edited = SetLogUpsertPolicy.merge(
            existing = completed,
            mesocycleId = 1L,
            weekNumber = 2,
            dayOfWeek = 1,
            exerciseId = 101L,
            setNumber = 2,
            weightKg = 87.5,
            reps = 11,
            rir = 1.5,
            isCompleted = null,
            isWarmup = false,
            nowMillis = checkedAt + 5_000L
        )
        assertTrue(edited.isCompleted)
        assertEquals(checkedAt, edited.completedAtMillis)
        assertEquals(87.5, edited.weightKg!!, 0.001)
        assertEquals(11, edited.reps)
        assertEquals(1.5, edited.rir!!, 0.001)

        // Explicit uncheck (isCompleted = false) clears completion and timestamp while keeping values
        val unchecked = SetLogUpsertPolicy.merge(
            existing = edited,
            mesocycleId = 1L,
            weekNumber = 2,
            dayOfWeek = 1,
            exerciseId = 101L,
            setNumber = 2,
            weightKg = 87.5,
            reps = 11,
            rir = 1.5,
            isCompleted = false,
            isWarmup = false,
            nowMillis = checkedAt + 8_000L
        )
        assertFalse(unchecked.isCompleted)
        assertNull(unchecked.completedAtMillis)
        assertEquals(87.5, unchecked.weightKg!!, 0.001)
    }

    @Test
    fun fieldEditOnNewUncompletedSet_defaultsIsCompletedToFalse() {
        val draft = SetLogUpsertPolicy.merge(
            existing = null,
            mesocycleId = 1L,
            weekNumber = 1,
            dayOfWeek = 1,
            exerciseId = 101L,
            setNumber = 1,
            weightKg = 80.0,
            reps = null,
            rir = null,
            isCompleted = null,
            isWarmup = false,
            nowMillis = 1_750_000_000_000L
        )
        assertFalse(draft.isCompleted)
        assertNull(draft.completedAtMillis)
        assertEquals(80.0, draft.weightKg!!, 0.001)
    }
}
