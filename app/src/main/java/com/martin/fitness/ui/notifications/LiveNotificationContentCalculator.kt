package com.martin.fitness.ui.notifications

import androidx.core.app.NotificationCompat
import com.martin.fitness.domain.TrainingCalculators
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

enum class RestTimerColorPhase {
    BLUE,
    AMBER,
    EMERALD,
    PAUSED
}

data class RestPhaseThresholds(
    val amberThresholdMs: Long,
    val emeraldThresholdMs: Long
)

enum class LiveMetricKind {
    FIXED_TEXT,
    STOPWATCH,
    COUNTDOWN
}

/**
 * Pure Android 17 (API 37+) `MetricStyle`-ready metric slot (label strictly <= 10 chars, up to 3
 * metrics per notification). Rendered by `LiveNotificationTemplateBuilder` when API 37+ `MetricStyle`
 * is enabled, and validated by unit tests today.
 */
data class LiveMetricSlot(
    val label: String,
    val kind: LiveMetricKind,
    val fixedText: String? = null,
    val referenceEpochMs: Long = 0L,
    val isCritical: Boolean = false
)

data class ActiveWorkoutLiveState(
    val isActive: Boolean = false,
    val dayTitle: String = "",
    val weekNumber: Int = 1,
    val dayOfWeek: Int = 1,
    val startedAtEpochMs: Long = 0L,
    val completedWorkingSets: Int = 0,
    val totalWorkingSets: Int = 0,
    val nextExerciseId: Long? = null,
    val nextExerciseName: String? = null,
    val nextExerciseSetSummary: String? = null,
    val nextExerciseDefaultRestSeconds: Int = 90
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
    START_REST,
    OPEN
}

/**
 * Pure, deterministic specification for the unified Android 16/17 / ColorOS 17 Live Pill &
 * Lockscreen ongoing notification.
 *
 * Guarantees all promotion requirements:
 * - Non-empty title, ongoing=true, requestPromotedOngoing=true, colorized=false
 * - Native chronometer ticking WITHOUT shortCriticalText while running (so status bar & lockscreen
 *   pills show the live ticking clock), and shortCriticalText (< 7 chars, e.g. "Paused") only when
 *   chronometer is off
 * - High-resolution ProgressStyle 0..1000 on API 36 (zero RemoteViews, zero colorized, zero groupSummary)
 * - Typed `metrics` list (<= 3 items, labels <= 10 chars) ready for Android 17 `MetricStyle`
 * - Redacted `publicRedacted*` fields so private lockscreen mode attaches a fully promotable
 *   `setPublicVersion(...)` without leaking exercise names, weights, or split details
 */
data class LiveNotificationSpec(
    val mode: LivePillMode,
    val icon: LiveNotificationIcon,
    val accentColorArgb: Int,
    val title: String,
    val subText: String?,
    val contentText: String,
    val publicRedactedTitle: String,
    val publicRedactedSubText: String,
    val publicRedactedContentText: String,
    val metrics: List<LiveMetricSlot> = emptyList(),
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
    val nextExerciseId: Long? = null,
    val defaultRestSeconds: Int = 90,
    val actions: List<LiveNotificationAction>
)

object LiveNotificationContentCalculator {

    const val PROGRESS_MAX: Int = 1000
    const val MAX_SHORT_CRITICAL_CHARS: Int = 6 // Android 16 requires < 7 chars
    const val MAX_METRIC_LABEL_CHARS: Int = 10
    const val MAX_METRICS_COUNT: Int = 3

    const val COLOR_ACTIVE_WORKOUT_BLUE: Int = 0xFF1A8CFF.toInt()
    const val COLOR_REST_BLUE: Int = 0xFF1A8CFF.toInt()
    const val COLOR_REST_AMBER: Int = 0xFFFF9F0A.toInt()
    const val COLOR_REST_EMERALD: Int = 0xFF30D158.toInt()
    const val COLOR_REST_PAUSED_SLATE: Int = 0xFF8E8E93.toInt()

    const val AMBER_PHASE_THRESHOLD_MS: Long = 30_000L
    const val EMERALD_PHASE_THRESHOLD_MS: Long = 10_000L

    /**
     * Enforces Android 16 chip precedence & length limits:
     * - Always `null` when chronometer is actively ticking so the live timer owns the chip.
     * - Strictly `< 7` chars (`<= 6`) when non-null.
     */
    fun sanitizeShortCriticalText(raw: String?, usesChronometer: Boolean): String? {
        if (usesChronometer) return null
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return trimmed.take(MAX_SHORT_CRITICAL_CHARS)
    }

    /**
     * Computes high-resolution 0..1000 progress for smooth ProgressStyle drain.
     */
    fun computeHighResProgress(remainingMs: Long, totalDurationMs: Long): Int {
        val safeTotal = totalDurationMs.coerceAtLeast(1L)
        val safeRemaining = remainingMs.coerceIn(0L, safeTotal)
        return ((safeRemaining.toDouble() / safeTotal.toDouble()) * PROGRESS_MAX.toDouble())
            .roundToInt()
            .coerceIn(0, PROGRESS_MAX)
    }

    /**
     * Computes the exact Amber and Emerald remaining-time thresholds for any rest duration:
     * - Standard rests (`>= 60s`): Amber at `30s`, Emerald at `10s`.
     * - Short rests (`< 60s`): Amber at `50%` (`> 50%` stays Iris Blue), Emerald at `min(10s, total / 3)`
     *   so even a `15s` preview rest transitions cleanly across all 3 phases (`7.5s` Amber, `5s` Emerald).
     */
    fun computeRestPhaseThresholdsMs(totalDurationMs: Long): RestPhaseThresholds {
        val safeTotal = totalDurationMs.coerceAtLeast(1L)
        val amberThresholdMs = minOf(AMBER_PHASE_THRESHOLD_MS, safeTotal / 2L)
        val emeraldThresholdMs = minOf(EMERALD_PHASE_THRESHOLD_MS, safeTotal / 3L)
        return RestPhaseThresholds(
            amberThresholdMs = amberThresholdMs,
            emeraldThresholdMs = emeraldThresholdMs
        )
    }

    /**
     * 3-phase dynamic rest timer state:
     * - Paused -> [RestTimerColorPhase.PAUSED] (Muted Slate `#8E8E93`)
     * - `> 30s` (or `> 50%` on short rests) -> [RestTimerColorPhase.BLUE] (Iris Blue `#1A8CFF`)
     * - `<= 30s` and `> 10s` -> [RestTimerColorPhase.AMBER] (Amber `#FF9F0A`)
     * - `<= 10s` (or final third on ultra-short rests `< 30s`) -> [RestTimerColorPhase.EMERALD] (`#30D158`)
     */
    fun resolveRestTimerPhase(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): RestTimerColorPhase {
        if (isPaused) return RestTimerColorPhase.PAUSED
        val safeRemaining = remainingMs.coerceAtLeast(0L)
        val thresholds = computeRestPhaseThresholdsMs(totalDurationMs)
        return when {
            safeRemaining <= thresholds.emeraldThresholdMs -> RestTimerColorPhase.EMERALD
            safeRemaining <= thresholds.amberThresholdMs -> RestTimerColorPhase.AMBER
            else -> RestTimerColorPhase.BLUE
        }
    }

    fun resolveRestPhaseColor(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Int = when (resolveRestTimerPhase(remainingMs, totalDurationMs, isPaused)) {
        RestTimerColorPhase.BLUE -> COLOR_REST_BLUE
        RestTimerColorPhase.AMBER -> COLOR_REST_AMBER
        RestTimerColorPhase.EMERALD -> COLOR_REST_EMERALD
        RestTimerColorPhase.PAUSED -> COLOR_REST_PAUSED_SLATE
    }

    /**
     * Returns the exact delay in milliseconds until the next rest timer color-phase boundary,
     * or `null` if paused, finished, or already in the final [RestTimerColorPhase.EMERALD] phase.
     * Used to schedule exact phase-boundary notification repushes without 1-second polling.
     */
    fun nextRestPhaseTransitionDelayMs(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Long? {
        if (isPaused || remainingMs <= 0L) return null
        val thresholds = computeRestPhaseThresholdsMs(totalDurationMs)
        return when {
            remainingMs > thresholds.amberThresholdMs ->
                (remainingMs - thresholds.amberThresholdMs).coerceAtLeast(1L)
            remainingMs > thresholds.emeraldThresholdMs ->
                (remainingMs - thresholds.emeraldThresholdMs).coerceAtLeast(1L)
            else -> null
        }
    }

    /**
     * Returns all upcoming phase-boundary repush delays (in ms from "now") for the remaining rest.
     * Rescheduling after `-15s` / `+15s` adjustments simply recomputes this schedule from the new
     * `(remainingMs, expandedTotalMs)`.
     */
    fun computePhaseRepushScheduleMs(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): List<Long> {
        if (isPaused || remainingMs <= 0L) return emptyList()
        val thresholds = computeRestPhaseThresholdsMs(totalDurationMs)
        return buildList {
            if (remainingMs > thresholds.amberThresholdMs) {
                add((remainingMs - thresholds.amberThresholdMs).coerceAtLeast(1L))
            }
            if (remainingMs > thresholds.emeraldThresholdMs) {
                add((remainingMs - thresholds.emeraldThresholdMs).coerceAtLeast(1L))
            }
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
                publicRedactedTitle = "Rest Timer",
                publicRedactedSubText = "Preview",
                publicRedactedContentText = "Rest countdown active",
                metrics = listOf(
                    LiveMetricSlot(
                        label = "Rest",
                        kind = LiveMetricKind.COUNTDOWN,
                        referenceEpochMs = testPill.fixedEndWallClockMs,
                        isCritical = true
                    ),
                    LiveMetricSlot(
                        label = "Next",
                        kind = LiveMetricKind.FIXED_TEXT,
                        fixedText = "Set 2/3"
                    )
                ),
                progressValue = progressVal,
                usesChronometer = true,
                chronometerCountDown = true,
                whenEpochMs = testPill.fixedEndWallClockMs,
                showWhen = true,
                shortCriticalText = sanitizeShortCriticalText(null, usesChronometer = true),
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

        // 2. Resting Mode (Highest training priority when Rest Timer is active & toggle enabled)
        val restRunningOrPaused = restTimer.isActive && !restTimer.finishedAlert && restTimer.remainingSeconds > 0
        if (restRunningOrPaused && settings.liveRestTimerPillEnabled) {
            val cleanedExercise = TrainingCalculators.cleanExerciseDisplayName(restTimer.exerciseName)
                .ifBlank { "Next Set" }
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

            val restMetrics = buildList {
                if (restTimer.isPaused) {
                    add(
                        LiveMetricSlot(
                            label = "Rest",
                            kind = LiveMetricKind.FIXED_TEXT,
                            fixedText = RestTimerClockMath.formatCountdown(restTimer.remainingSeconds),
                            isCritical = true
                        )
                    )
                } else {
                    add(
                        LiveMetricSlot(
                            label = "Rest",
                            kind = LiveMetricKind.COUNTDOWN,
                            referenceEpochMs = restEndWallClockMs,
                            isCritical = true
                        )
                    )
                }
                if (activeWorkout.isActive && activeWorkout.totalWorkingSets > 0) {
                    val safeCompleted = activeWorkout.completedWorkingSets.coerceIn(0, activeWorkout.totalWorkingSets)
                    add(
                        LiveMetricSlot(
                            label = "Sets",
                            kind = LiveMetricKind.FIXED_TEXT,
                            fixedText = "$safeCompleted/${activeWorkout.totalWorkingSets}"
                        )
                    )
                }
                if (activeWorkout.isActive && activeWorkout.startedAtEpochMs > 0L) {
                    add(
                        LiveMetricSlot(
                            label = "Elapsed",
                            kind = LiveMetricKind.STOPWATCH,
                            referenceEpochMs = activeWorkout.startedAtEpochMs
                        )
                    )
                }
            }.take(MAX_METRICS_COUNT)

            return if (restTimer.isPaused) {
                LiveNotificationSpec(
                    mode = LivePillMode.RESTING,
                    icon = LiveNotificationIcon.REST_STOPWATCH,
                    accentColorArgb = accentColor,
                    title = cleanedExercise,
                    subText = subText,
                    contentText = "${RestTimerClockMath.formatCountdown(restTimer.remainingSeconds)} left · $targetText",
                    publicRedactedTitle = "Rest Timer",
                    publicRedactedSubText = "Paused",
                    publicRedactedContentText = "Rest timer paused",
                    metrics = restMetrics,
                    progressValue = progressVal,
                    usesChronometer = false,
                    chronometerCountDown = false,
                    whenEpochMs = 0L,
                    showWhen = false,
                    shortCriticalText = sanitizeShortCriticalText("Paused", usesChronometer = false),
                    visibility = visibility,
                    weekNumber = activeWorkout.weekNumber,
                    dayOfWeek = activeWorkout.dayOfWeek,
                    nextExerciseId = restTimer.exerciseId ?: activeWorkout.nextExerciseId,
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
                    title = cleanedExercise,
                    subText = subText,
                    contentText = targetText,
                    publicRedactedTitle = "Rest Timer",
                    publicRedactedSubText = "Rest",
                    publicRedactedContentText = "Rest countdown active",
                    metrics = restMetrics,
                    progressValue = progressVal,
                    usesChronometer = true,
                    chronometerCountDown = true,
                    whenEpochMs = restEndWallClockMs,
                    showWhen = true,
                    shortCriticalText = sanitizeShortCriticalText(null, usesChronometer = true),
                    visibility = visibility,
                    weekNumber = activeWorkout.weekNumber,
                    dayOfWeek = activeWorkout.dayOfWeek,
                    nextExerciseId = restTimer.exerciseId ?: activeWorkout.nextExerciseId,
                    actions = listOf(
                        LiveNotificationAction.SUB_15S,
                        LiveNotificationAction.ADD_15S,
                        LiveNotificationAction.SKIP
                    )
                )
            }
        }

        // 3. Active Workout Mode (Live session running and rest pill inactive/disabled)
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
            val nextEx = activeWorkout.nextExerciseName
                ?.let(TrainingCalculators::cleanExerciseDisplayName)
                ?.takeIf { it.isNotBlank() }
            val nextSetInfo = activeWorkout.nextExerciseSetSummary?.takeIf { it.isNotBlank() }
            val contentText = when {
                nextEx != null && nextSetInfo != null -> "Next: $nextEx ($nextSetInfo)"
                nextEx != null -> "Next: $nextEx"
                activeWorkout.totalWorkingSets > 0 && safeCompleted >= activeWorkout.totalWorkingSets ->
                    "All $safeCompleted/${activeWorkout.totalWorkingSets} sets logged"
                activeWorkout.totalWorkingSets > 0 ->
                    "$safeCompleted/${activeWorkout.totalWorkingSets} sets logged"
                else -> "Workout in progress"
            }

            val workoutMetrics = buildList {
                if (activeWorkout.totalWorkingSets > 0) {
                    add(
                        LiveMetricSlot(
                            label = "Sets",
                            kind = LiveMetricKind.FIXED_TEXT,
                            fixedText = "$safeCompleted/${activeWorkout.totalWorkingSets}"
                        )
                    )
                }
                add(
                    LiveMetricSlot(
                        label = "Elapsed",
                        kind = LiveMetricKind.STOPWATCH,
                        referenceEpochMs = activeWorkout.startedAtEpochMs,
                        isCritical = true
                    )
                )
            }.take(MAX_METRICS_COUNT)

            return LiveNotificationSpec(
                mode = LivePillMode.ACTIVE_WORKOUT,
                icon = LiveNotificationIcon.WORKOUT_DUMBBELL,
                accentColorArgb = COLOR_ACTIVE_WORKOUT_BLUE,
                title = title,
                subText = subText,
                contentText = contentText,
                publicRedactedTitle = "Workout Active",
                publicRedactedSubText = "Live Session",
                publicRedactedContentText = "Session in progress",
                metrics = workoutMetrics,
                progressValue = progressVal,
                usesChronometer = true,
                chronometerCountDown = false,
                whenEpochMs = activeWorkout.startedAtEpochMs,
                showWhen = true,
                shortCriticalText = sanitizeShortCriticalText(null, usesChronometer = true),
                visibility = visibility,
                weekNumber = activeWorkout.weekNumber,
                dayOfWeek = activeWorkout.dayOfWeek,
                nextExerciseId = activeWorkout.nextExerciseId,
                defaultRestSeconds = activeWorkout.nextExerciseDefaultRestSeconds.coerceIn(15, 600),
                actions = listOf(
                    LiveNotificationAction.START_REST,
                    LiveNotificationAction.OPEN
                )
            )
        }

        // 4. Teardown
        return null
    }
}
