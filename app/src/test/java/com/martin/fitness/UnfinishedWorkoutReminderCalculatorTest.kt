package com.martin.fitness

import com.martin.fitness.domain.UnfinishedWorkoutReminderCalculator
import com.martin.fitness.ui.notifications.NotificationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnfinishedWorkoutReminderCalculatorTest {

    private val minMs = 60_000L

    @Test
    fun activeWorkoutWithRecentSet_doesNotTrigger() {
        val startMs = 1_000_000L
        val lastSetMs = startMs + 25 * minMs
        val nowMs = lastSetMs + 15 * minMs // Only 15m since last set (< 30m threshold)

        assertFalse(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = lastSetMs,
                nowMs = nowMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = true
            )
        )
    }

    @Test
    fun activeWorkoutPastInactivityThreshold_triggers() {
        val startMs = 1_000_000L
        val lastSetMs = startMs + 42 * minMs
        val nowMs = lastSetMs + 30 * minMs // Exactly 30m inactive

        assertTrue(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = lastSetMs,
                nowMs = nowMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = true
            )
        )
    }

    @Test
    fun activeRestTimerTicking_suppressesTrigger_whilePausedDoesNotBlock() {
        val startMs = 1_000_000L
        val lastSetMs = startMs + 10 * minMs
        val nowMs = lastSetMs + 45 * minMs

        // Actively ticking rest timer suppresses reminder
        assertFalse(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = lastSetMs,
                nowMs = nowMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = true,
                enabled = true
            )
        )

        // Forgotten paused rest timer passes isRestTimerActivelyTicking = false -> triggers
        assertTrue(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = lastSetMs,
                nowMs = nowMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = true
            )
        )
    }

    @Test
    fun completedIdleOrDisabledWorkout_doesNotTrigger() {
        val startMs = 1_000_000L
        val nowMs = startMs + 90 * minMs

        // Completed session
        assertFalse(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = startMs + 50 * minMs,
                lastSetLoggedEpochMs = startMs + 48 * minMs,
                reminderAnchorEpochMs = startMs + 48 * minMs,
                nowMs = nowMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = true
            )
        )

        // Idle / canceled session (startedAt == null)
        assertFalse(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = null,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = 0L,
                reminderAnchorEpochMs = 0L,
                nowMs = nowMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = true
            )
        )

        // Disabled in Settings
        assertFalse(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = startMs + 20 * minMs,
                reminderAnchorEpochMs = startMs + 20 * minMs,
                nowMs = nowMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = false
            )
        )
    }

    @Test
    fun snoozePushesOutReminderWithoutInflatingSuggestedDuration() {
        val startMs = 1_000_000L
        val lastSetMs = startMs + 48 * minMs
        val snoozeMs = lastSetMs + 30 * minMs // User tapped "Still Training (+30m)"
        val afterSnoozeCheckMs = snoozeMs + 15 * minMs // 15m after snooze -> suppressed
        val secondTriggerMs = snoozeMs + 30 * minMs // 30m after snooze -> triggers again

        assertFalse(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = snoozeMs,
                nowMs = afterSnoozeCheckMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = true
            )
        )

        assertTrue(
            UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
                sessionStartedAtMs = startMs,
                sessionCompletedAtMs = null,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = snoozeMs,
                nowMs = secondTriggerMs,
                timeoutMinutes = 30,
                isRestTimerActivelyTicking = false,
                enabled = true
            )
        )

        // Even after snoozing + 30m idle (108m total wall clock), suggested duration stays 48m from lastSetMs!
        assertEquals(
            48,
            UnfinishedWorkoutReminderCalculator.suggestedDurationMinutes(
                sessionStartedAtMs = startMs,
                lastSetLoggedEpochMs = lastSetMs,
                nowMs = secondTriggerMs
            )
        )
    }

    @Test
    fun suggestedDurationMinutes_excludesPostGymIdleAndClampsMinimumOneMinute() {
        val startMs = 10_000_000L

        // Logged last set 30s after start -> clamps cleanly to 1 min (not 0)
        assertEquals(
            1,
            UnfinishedWorkoutReminderCalculator.suggestedDurationMinutes(
                sessionStartedAtMs = startMs,
                lastSetLoggedEpochMs = startMs + 20_000L,
                nowMs = startMs + 45 * minMs
            )
        )

        // No sets logged after start -> falls back to live elapsed minutes
        assertEquals(
            35,
            UnfinishedWorkoutReminderCalculator.suggestedDurationMinutes(
                sessionStartedAtMs = startMs,
                lastSetLoggedEpochMs = 0L,
                nowMs = startMs + 35 * minMs
            )
        )
    }

    @Test
    fun remainingDelayMillis_respectsAlreadyElapsedInactivityAndClampsToOneSecond() {
        val startMs = 1_000_000L
        val lastSetMs = startMs + 20 * minMs
        val nowMs = lastSetMs + 18 * minMs // Already 18m inactive

        // User shortens timeout from 45m -> 20m: remaining delay is 2m
        assertEquals(
            2 * minMs,
            UnfinishedWorkoutReminderCalculator.remainingDelayMillis(
                sessionStartedAtMs = startMs,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = lastSetMs,
                nowMs = nowMs,
                timeoutMinutes = 20
            )
        )

        // Already past threshold -> clamps safely to 1,000 ms
        assertEquals(
            1_000L,
            UnfinishedWorkoutReminderCalculator.remainingDelayMillis(
                sessionStartedAtMs = startMs,
                lastSetLoggedEpochMs = lastSetMs,
                reminderAnchorEpochMs = lastSetMs,
                nowMs = lastSetMs + 25 * minMs,
                timeoutMinutes = 20
            )
        )
    }

    @Test
    fun notificationSettingsDefaults_enableUnfinishedReminderAtThirtyMinutes() {
        val defaults = NotificationSettings()
        assertTrue(defaults.unfinishedWorkoutReminderEnabled)
        assertEquals(30, defaults.unfinishedWorkoutTimeoutMinutes)
        assertEquals(0L, defaults.lastSetLoggedEpochMs)
        assertEquals(0L, defaults.reminderAnchorEpochMs)
    }
}
