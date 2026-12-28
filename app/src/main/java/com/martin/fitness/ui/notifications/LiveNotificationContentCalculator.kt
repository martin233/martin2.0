package com.martin.fitness.ui.notifications

import androidx.core.app.NotificationCompat
import com.martin.fitness.ui.timer.RestTimerClockMath
import com.martin.fitness.ui.timer.RestTimerState

enum class LivePillMode {
    NONE,
    TEST_PILL,
    RESTING,
    ACTIVE_WORKOUT
}

data class ActiveWorkoutLiveState(
    val isActive: Boolean = false,
    val dayTitle: String = "",
    val startedAtEpochMs: Long = 0L,
    val completedWorkingSets: Int = 0,
    val totalWorkingSets: Int = 0,
    val nextExerciseName: String? = null
)

data class TestLivePillState(
    val isActive: Boolean = false,
    val endWallClockMs: Long = 0L,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 15
)

enum class LiveNotificationAction {
    SUB_15S,
    ADD_15S,
    SKIP,
    OPEN
}

/**
 * Pure, deterministic specification for the unified Android 16 / ColorOS Live Pill & Lockscreen
 * ongoing notification. Guarantees all Android 16 promotion requirements:
 * - Non-empty title, ongoing=true, requestPromotedOngoing=true
 * - Native chronometer ticking WITHOUT shortCriticalText while running (so status bar & lockscreen
 *   pills show the live ticking clock), and shortCriticalText="Paused" only when chronometer is off
 * - ProgressStyle value 0..100 (zero RemoteViews, zero colorized, zero groupSummary)
 * - Public vs private lockscreen visibility controlled by NotificationSettings
 */
data class LiveNotificationSpec(
    val mode: LivePillMode,
    val title: String,
    val contentText: String,
    val progressPercent: Int,
    val progressMax: Int = 100,
    val usesChronometer: Boolean,
    val chronometerCountDown: Boolean,
    val whenEpochMs: Long,
    val showWhen: Boolean,
    val shortCriticalText: String?,
    val visibility: Int,
    val ongoing: Boolean = true,
    val requestPromotedOngoing: Boolean = true,
    val colorized: Boolean = false,
    val actions: List<LiveNotificationAction>
)

object LiveNotificationContentCalculator {

    fun compute(
        settings: NotificationSettings,
        restTimer: RestTimerState,
        restEndWallClockMs: Long,
        activeWorkout: ActiveWorkoutLiveState,
        testPill: TestLivePillState = TestLivePillState(),
        userDismissedCurrent: Boolean = false
    ): LiveNotificationSpec? {
        val visibility = if (settings.showLockscreenDetails) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_PRIVATE
        }

        // 1. Test Live Pill (15s promoted countdown triggered from Settings)
        if (testPill.isActive && testPill.remainingSeconds > 0) {
            val total = testPill.totalSeconds.coerceAtLeast(1)
            val pct = ((testPill.remainingSeconds.toFloat() / total.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)
            return LiveNotificationSpec(
                mode = LivePillMode.TEST_PILL,
                title = "Test Live Pill · ${total}s",
                contentText = "Status bar & lockscreen live pill preview",
                progressPercent = pct,
                usesChronometer = true,
                chronometerCountDown = true,
                whenEpochMs = testPill.endWallClockMs,
                showWhen = true,
                // Omit shortCriticalText while chronometer is ticking so pill displays live countdown
                shortCriticalText = null,
                visibility = visibility,
                actions = listOf(LiveNotificationAction.SKIP)
            )
        }

        if (userDismissedCurrent) {
            return null
        }

        // 2. Resting Mode (Highest training priority when Rest Timer is active)
        val restRunningOrPaused = restTimer.isActive && !restTimer.finishedAlert && restTimer.remainingSeconds > 0
        if (restRunningOrPaused && settings.liveRestTimerPillEnabled) {
            val exerciseLabel = restTimer.exerciseName.ifBlank { "Next Set" }
            val daySuffix = restTimer.dayTitle.ifBlank { activeWorkout.dayTitle }
            val subtitle = buildString {
                if (restTimer.nextSetLabel.isNotBlank()) {
                    append("Next: ")
                    append(restTimer.nextSetLabel)
                } else {
                    append("Next set ready at 0:00")
                }
                if (daySuffix.isNotBlank()) {
                    append(" · ")
                    append(daySuffix)
                }
            }
            val total = restTimer.totalSeconds.coerceAtLeast(1)
            val progressPct = ((restTimer.remainingSeconds.toFloat() / total.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)

            return if (restTimer.isPaused) {
                LiveNotificationSpec(
                    mode = LivePillMode.RESTING,
                    title = "Rest Paused · $exerciseLabel",
                    contentText = "${RestTimerClockMath.formatCountdown(restTimer.remainingSeconds)} left · $subtitle",
                    progressPercent = progressPct,
                    usesChronometer = false,
                    chronometerCountDown = false,
                    whenEpochMs = 0L,
                    showWhen = false,
                    shortCriticalText = "Paused",
                    visibility = visibility,
                    actions = listOf(
                        LiveNotificationAction.SUB_15S,
                        LiveNotificationAction.ADD_15S,
                        LiveNotificationAction.SKIP
                    )
                )
            } else {
                LiveNotificationSpec(
                    mode = LivePillMode.RESTING,
                    title = "Rest · $exerciseLabel",
                    contentText = subtitle,
                    progressPercent = progressPct,
                    usesChronometer = true,
                    chronometerCountDown = true,
                    whenEpochMs = restEndWallClockMs,
                    showWhen = true,
                    // Omit shortCriticalText when chronometer is actively ticking
                    shortCriticalText = null,
                    visibility = visibility,
                    actions = listOf(
                        LiveNotificationAction.SUB_15S,
                        LiveNotificationAction.ADD_15S,
                        LiveNotificationAction.SKIP
                    )
                )
            }
        }

        // 3. Active Workout Mode (Live session running and no rest timer active)
        if (activeWorkout.isActive && activeWorkout.startedAtEpochMs > 0L && settings.liveWorkoutPillEnabled) {
            val safeTotal = activeWorkout.totalWorkingSets.coerceAtLeast(1)
            val safeCompleted = activeWorkout.completedWorkingSets.coerceIn(0, safeTotal)
            val progressPct = ((safeCompleted.toFloat() / safeTotal.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)
            val title = activeWorkout.dayTitle.ifBlank { "Active Workout" }
            val nextEx = activeWorkout.nextExerciseName?.takeIf { it.isNotBlank() }
            val subtitle = if (nextEx != null) {
                "$safeCompleted/${activeWorkout.totalWorkingSets} sets · Next: $nextEx"
            } else if (activeWorkout.totalWorkingSets > 0) {
                "$safeCompleted/${activeWorkout.totalWorkingSets} sets completed"
            } else {
                "Workout in progress"
            }

            return LiveNotificationSpec(
                mode = LivePillMode.ACTIVE_WORKOUT,
                title = title,
                contentText = subtitle,
                progressPercent = progressPct,
                usesChronometer = true,
                chronometerCountDown = false,
                whenEpochMs = activeWorkout.startedAtEpochMs,
                showWhen = true,
                // Omit shortCriticalText while chronometer is actively ticking
                shortCriticalText = null,
                visibility = visibility,
                actions = listOf(LiveNotificationAction.OPEN)
            )
        }

        // 4. Teardown
        return null
    }

    /**
     * Coarse 5-second progress bucket used to update ProgressStyle smoothly during countdowns
     * without spamming NotificationManager.notify() every second.
     */
    fun coarseProgressBucket(remainingSeconds: Int, stepSeconds: Int = 5): Int =
        (remainingSeconds.coerceAtLeast(0) + stepSeconds - 1) / stepSeconds
}
