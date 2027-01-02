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

/**
 * Deterministic 3-phase rest timer state shared by Fluid Cloud / Lockscreen notifications
 * and the in-app `IrisRestTimerPill`.
 */
enum class RestTimerPhase(val colorArgb: Int) {
    /** `> 30s` (standard rests > 60s) or `> 50%` (short rests <= 60s). */
    RECOVERING(RestTimerPhaseCalculator.COLOR_RECOVERING_BLUE),
    /** `11s..30s` (standard rests) or `> 20%..50%` (short rests). */
    GET_SET(RestTimerPhaseCalculator.COLOR_GET_SET_AMBER),
    /** `<= 10s` (standard rests) or `<= 20%` (short rests). */
    GO_TIME(RestTimerPhaseCalculator.COLOR_GO_TIME_EMERALD),
    /** Timer paused by user. */
    PAUSED(RestTimerPhaseCalculator.COLOR_PAUSED_SLATE)
}

data class RestPhaseThresholds(
    val getSetThresholdMs: Long,
    val goTimeThresholdMs: Long
)

/**
 * Pure, unit-testable 3-phase rest timer engine and exact next-transition delay calculator.
 *
 * - Standard rests (`totalDurationMs > 60_000L`):
 *   - `> 30s` -> [RestTimerPhase.RECOVERING] (Iris Blue `#1A8CFF`)
 *   - `11s..30s` (`> 10s && <= 30s`) -> [RestTimerPhase.GET_SET] (Amber `#FF9F0A`)
 *   - `<= 10s` -> [RestTimerPhase.GO_TIME] (Emerald `#30D158`)
 * - Short rests (`totalDurationMs <= 60_000L`, including 15s Settings test pill):
 *   - `> 50%` -> [RestTimerPhase.RECOVERING] (Iris Blue `#1A8CFF`)
 *   - `> 20% && <= 50%` -> [RestTimerPhase.GET_SET] (Amber `#FF9F0A`)
 *   - `<= 20%` -> [RestTimerPhase.GO_TIME] (Emerald `#30D158`)
 */
object RestTimerPhaseCalculator {
    const val COLOR_RECOVERING_BLUE: Int = 0xFF1A8CFF.toInt()
    const val COLOR_GET_SET_AMBER: Int = 0xFFFF9F0A.toInt()
    // Single Go Time constant (Emerald #30D158; trivial one-line swap to #FF453A if desired)
    const val COLOR_GO_TIME_EMERALD: Int = 0xFF30D158.toInt()
    const val COLOR_PAUSED_SLATE: Int = 0xFF8E8E93.toInt()

    const val STANDARD_REST_CUTOFF_MS: Long = 60_000L
    const val STANDARD_GET_SET_THRESHOLD_MS: Long = 30_000L
    const val STANDARD_GO_TIME_THRESHOLD_MS: Long = 10_000L
    const val SHORT_REST_PROGRESS_TICK_MS: Long = 1_000L
    const val STANDARD_REST_PROGRESS_TICK_MS: Long = 2_000L

    /**
     * Silent `ProgressStyle` bar repost cadence strictly while a rest countdown is actively
     * running (unpaused):
     * - Short rests (`totalDurationMs <= 60_000L`, including 15s test pill): `1_000L` ms
     * - Standard rests (`totalDurationMs > 60_000L`): `2_000L` ms
     * - Paused or invalid duration: `null` (zero polling)
     */
    fun progressBarTickIntervalMs(
        totalDurationMs: Long,
        isPaused: Boolean
    ): Long? {
        if (isPaused || totalDurationMs <= 0L) return null
        return if (totalDurationMs <= STANDARD_REST_CUTOFF_MS) {
            SHORT_REST_PROGRESS_TICK_MS
        } else {
            STANDARD_REST_PROGRESS_TICK_MS
        }
    }

    /**
     * Exact delay until the next silent `ProgressStyle` notification repost:
     * snaps to whichever comes first between the smooth progress tick (`1s` short / `2s` standard)
     * and the next exact phase-boundary transition (`30s` / `10s`, or `50%` / `20%` for short rests).
     * Returns `null` when paused or expired so no unnecessary reposts run.
     */
    fun nextProgressBarRepushDelayMs(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Long? {
        if (isPaused || remainingMs <= 0L) return null
        val tickInterval = progressBarTickIntervalMs(totalDurationMs, isPaused = false) ?: return null
        val phaseDelay = nextTransitionDelayMs(remainingMs, totalDurationMs, isPaused = false)
        val candidate = if (phaseDelay != null) minOf(tickInterval, phaseDelay) else tickInterval
        return candidate.coerceAtMost(remainingMs).coerceAtLeast(1L)
    }

    fun computeThresholdsMs(totalDurationMs: Long): RestPhaseThresholds {
        val safeTotal = totalDurationMs.coerceAtLeast(1L)
        return if (safeTotal > STANDARD_REST_CUTOFF_MS) {
            RestPhaseThresholds(
                getSetThresholdMs = STANDARD_GET_SET_THRESHOLD_MS,
                goTimeThresholdMs = STANDARD_GO_TIME_THRESHOLD_MS
            )
        } else {
            RestPhaseThresholds(
                getSetThresholdMs = safeTotal / 2L,
                goTimeThresholdMs = (safeTotal * 20L) / 100L
            )
        }
    }

    fun resolvePhase(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): RestTimerPhase {
        if (isPaused) return RestTimerPhase.PAUSED
        val safeRemaining = remainingMs.coerceAtLeast(0L)
        val thresholds = computeThresholdsMs(totalDurationMs)
        return when {
            safeRemaining <= thresholds.goTimeThresholdMs -> RestTimerPhase.GO_TIME
            safeRemaining <= thresholds.getSetThresholdMs -> RestTimerPhase.GET_SET
            else -> RestTimerPhase.RECOVERING
        }
    }

    fun resolveColorArgb(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Int = resolvePhase(remainingMs, totalDurationMs, isPaused).colorArgb

    /**
     * Exact delay in milliseconds until the next color-phase boundary, or `null` when paused,
     * expired, or already in the final [RestTimerPhase.GO_TIME] phase.
     */
    fun nextTransitionDelayMs(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Long? {
        if (isPaused || remainingMs <= 0L) return null
        val thresholds = computeThresholdsMs(totalDurationMs)
        return when {
            remainingMs > thresholds.getSetThresholdMs ->
                (remainingMs - thresholds.getSetThresholdMs).coerceAtLeast(1L)
            remainingMs > thresholds.goTimeThresholdMs ->
                (remainingMs - thresholds.goTimeThresholdMs).coerceAtLeast(1L)
            else -> null
        }
    }

    /**
     * Full ordered list of remaining phase-boundary repush offsets (ms from "now") for testing
     * and deterministic rescheduling verification across `-15s` / `+15s` adjustments.
     */
    fun computeRepushScheduleMs(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): List<Long> {
        if (isPaused || remainingMs <= 0L) return emptyList()
        val thresholds = computeThresholdsMs(totalDurationMs)
        return buildList {
            if (remainingMs > thresholds.getSetThresholdMs) {
                add((remainingMs - thresholds.getSetThresholdMs).coerceAtLeast(1L))
            }
            if (remainingMs > thresholds.goTimeThresholdMs) {
                add((remainingMs - thresholds.goTimeThresholdMs).coerceAtLeast(1L))
            }
        }
    }
}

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
    val completedWorkingSets: Int = 0,
    val totalWorkingSets: Int = 0,
    val restPhase: RestTimerPhase? = null,
    val actions: List<LiveNotificationAction>
)

object LiveNotificationContentCalculator {

    const val PROGRESS_MAX: Int = 1000
    const val MAX_SHORT_CRITICAL_CHARS: Int = 6 // Android 16 requires < 7 chars
    const val MAX_METRIC_LABEL_CHARS: Int = 10
    const val MAX_METRICS_COUNT: Int = 3

    const val COLOR_ACTIVE_WORKOUT_BLUE: Int = RestTimerPhaseCalculator.COLOR_RECOVERING_BLUE
    const val COLOR_REST_BLUE: Int = RestTimerPhaseCalculator.COLOR_RECOVERING_BLUE
    const val COLOR_REST_AMBER: Int = RestTimerPhaseCalculator.COLOR_GET_SET_AMBER
    const val COLOR_REST_EMERALD: Int = RestTimerPhaseCalculator.COLOR_GO_TIME_EMERALD
    const val COLOR_REST_PAUSED_SLATE: Int = RestTimerPhaseCalculator.COLOR_PAUSED_SLATE

    const val MAX_SUBTITLE_EXERCISE_CHARS: Int = 19

    /**
     * Formats the expanded active-workout subtitle as `"<Exercise Name> · X/Y sets"`,
     * stripping trailing parenthetical equipment tags like `(Machine)`, `(Cable)`, `(Dumbbell)`,
     * or `(Smith)` before smart truncation so `"Lying Leg Curl · 5/20 sets"` always fits on one line.
     */
    fun formatActiveWorkoutSubtitle(
        exerciseName: String?,
        completedWorkingSets: Int,
        totalWorkingSets: Int,
        maxExerciseChars: Int = MAX_SUBTITLE_EXERCISE_CHARS
    ): String {
        val cleaned = exerciseName
            ?.let { TrainingCalculators.splitTrailingEquipmentTag(it).baseName }
            ?.trim()
            .orEmpty()
        val setsPart = if (totalWorkingSets > 0) {
            val safeCompleted = completedWorkingSets.coerceIn(0, totalWorkingSets)
            "$safeCompleted/$totalWorkingSets sets"
        } else {
            null
        }
        val truncatedExercise = truncateExerciseNameSmart(cleaned, maxExerciseChars)
        return when {
            truncatedExercise.isNotEmpty() && setsPart != null -> "$truncatedExercise · $setsPart"
            truncatedExercise.isNotEmpty() -> truncatedExercise
            setsPart != null -> "Live · $setsPart"
            else -> "Live Workout"
        }
    }

    internal fun truncateExerciseNameSmart(name: String, maxChars: Int): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || maxChars <= 1 || trimmed.length <= maxChars) return trimmed
        val limit = (maxChars - 1).coerceAtLeast(1)
        val rawSlice = trimmed.substring(0, limit)
        val lastSpace = rawSlice.lastIndexOf(' ')
        val cut = if (lastSpace >= (limit - 6).coerceAtLeast(1)) {
            rawSlice.substring(0, lastSpace)
        } else {
            rawSlice
        }.trimEnd(' ', '-', '·', '/', ',')
        return if (cut.isEmpty()) "${rawSlice.trimEnd()}…" else "$cut…"
    }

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

    fun resolveRestTimerPhase(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): RestTimerPhase = RestTimerPhaseCalculator.resolvePhase(remainingMs, totalDurationMs, isPaused)

    fun resolveRestPhaseColor(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Int = RestTimerPhaseCalculator.resolveColorArgb(remainingMs, totalDurationMs, isPaused)

    fun nextRestPhaseTransitionDelayMs(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): Long? = RestTimerPhaseCalculator.nextTransitionDelayMs(remainingMs, totalDurationMs, isPaused)

    fun computePhaseRepushScheduleMs(
        remainingMs: Long,
        totalDurationMs: Long,
        isPaused: Boolean
    ): List<Long> = RestTimerPhaseCalculator.computeRepushScheduleMs(remainingMs, totalDurationMs, isPaused)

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
            val restPhase = RestTimerPhaseCalculator.resolvePhase(
                remainingMs = testPill.remainingMs,
                totalDurationMs = totalMs,
                isPaused = false
            )
            return LiveNotificationSpec(
                mode = LivePillMode.TEST_PILL,
                icon = LiveNotificationIcon.REST_STOPWATCH,
                accentColorArgb = restPhase.colorArgb,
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
                restPhase = restPhase,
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
            val restPhase = RestTimerPhaseCalculator.resolvePhase(
                remainingMs = remMs,
                totalDurationMs = totalMs,
                isPaused = restTimer.isPaused
            )
            val accentColor = restPhase.colorArgb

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
                    restPhase = restPhase,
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
                    restPhase = restPhase,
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
            val subText = formatActiveWorkoutSubtitle(
                exerciseName = activeWorkout.nextExerciseName,
                completedWorkingSets = activeWorkout.completedWorkingSets,
                totalWorkingSets = activeWorkout.totalWorkingSets
            )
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
                completedWorkingSets = if (activeWorkout.totalWorkingSets > 0) safeCompleted else 0,
                totalWorkingSets = activeWorkout.totalWorkingSets.coerceAtLeast(0),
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
