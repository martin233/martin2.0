package com.martin.fitness.domain

import java.util.Locale

enum class WorkoutSessionPhase {
    IDLE,
    ACTIVE,
    COMPLETED
}

data class ResolvedWorkoutDay(
    val effectiveDayOfWeek: Int,
    val isManualOverride: Boolean
)

data class SessionStateSnapshot(
    val startedAtEpochMs: Long? = null,
    val completedAtEpochMs: Long? = null,
    val durationSeconds: Int? = null,
    val totalTonnageKg: Double = 0.0,
    val loggedSetCount: Int = 0
) {
    val phase: WorkoutSessionPhase
        get() = WorkoutSessionLifecycle.resolvePhase(startedAtEpochMs, completedAtEpochMs)
}

/**
 * Pure Kotlin explicit workout session lifecycle & calendar-day resolver.
 */
object WorkoutSessionLifecycle {

    fun resolvePhase(
        startedAtEpochMs: Long?,
        completedAtEpochMs: Long?
    ): WorkoutSessionPhase = when {
        completedAtEpochMs != null -> WorkoutSessionPhase.COMPLETED
        startedAtEpochMs != null -> WorkoutSessionPhase.ACTIVE
        else -> WorkoutSessionPhase.IDLE
    }

    /**
     * Resolves the active day of week for Today:
     * - Defaults to [calendarDayOfWeek] (1..7) when [manualOverrideDay] is null or matches today.
     * - Marks [ResolvedWorkoutDay.isManualOverride] true only when viewing a non-today day.
     */
    fun resolveWorkoutDay(
        calendarDayOfWeek: Int,
        manualOverrideDay: Int?
    ): ResolvedWorkoutDay {
        val cal = calendarDayOfWeek.coerceIn(1, 7)
        val override = manualOverrideDay?.coerceIn(1, 7)
        return if (override == null || override == cal) {
            ResolvedWorkoutDay(effectiveDayOfWeek = cal, isManualOverride = false)
        } else {
            ResolvedWorkoutDay(effectiveDayOfWeek = override, isManualOverride = true)
        }
    }

    /**
     * Normalizes a day selection from the Plan 7-day hub:
     * returns null (clearing manual override) if the user tapped today's own calendar day.
     */
    fun normalizeDayOverride(
        calendarDayOfWeek: Int,
        selectedDayOfWeek: Int
    ): Int? {
        val cal = calendarDayOfWeek.coerceIn(1, 7)
        val selected = selectedDayOfWeek.coerceIn(1, 7)
        return if (selected == cal) null else selected
    }

    /**
     * Drift-free live elapsed clock formatter: `MM:SS` under 1 hour, `H:MM:SS` at/above 1 hour.
     */
    fun formatLiveClock(elapsedSeconds: Int): String {
        val safe = elapsedSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun startWorkout(current: SessionStateSnapshot, nowMs: Long): SessionStateSnapshot {
        if (current.startedAtEpochMs != null && current.completedAtEpochMs == null) {
            return current
        }
        return current.copy(
            startedAtEpochMs = nowMs,
            completedAtEpochMs = null,
            durationSeconds = null
        )
    }

    /**
     * Forgiving gym guard: checking off a working set while IDLE automatically starts the timer.
     */
    fun onWorkingSetCheckedOff(current: SessionStateSnapshot, nowMs: Long): SessionStateSnapshot {
        val updatedSets = current.loggedSetCount + 1
        return if (current.startedAtEpochMs == null && current.completedAtEpochMs == null) {
            current.copy(
                startedAtEpochMs = nowMs,
                loggedSetCount = updatedSets
            )
        } else {
            current.copy(loggedSetCount = updatedSets)
        }
    }

    /**
     * Restarts elapsed timer to 00:00 while preserving logged sets intact.
     */
    fun resetTimer(current: SessionStateSnapshot, nowMs: Long): SessionStateSnapshot =
        current.copy(
            startedAtEpochMs = nowMs,
            completedAtEpochMs = null,
            durationSeconds = null
        )

    /**
     * Cancels the workout, clearing all logged sets and returning the session to IDLE.
     */
    fun cancelAndClearWorkout(): SessionStateSnapshot = SessionStateSnapshot()

    /**
     * Commits the pre-reviewed workout using the user-edited duration (clamped >= 1 min)
     * rather than raw wall-clock elapsed time.
     */
    fun finishWorkout(
        current: SessionStateSnapshot,
        editedDurationMinutes: Int,
        totalTonnageKg: Double,
        nowMs: Long
    ): SessionStateSnapshot {
        val safeSeconds = editedDurationMinutes.coerceIn(1, 240) * 60
        val started = current.startedAtEpochMs ?: (nowMs - safeSeconds * 1_000L)
        return current.copy(
            startedAtEpochMs = started,
            completedAtEpochMs = nowMs,
            durationSeconds = safeSeconds,
            totalTonnageKg = totalTonnageKg.coerceAtLeast(0.0)
        )
    }

    /**
     * Resumes a completed workout by back-calculating `startedAtEpochMs = nowMs - (previousDurationSeconds * 1000L)`
     * so the live clock picks up cleanly from the saved duration.
     */
    fun resumeWorkout(current: SessionStateSnapshot, nowMs: Long): SessionStateSnapshot {
        val previousSeconds = (current.durationSeconds ?: 0).coerceAtLeast(0)
        return current.copy(
            startedAtEpochMs = nowMs - previousSeconds * 1_000L,
            completedAtEpochMs = null,
            durationSeconds = null
        )
    }
}
