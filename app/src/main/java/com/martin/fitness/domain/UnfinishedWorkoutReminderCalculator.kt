package com.martin.fitness.domain

/**
 * Pure Kotlin evaluator for the Unfinished Workout Inactivity Reminder.
 *
 * Keeps [lastSetLoggedEpochMs] distinct from [reminderAnchorEpochMs] so snoozing ("Still Training")
 * pushes out the next reminder without inflating [suggestedDurationMinutes] if the user later
 * finishes without logging another set.
 */
object UnfinishedWorkoutReminderCalculator {

    val TIMEOUT_OPTIONS_MINUTES: List<Int> = listOf(20, 30, 45, 60)
    const val DEFAULT_TIMEOUT_MINUTES: Int = 30

    /**
     * Computes the effective anchor timestamp for inactivity checks.
     */
    fun effectiveReminderAnchorMs(
        sessionStartedAtMs: Long,
        lastSetLoggedEpochMs: Long,
        reminderAnchorEpochMs: Long
    ): Long = maxOf(sessionStartedAtMs, lastSetLoggedEpochMs, reminderAnchorEpochMs)

    /**
     * Returns true iff an active, uncompleted workout session has been inactive for at least
     * [timeoutMinutes], reminders are [enabled], and no rest timer is actively ticking.
     */
    fun shouldTriggerReminder(
        sessionStartedAtMs: Long?,
        sessionCompletedAtMs: Long?,
        lastSetLoggedEpochMs: Long,
        reminderAnchorEpochMs: Long,
        nowMs: Long,
        timeoutMinutes: Int,
        isRestTimerActivelyTicking: Boolean,
        enabled: Boolean
    ): Boolean {
        if (!enabled) return false
        if (sessionStartedAtMs == null || sessionStartedAtMs <= 0L) return false
        if (sessionCompletedAtMs != null) return false
        if (isRestTimerActivelyTicking) return false
        if (timeoutMinutes <= 0) return false

        val anchor = effectiveReminderAnchorMs(
            sessionStartedAtMs = sessionStartedAtMs,
            lastSetLoggedEpochMs = lastSetLoggedEpochMs,
            reminderAnchorEpochMs = reminderAnchorEpochMs
        )
        val timeoutMs = timeoutMinutes * 60_000L
        return (nowMs - anchor) >= timeoutMs
    }

    /**
     * Computes remaining delay in milliseconds until the next inactivity threshold is reached,
     * clamped to at least 1,000 ms for safe WorkManager scheduling.
     */
    fun remainingDelayMillis(
        sessionStartedAtMs: Long,
        lastSetLoggedEpochMs: Long,
        reminderAnchorEpochMs: Long,
        nowMs: Long,
        timeoutMinutes: Int
    ): Long {
        val anchor = effectiveReminderAnchorMs(
            sessionStartedAtMs = sessionStartedAtMs,
            lastSetLoggedEpochMs = lastSetLoggedEpochMs,
            reminderAnchorEpochMs = reminderAnchorEpochMs
        )
        val timeoutMs = timeoutMinutes.coerceAtLeast(1) * 60_000L
        return (anchor + timeoutMs - nowMs).coerceAtLeast(1_000L)
    }

    /**
     * Suggests a realistic workout duration when finishing from an inactivity reminder:
     * uses [lastSetLoggedEpochMs] - [sessionStartedAtMs] (excluding post-gym idle/snooze time)
     * whenever a set was logged after the session started; otherwise falls back to live elapsed minutes.
     */
    fun suggestedDurationMinutes(
        sessionStartedAtMs: Long,
        lastSetLoggedEpochMs: Long,
        nowMs: Long
    ): Int {
        val endMs = if (lastSetLoggedEpochMs > sessionStartedAtMs) {
            lastSetLoggedEpochMs
        } else {
            nowMs
        }
        val elapsedMs = (endMs - sessionStartedAtMs).coerceAtLeast(0L)
        return ((elapsedMs + 30_000L) / 60_000L).toInt().coerceIn(1, 240)
    }

    /**
     * Computes whole minutes elapsed since the last logged set (or session start if no sets logged).
     */
    fun minutesSinceLastSet(
        sessionStartedAtMs: Long,
        lastSetLoggedEpochMs: Long,
        nowMs: Long
    ): Int {
        val refMs = if (lastSetLoggedEpochMs > sessionStartedAtMs) lastSetLoggedEpochMs else sessionStartedAtMs
        return ((nowMs - refMs).coerceAtLeast(0L) / 60_000L).toInt().coerceAtLeast(1)
    }
}
