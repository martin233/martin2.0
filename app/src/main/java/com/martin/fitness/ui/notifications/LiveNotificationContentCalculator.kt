package com.martin.fitness.ui.notifications

import androidx.core.app.NotificationCompat
import com.martin.fitness.ui.timer.RestTimerClockMath
import com.martin.fitness.ui.timer.RestTimerState
import kotlin.math.roundToInt

enum class LivePillMode {
    NONE,
    TEST_PILL,
    RESTING,
    ACTIVE_WORKOUT
}

enum class LiveNotificationIcon {
    WORKOUT_DUMBBELL,
    REST_STOPWATCH
}

data class ActiveWorkoutLiveState(
    val isActive: Boolean = false,
    val dayTitle: String = "",
    val weekNumber: Int = 1,
    val dayOfWeek: Int = 1,
    val startedAtEpochMs: Long = 0L,
    val completedWorkingSets: Int = 0,
    val totalWorkingSets: Int = 0,
    val nextExerciseName: String? = null,
    val nextExerciseSetSummary: String? = null
)

data class TestLivePillState(
    val isActive: Boolean = false,
    val fixedEndWallClockMs: Long = 0L,
    val remainingMs: Long = 0L,
    val totalDurationMs: Long = 15_000L
)

enum class LiveNotificationAction {
    SUB_15S,
    ADD_15S,
    SKIP,
    OPEN,
    FINISH
}

/**
 * Pure, deterministic specification for the unified Android 16 / ColorOS Live Pill & Lockscreen
 * ongoing notification. Guarantees all Android 16 promotion requirements:
 * - Non-empty title, ongoing=true, requestPromotedOngoing=true, colorized=false
 * - Native chronometer ticking WITHOUT shortCriticalText while running (so status bar & lockscreen
 *   pills show the live ticking clock), and shortCriticalText="Paused" only when chronometer is off
 * - High-resolution ProgressStyle 0..1000 (zero RemoteViews, zero colorized, zero groupSummary)
 * - Dynamic promotion-safe accent colors & distinct mode icons (Blue dumbbell vs Green/Amber/Red/Slate stopwatch)
 */
data class LiveNotificationSpec(
    val mode: LivePillMode,
    val icon: LiveNotificationIcon,
    val accentColorArgb: Int,
    val title: String,
    val subText: String?,
    val contentText: String,
    val progressValue: Int,
    val progressMax: Int = LiveNotificationContentCalculator.PROGRESS_MAX,
    val usesChronometer: Boolean,
    val chronometerCountDown: Boolean,
    val whenEpochMs: Long,
    val showWhen: Boolean,
    val shortCriticalText: String?,
    val visibility: Int,
    val ongoing: Boolean = true,
    val requestPromotedOngoing: Boolean = true,
    val colorized: Boolean = false,
    val weekNumber: Int = 1,
    val dayOfWeek: Int = 1,
    val actions: List<LiveNotificationAction>
)

object LiveNotificationContentCalculator {

    const val PROGRESS_MAX: Int = 1000

    const val COLOR_ACTIVE_WORKOUT_BLUE: Int = 0xFF0A84FF.toInt()
    const val COLOR_REST_GREEN: Int = 0xFF30D158.toInt()
    const val COLOR_REST_AMBER: Int = 0xFFFFB800.toInt()
    const val COLOR_REST_RED: Int = 0xFFFF453A.toInt()
    const val COLOR_REST_PAUSED_SLATE: Int = 0xFF8E8E93.toInt()

    /**
     * Computes high-resolution 0..1000 progress for smooth 1-second ProgressStyle drain.
     */
    fun computeHighResProgress(remainingMs: Long, totalDurationMs: Long): Int {
        val safeTotal = totalDurationMs.coerceAtLeast(1L)
        val safeRemaining = remainingMs.coerceIn(0L, safeTotal)
        return ((safeRemaining.toDouble() / safeTotal.toDouble()) * PROGRESS_MAX.toDouble())
            .roundToInt()
            .coerceIn(0, PROGRESS_MAX)
    }

    /**
     * Traffic-light phase color for rest countdowns:
     * - Paused -> Muted Slate (0xFF8E8E93)
     * - > 50% remaining -> Emerald Green (0xFF30D158)
     * - 20%..50% remaining -> Warm Amber (0xFFFFB800)
     * - <= 20% remaining (or <= 10s on real rests >= 20s) -> Urgent Red (0xFFFF453A)
     *
     * Note: For the 15s Test Live Pill (`totalDurationMs < 20_000L`), uses the percentage thresholds
     * directly so 15–8s renders Green, 7–4s Amber, and 3–0s Red.
     */
    fun resolveRestPhaseColor(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Int {
        if (isPaused) return COLOR_REST_PAUSED_SLATE
        val safeTotal = totalDurationMs.coerceAtLeast(1L)
        val safeRemaining = remainingMs.coerceAtLeast(0L)
        val fraction = safeRemaining.toFloat() / safeTotal.toFloat()
        val urgentTenSecondRule = safeTotal >= 20_000L && safeRemaining <= 10_000L
        return when {
            fraction <= 0.20f || urgentTenSecondRule -> COLOR_REST_RED
            fraction <= 0.50f -> COLOR_REST_AMBER
            else -> COLOR_REST_GREEN
        }
    }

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

        // 1. Test Live Pill (15s realistic rest preview triggered from Settings)
        if (testPill.isActive && testPill.remainingMs > 0L) {
            val totalMs = testPill.totalDurationMs.coerceAtLeast(1L)
            val progressVal = computeHighResProgress(testPill.remainingMs, totalMs)
            val accentColor = resolveRestPhaseColor(
                remainingMs = testPill.remainingMs,
                totalDurationMs = totalMs,
                isPaused = false
            )
            return LiveNotificationSpec(
                mode = LivePillMode.TEST_PILL,
                icon = LiveNotificationIcon.REST_STOPWATCH,
                accentColorArgb = accentColor,
                title = "Incline Chest Press 30°",
                subText = "Rest · Preview",
                contentText = "Next: Set 2/3 · 80 kg × 8–10",
                progressValue = progressVal,
                usesChronometer = true,
                chronometerCountDown = true,
                whenEpochMs = testPill.fixedEndWallClockMs,
                showWhen = true,
                // Omit shortCriticalText while chronometer is ticking so pill displays live countdown
                shortCriticalText = null,
                visibility = visibility,
                actions = listOf(
                    LiveNotificationAction.SUB_15S,
                    LiveNotificationAction.ADD_15S,
                    LiveNotificationAction.SKIP
                )
            )
        }

        if (userDismissedCurrent) {
            return null
        }

        // 2. Resting Mode (Highest training priority when Rest Timer is active)
        val restRunningOrPaused = restTimer.isActive && !restTimer.finishedAlert && restTimer.remainingSeconds > 0
        if (restRunningOrPaused && settings.liveRestTimerPillEnabled) {
            val exerciseLabel = restTimer.exerciseName.ifBlank { "Next Set" }
            val totalMs = restTimer.totalDurationMs.takeIf { it > 0L }
                ?: (restTimer.totalSeconds.coerceAtLeast(1) * 1_000L)
            val remMs = restTimer.remainingMs.takeIf { it > 0L }
                ?: (restTimer.remainingSeconds.coerceAtLeast(0) * 1_000L)
            val progressVal = computeHighResProgress(remMs, totalMs)
            val accentColor = resolveRestPhaseColor(
                remainingMs = remMs,
                totalDurationMs = totalMs,
                isPaused = restTimer.isPaused
            )

            val nextPos = restTimer.nextSetLabel.ifBlank { "Next Set" }
            val subText = if (restTimer.isPaused) {
                "Rest Paused · Next: $nextPos"
            } else {
                "Rest · Next: $nextPos"
            }
            val targetText = restTimer.nextSetTargetText.ifBlank {
                if (restTimer.nextSetLabel.isNotBlank()) "Next: ${restTimer.nextSetLabel}" else "Next set ready at 0:00"
            }

            return if (restTimer.isPaused) {
                LiveNotificationSpec(
                    mode = LivePillMode.RESTING,
                    icon = LiveNotificationIcon.REST_STOPWATCH,
                    accentColorArgb = accentColor,
                    title = exerciseLabel,
                    subText = subText,
                    contentText = "${RestTimerClockMath.formatCountdown(restTimer.remainingSeconds)} left · $targetText",
                    progressValue = progressVal,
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
                    icon = LiveNotificationIcon.REST_STOPWATCH,
                    accentColorArgb = accentColor,
                    title = exerciseLabel,
                    subText = subText,
                    contentText = targetText,
                    progressValue = progressVal,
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
            val progressVal = ((safeCompleted.toDouble() / safeTotal.toDouble()) * PROGRESS_MAX.toDouble())
                .roundToInt()
                .coerceIn(0, PROGRESS_MAX)
            val title = activeWorkout.dayTitle.ifBlank { "Active Workout" }
            val subText = if (activeWorkout.totalWorkingSets > 0) {
                "Live · $safeCompleted/${activeWorkout.totalWorkingSets} sets"
            } else {
                "Live Workout"
            }
            val nextEx = activeWorkout.nextExerciseName?.takeIf { it.isNotBlank() }
            val nextSetInfo = activeWorkout.nextExerciseSetSummary?.takeIf { it.isNotBlank() }
            val contentText = when {
                nextEx != null && nextSetInfo != null -> "Next: $nextEx ($nextSetInfo)"
                nextEx != null -> "Next: $nextEx"
                activeWorkout.totalWorkingSets > 0 -> "All $safeCompleted/${activeWorkout.totalWorkingSets} sets logged · Tap Finish"
                else -> "Workout in progress"
            }

            return LiveNotificationSpec(
                mode = LivePillMode.ACTIVE_WORKOUT,
                icon = LiveNotificationIcon.WORKOUT_DUMBBELL,
                accentColorArgb = COLOR_ACTIVE_WORKOUT_BLUE,
                title = title,
                subText = subText,
                contentText = contentText,
                progressValue = progressVal,
                usesChronometer = true,
                chronometerCountDown = false,
                whenEpochMs = activeWorkout.startedAtEpochMs,
                showWhen = true,
                // Omit shortCriticalText while chronometer is actively ticking
                shortCriticalText = null,
                visibility = visibility,
                weekNumber = activeWorkout.weekNumber,
                dayOfWeek = activeWorkout.dayOfWeek,
                actions = listOf(
                    LiveNotificationAction.OPEN,
                    LiveNotificationAction.FINISH
                )
            )
        }

        // 4. Teardown
        return null
    }
}
