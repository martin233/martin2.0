package com.martin.fitness

import com.martin.fitness.domain.SessionStateSnapshot
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.domain.WorkoutSessionPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutSessionLifecycleTest {

    @Test
    fun startWorkout_transitionsIdleToActive() {
        val idle = SessionStateSnapshot()
        assertEquals(WorkoutSessionPhase.IDLE, idle.phase)

        val started = WorkoutSessionLifecycle.startWorkout(idle, nowMs = 1_000_000L)
        assertEquals(WorkoutSessionPhase.ACTIVE, started.phase)
        assertEquals(1_000_000L, started.startedAtEpochMs)
        assertNull(started.completedAtEpochMs)
        assertNull(started.durationSeconds)
    }

    @Test
    fun startWorkout_isIdempotentWhenAlreadyActive() {
        val active = SessionStateSnapshot(startedAtEpochMs = 1_000_000L, loggedSetCount = 3)
        val again = WorkoutSessionLifecycle.startWorkout(active, nowMs = 1_500_000L)
        assertEquals(1_000_000L, again.startedAtEpochMs)
        assertEquals(3, again.loggedSetCount)
    }

    @Test
    fun onWorkingSetCheckedOff_forgivingAutoStartFromIdle() {
        val idle = SessionStateSnapshot()
        val afterFirstSet = WorkoutSessionLifecycle.onWorkingSetCheckedOff(idle, nowMs = 2_000_000L)

        assertEquals(WorkoutSessionPhase.ACTIVE, afterFirstSet.phase)
        assertEquals(2_000_000L, afterFirstSet.startedAtEpochMs)
        assertEquals(1, afterFirstSet.loggedSetCount)

        val afterSecondSet = WorkoutSessionLifecycle.onWorkingSetCheckedOff(afterFirstSet, nowMs = 2_120_000L)
        assertEquals(2_000_000L, afterSecondSet.startedAtEpochMs)
        assertEquals(2, afterSecondSet.loggedSetCount)
    }

    @Test
    fun resetTimer_restartsClockWhilePreservingLoggedSets() {
        val active = SessionStateSnapshot(startedAtEpochMs = 1_000_000L, loggedSetCount = 7)
        val reset = WorkoutSessionLifecycle.resetTimer(active, nowMs = 3_000_000L)

        assertEquals(WorkoutSessionPhase.ACTIVE, reset.phase)
        assertEquals(3_000_000L, reset.startedAtEpochMs)
        assertNull(reset.completedAtEpochMs)
        assertEquals(7, reset.loggedSetCount)
    }

    @Test
    fun cancelAndClearWorkout_clearsSetsAndReturnsToIdle() {
        val cleared = WorkoutSessionLifecycle.cancelAndClearWorkout()
        assertEquals(WorkoutSessionPhase.IDLE, cleared.phase)
        assertNull(cleared.startedAtEpochMs)
        assertNull(cleared.completedAtEpochMs)
        assertNull(cleared.durationSeconds)
        assertEquals(0.0, cleared.totalTonnageKg, 0.001)
        assertEquals(0, cleared.loggedSetCount)
    }

    @Test
    fun finishWorkout_persistsEditedDurationOverRawWallClock() {
        val startMs = 10_000_000L
        val finishMs = startMs + 95 * 60 * 1_000L // 95 min elapsed wall clock (user logged late)
        val active = SessionStateSnapshot(startedAtEpochMs = startMs, loggedSetCount = 18)

        val finished = WorkoutSessionLifecycle.finishWorkout(
            current = active,
            editedDurationMinutes = 52,
            totalTonnageKg = 11_450.5,
            nowMs = finishMs
        )

        assertEquals(WorkoutSessionPhase.COMPLETED, finished.phase)
        assertEquals(finishMs, finished.completedAtEpochMs)
        assertEquals(52 * 60, finished.durationSeconds)
        assertEquals(11_450.5, finished.totalTonnageKg, 0.001)
    }

    @Test
    fun finishWorkout_clampsDurationToValidBounds() {
        val active = SessionStateSnapshot(startedAtEpochMs = 5_000_000L)
        val minClamped = WorkoutSessionLifecycle.finishWorkout(active, editedDurationMinutes = 0, totalTonnageKg = 500.0, nowMs = 5_060_000L)
        assertEquals(60, minClamped.durationSeconds)

        val maxClamped = WorkoutSessionLifecycle.finishWorkout(active, editedDurationMinutes = 999, totalTonnageKg = 500.0, nowMs = 5_060_000L)
        assertEquals(240 * 60, maxClamped.durationSeconds)
    }

    @Test
    fun resumeWorkout_backCalculatesStartTimeFromSavedDuration() {
        val completed = SessionStateSnapshot(
            startedAtEpochMs = 1_000_000L,
            completedAtEpochMs = 4_000_000L,
            durationSeconds = 52 * 60,
            totalTonnageKg = 9_800.0,
            loggedSetCount = 16
        )
        val resumeNowMs = 10_000_000L
        val resumed = WorkoutSessionLifecycle.resumeWorkout(completed, nowMs = resumeNowMs)

        assertEquals(WorkoutSessionPhase.ACTIVE, resumed.phase)
        assertNull(resumed.completedAtEpochMs)
        assertNull(resumed.durationSeconds)
        assertEquals(resumeNowMs - (52 * 60 * 1_000L), resumed.startedAtEpochMs)
        assertEquals(16, resumed.loggedSetCount)
    }

    @Test
    fun formatLiveClock_formatsUnderAndOverOneHour() {
        assertEquals("00:00", WorkoutSessionLifecycle.formatLiveClock(0))
        assertEquals("00:09", WorkoutSessionLifecycle.formatLiveClock(9))
        assertEquals("05:42", WorkoutSessionLifecycle.formatLiveClock(5 * 60 + 42))
        assertEquals("59:59", WorkoutSessionLifecycle.formatLiveClock(59 * 60 + 59))
        assertEquals("1:00:00", WorkoutSessionLifecycle.formatLiveClock(3600))
        assertEquals("1:14:05", WorkoutSessionLifecycle.formatLiveClock(3600 + 14 * 60 + 5))
    }

    @Test
    fun resolveWorkoutDay_handlesCalendarDefaultAndManualOverride() {
        // Default calendar day (e.g., Wednesday = 3)
        val defaultDay = WorkoutSessionLifecycle.resolveWorkoutDay(calendarDayOfWeek = 3, manualOverrideDay = null)
        assertEquals(3, defaultDay.effectiveDayOfWeek)
        assertFalse(defaultDay.isManualOverride)

        // Manual override to Friday (5)
        val overridden = WorkoutSessionLifecycle.resolveWorkoutDay(calendarDayOfWeek = 3, manualOverrideDay = 5)
        assertEquals(5, overridden.effectiveDayOfWeek)
        assertTrue(overridden.isManualOverride)

        // Manual override matching calendar day clears override flag
        val sameAsToday = WorkoutSessionLifecycle.resolveWorkoutDay(calendarDayOfWeek = 3, manualOverrideDay = 3)
        assertEquals(3, sameAsToday.effectiveDayOfWeek)
        assertFalse(sameAsToday.isManualOverride)

        // normalizeDayOverride returns null when tapping today's own calendar day in Plan
        assertNull(WorkoutSessionLifecycle.normalizeDayOverride(calendarDayOfWeek = 3, selectedDayOfWeek = 3))
        assertEquals(5, WorkoutSessionLifecycle.normalizeDayOverride(calendarDayOfWeek = 3, selectedDayOfWeek = 5))
    }
}
