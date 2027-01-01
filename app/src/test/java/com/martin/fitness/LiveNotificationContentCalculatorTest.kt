package com.martin.fitness

import androidx.core.app.NotificationCompat
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.LiveNotificationAction
import com.martin.fitness.ui.notifications.LiveNotificationContentCalculator
import com.martin.fitness.ui.notifications.LiveNotificationIcon
import com.martin.fitness.ui.notifications.LivePillMode
import com.martin.fitness.ui.notifications.NotificationSettings
import com.martin.fitness.ui.notifications.RestTimerColorPhase
import com.martin.fitness.ui.notifications.TestLivePillState
import com.martin.fitness.ui.timer.RestTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveNotificationContentCalculatorTest {

    @Test
    fun restingMode_usesExerciseTitleWithoutPrefix_subText_targetText_andHighResProgress() {
        val rest = RestTimerState(
            isActive = true,
            isPaused = false,
            remainingSeconds = 90,
            totalSeconds = 120,
            remainingMs = 90_000L,
            totalDurationMs = 120_000L,
            exerciseName = "Incline Converging Chest Press 30°",
            nextSetLabel = "Set 2/3",
            nextSetTargetText = "Next: Set 2/3 · 80 kg × 8–10",
            dayTitle = "Monday · Push"
        )
        val workout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Monday · Push",
            startedAtEpochMs = 1_000_000L,
            completedWorkingSets = 4,
            totalWorkingSets = 18,
            nextExerciseName = "Incline Converging Chest Press 30°",
            nextExerciseSetSummary = "Set 2/3"
        )

        val spec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = rest,
            restEndWallClockMs = 2_000_000L,
            activeWorkout = workout
        )

        assertNotNull(spec)
        spec!!
        assertEquals(LivePillMode.RESTING, spec.mode)
        assertEquals(LiveNotificationIcon.REST_STOPWATCH, spec.icon)
        // > 30s remaining -> Iris Blue (#1A8CFF)
        assertEquals(LiveNotificationContentCalculator.COLOR_REST_BLUE, spec.accentColorArgb)
        // Clean title without "Rest · " prefix
        assertEquals("Incline Converging Chest Press 30°", spec.title)
        assertEquals("Rest · Next: Set 2/3", spec.subText)
        assertEquals("Next: Set 2/3 · 80 kg × 8–10", spec.contentText)
        // High-resolution 0..1000 progress
        assertEquals(1000, spec.progressMax)
        assertEquals(750, spec.progressValue)
        assertTrue(spec.usesChronometer)
        assertTrue(spec.chronometerCountDown)
        assertTrue(spec.showWhen)
        assertEquals(2_000_000L, spec.whenEpochMs)
        // Omit shortCriticalText while chronometer ticks
        assertNull(spec.shortCriticalText)
        assertEquals(NotificationCompat.VISIBILITY_PUBLIC, spec.visibility)
        assertTrue(spec.ongoing)
        assertTrue(spec.requestPromotedOngoing)
        assertFalse(spec.colorized)
        assertEquals(
            listOf(LiveNotificationAction.SUB_15S, LiveNotificationAction.ADD_15S, LiveNotificationAction.SKIP),
            spec.actions
        )
    }

    @Test
    fun highResProgress_andPlus15sExpansionRecalibration() {
        assertEquals(1000, LiveNotificationContentCalculator.computeHighResProgress(90_000L, 90_000L))
        assertEquals(500, LiveNotificationContentCalculator.computeHighResProgress(45_000L, 90_000L))
        assertEquals(11, LiveNotificationContentCalculator.computeHighResProgress(1_000L, 90_000L))
        assertEquals(0, LiveNotificationContentCalculator.computeHighResProgress(0L, 90_000L))

        // Simulating +15s when 85s remaining of a 90s rest -> new remaining = 100s, expanded total = 100s -> 1000,
        // then 10s later (90s remaining of 100s) drains smoothly to 900 instead of pinning at 1000!
        val expandedTotalMs = maxOf(90_000L, 100_000L)
        assertEquals(1000, LiveNotificationContentCalculator.computeHighResProgress(100_000L, expandedTotalMs))
        assertEquals(900, LiveNotificationContentCalculator.computeHighResProgress(90_000L, expandedTotalMs))
    }

    @Test
    fun restPhaseColors_transitionBlueAmberEmeraldAndPausedSlate() {
        // Verify exact hex values
        assertEquals(0xFF1A8CFF.toInt(), LiveNotificationContentCalculator.COLOR_REST_BLUE)
        assertEquals(0xFFFF9F0A.toInt(), LiveNotificationContentCalculator.COLOR_REST_AMBER)
        assertEquals(0xFF30D158.toInt(), LiveNotificationContentCalculator.COLOR_REST_EMERALD)

        // Standard 120s gym rest (> 30s Blue, <= 30s & > 10s Amber, <= 10s Emerald):
        assertEquals(
            RestTimerColorPhase.BLUE,
            LiveNotificationContentCalculator.resolveRestTimerPhase(31_000L, 120_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_BLUE,
            LiveNotificationContentCalculator.resolveRestPhaseColor(70_000L, 120_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_AMBER,
            LiveNotificationContentCalculator.resolveRestPhaseColor(30_000L, 120_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_AMBER,
            LiveNotificationContentCalculator.resolveRestPhaseColor(10_001L, 120_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_EMERALD,
            LiveNotificationContentCalculator.resolveRestPhaseColor(10_000L, 120_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_EMERALD,
            LiveNotificationContentCalculator.resolveRestPhaseColor(1_000L, 120_000L, isPaused = false)
        )
        // Paused -> Muted Slate
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_PAUSED_SLATE,
            LiveNotificationContentCalculator.resolveRestPhaseColor(70_000L, 120_000L, isPaused = true)
        )

        // Short 45s rest (> 50% = 22.5s Blue, <= 22.5s & > 10s Amber, <= 10s Emerald):
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_BLUE,
            LiveNotificationContentCalculator.resolveRestPhaseColor(23_000L, 45_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_AMBER,
            LiveNotificationContentCalculator.resolveRestPhaseColor(22_500L, 45_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_EMERALD,
            LiveNotificationContentCalculator.resolveRestPhaseColor(10_000L, 45_000L, isPaused = false)
        )

        // Short 30s rest (> 50% = 15s Blue, 15s..10.001s Amber, <= 10s Emerald):
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_BLUE,
            LiveNotificationContentCalculator.resolveRestPhaseColor(16_000L, 30_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_AMBER,
            LiveNotificationContentCalculator.resolveRestPhaseColor(12_000L, 30_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_EMERALD,
            LiveNotificationContentCalculator.resolveRestPhaseColor(10_000L, 30_000L, isPaused = false)
        )

        // 15s Test Live Pill (> 7.5s Blue, 7.5s..5.001s Amber, <= 5s Emerald):
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_BLUE,
            LiveNotificationContentCalculator.resolveRestPhaseColor(8_000L, 15_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_AMBER,
            LiveNotificationContentCalculator.resolveRestPhaseColor(7_000L, 15_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_AMBER,
            LiveNotificationContentCalculator.resolveRestPhaseColor(5_500L, 15_000L, isPaused = false)
        )
        assertEquals(
            LiveNotificationContentCalculator.COLOR_REST_EMERALD,
            LiveNotificationContentCalculator.resolveRestPhaseColor(5_000L, 15_000L, isPaused = false)
        )
    }

    @Test
    fun phaseBoundaryRepushSchedule_computesExactDelays_andReschedulesCleanlyOnAdjustments() {
        // Fresh 90s rest: exact repushes at 60s (30s left -> Amber) and 80s (10s left -> Emerald)
        assertEquals(
            60_000L,
            LiveNotificationContentCalculator.nextRestPhaseTransitionDelayMs(90_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            listOf(60_000L, 80_000L),
            LiveNotificationContentCalculator.computePhaseRepushScheduleMs(90_000L, 90_000L, isPaused = false)
        )

        // User taps -15s when 40s remain -> 25s remain (immediately Amber), only 10s boundary left in 15s
        assertEquals(
            RestTimerColorPhase.AMBER,
            LiveNotificationContentCalculator.resolveRestTimerPhase(25_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            15_000L,
            LiveNotificationContentCalculator.nextRestPhaseTransitionDelayMs(25_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            listOf(15_000L),
            LiveNotificationContentCalculator.computePhaseRepushScheduleMs(25_000L, 90_000L, isPaused = false)
        )

        // User taps +15s when 20s remain -> 35s remain (back in Blue), reschedules 5s -> Amber & 25s -> Emerald
        assertEquals(
            RestTimerColorPhase.BLUE,
            LiveNotificationContentCalculator.resolveRestTimerPhase(35_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            5_000L,
            LiveNotificationContentCalculator.nextRestPhaseTransitionDelayMs(35_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            listOf(5_000L, 25_000L),
            LiveNotificationContentCalculator.computePhaseRepushScheduleMs(35_000L, 90_000L, isPaused = false)
        )

        // Short 45s rest +15s at 40s remaining -> expandedTotal = 55s, Amber at 27.5s, Emerald at 10s
        assertEquals(
            listOf(27_500L, 45_000L),
            LiveNotificationContentCalculator.computePhaseRepushScheduleMs(55_000L, 55_000L, isPaused = false)
        )

        // Already in final Emerald phase (<= 10s), paused, or 0ms -> no further repushes scheduled
        assertNull(
            LiveNotificationContentCalculator.nextRestPhaseTransitionDelayMs(10_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            emptyList<Long>(),
            LiveNotificationContentCalculator.computePhaseRepushScheduleMs(8_000L, 90_000L, isPaused = false)
        )
        assertNull(
            LiveNotificationContentCalculator.nextRestPhaseTransitionDelayMs(50_000L, 90_000L, isPaused = true)
        )
        assertNull(
            LiveNotificationContentCalculator.nextRestPhaseTransitionDelayMs(0L, 90_000L, isPaused = false)
        )
    }

    @Test
    fun restingMode_whenPaused_disablesChronometerAndSetsPausedSlateAndShortCriticalText() {
        val rest = RestTimerState(
            isActive = true,
            isPaused = true,
            remainingSeconds = 45,
            totalSeconds = 90,
            remainingMs = 45_000L,
            totalDurationMs = 90_000L,
            exerciseName = "Dual-Cable Fly",
            nextSetLabel = "Set 3/3",
            nextSetTargetText = "Next: Set 3/3 · 25 kg × 10–12",
            dayTitle = "Monday · Push"
        )

        val spec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(showLockscreenDetails = false),
            restTimer = rest,
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState()
        )

        assertNotNull(spec)
        spec!!
        assertEquals(LivePillMode.RESTING, spec.mode)
        assertEquals(LiveNotificationIcon.REST_STOPWATCH, spec.icon)
        assertEquals(LiveNotificationContentCalculator.COLOR_REST_PAUSED_SLATE, spec.accentColorArgb)
        assertEquals("Dual-Cable Fly", spec.title)
        assertEquals("Rest Paused · Next: Set 3/3", spec.subText)
        assertFalse(spec.usesChronometer)
        assertFalse(spec.showWhen)
        assertEquals("Paused", spec.shortCriticalText)
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, spec.visibility)
        assertEquals(500, spec.progressValue)
        assertFalse(spec.colorized)
    }

    @Test
    fun activeWorkoutMode_usesBlueDumbbell_subText_nextSet_andOpenFinishActions() {
        val workout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Wednesday · Legs A",
            weekNumber = 2,
            dayOfWeek = 3,
            startedAtEpochMs = 5_000_000L,
            completedWorkingSets = 9,
            totalWorkingSets = 18,
            nextExerciseId = 301L,
            nextExerciseName = "Hack Squat",
            nextExerciseSetSummary = "Set 2/3",
            nextExerciseDefaultRestSeconds = 150
        )

        val spec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = workout
        )

        assertNotNull(spec)
        spec!!
        assertEquals(LivePillMode.ACTIVE_WORKOUT, spec.mode)
        assertEquals(LiveNotificationIcon.WORKOUT_DUMBBELL, spec.icon)
        assertEquals(LiveNotificationContentCalculator.COLOR_ACTIVE_WORKOUT_BLUE, spec.accentColorArgb)
        assertEquals("Wednesday · Legs A", spec.title)
        assertEquals("Live · 9/18 sets", spec.subText)
        assertEquals("Next: Hack Squat (Set 2/3)", spec.contentText)
        assertEquals(500, spec.progressValue)
        assertTrue(spec.usesChronometer)
        assertFalse(spec.chronometerCountDown)
        assertEquals(5_000_000L, spec.whenEpochMs)
        assertNull(spec.shortCriticalText)
        assertEquals(2, spec.weekNumber)
        assertEquals(3, spec.dayOfWeek)
        assertEquals(301L, spec.nextExerciseId)
        assertEquals(150, spec.defaultRestSeconds)
        assertEquals(listOf(LiveNotificationAction.START_REST, LiveNotificationAction.OPEN), spec.actions)
        assertFalse(spec.colorized)
    }

    @Test
    fun activeWorkoutMode_whenAllSetsLogged_promptsTapFinish() {
        val workout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Monday · Push",
            startedAtEpochMs = 5_000_000L,
            completedWorkingSets = 18,
            totalWorkingSets = 18,
            nextExerciseName = null,
            nextExerciseSetSummary = null
        )

        val spec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = workout
        )

        assertNotNull(spec)
        spec!!
        assertEquals("Live · 18/18 sets", spec.subText)
        assertEquals("All 18/18 sets logged", spec.contentText)
        assertEquals(1000, spec.progressValue)
    }

    @Test
    fun testPillMode_populatesRealisticPreviewAndTrafficLightColors() {
        val spec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = false, liveRestTimerPillEnabled = false),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState(),
            testPill = TestLivePillState(
                isActive = true,
                fixedEndWallClockMs = 9_000_000L,
                remainingMs = 6_000L,
                totalDurationMs = 15_000L
            ),
            userDismissedCurrent = true
        )

        assertNotNull(spec)
        spec!!
        assertEquals(LivePillMode.TEST_PILL, spec.mode)
        assertEquals(LiveNotificationIcon.REST_STOPWATCH, spec.icon)
        assertEquals(LiveNotificationContentCalculator.COLOR_REST_AMBER, spec.accentColorArgb)
        assertEquals("Incline Chest Press 30°", spec.title)
        assertEquals("Rest · Preview", spec.subText)
        assertEquals("Next: Set 2/3 · 80 kg × 8–10", spec.contentText)
        assertEquals(400, spec.progressValue)
        assertTrue(spec.usesChronometer)
        assertTrue(spec.chronometerCountDown)
        assertNull(spec.shortCriticalText)
        assertEquals(
            listOf(LiveNotificationAction.SUB_15S, LiveNotificationAction.ADD_15S, LiveNotificationAction.SKIP),
            spec.actions
        )
        assertFalse(spec.colorized)
    }

    @Test
    fun teardownAndUserDismissal_returnsNullCleanly() {
        val activeWorkout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Monday · Push",
            startedAtEpochMs = 1_000_000L,
            completedWorkingSets = 2,
            totalWorkingSets = 18
        )

        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(),
                restTimer = RestTimerState(),
                restEndWallClockMs = 0L,
                activeWorkout = activeWorkout,
                userDismissedCurrent = true
            )
        )

        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(liveWorkoutPillEnabled = false),
                restTimer = RestTimerState(),
                restEndWallClockMs = 0L,
                activeWorkout = activeWorkout
            )
        )

        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(),
                restTimer = RestTimerState(),
                restEndWallClockMs = 0L,
                activeWorkout = ActiveWorkoutLiveState(isActive = false)
            )
        )
    }

    @Test
    fun allFourToggleCombinations_behaveDeterministically() {
        val activeWorkout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Monday · Push",
            startedAtEpochMs = 1_000_000L,
            completedWorkingSets = 5,
            totalWorkingSets = 18,
            nextExerciseId = 101L,
            nextExerciseName = "Incline Press",
            nextExerciseSetSummary = "Set 2/3"
        )
        val activeRest = RestTimerState(
            isActive = true,
            isPaused = false,
            remainingSeconds = 60,
            totalSeconds = 90,
            remainingMs = 60_000L,
            totalDurationMs = 90_000L,
            exerciseName = "Incline Press",
            nextSetLabel = "Set 2/3"
        )

        // 1. Both ON -> morphs to RESTING during rest, ACTIVE_WORKOUT when rest ends
        val bothOnRest = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = true, liveRestTimerPillEnabled = true),
            restTimer = activeRest,
            restEndWallClockMs = 2_000_000L,
            activeWorkout = activeWorkout
        )
        assertEquals(LivePillMode.RESTING, bothOnRest?.mode)

        val bothOnWorkout = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = true, liveRestTimerPillEnabled = true),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = activeWorkout
        )
        assertEquals(LivePillMode.ACTIVE_WORKOUT, bothOnWorkout?.mode)

        // 2. Workout ON / Rest OFF -> stays in ACTIVE_WORKOUT even while rest timer runs
        val workoutOnlyDuringRest = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = true, liveRestTimerPillEnabled = false),
            restTimer = activeRest,
            restEndWallClockMs = 2_000_000L,
            activeWorkout = activeWorkout
        )
        assertEquals(LivePillMode.ACTIVE_WORKOUT, workoutOnlyDuringRest?.mode)

        // 3. Workout OFF / Rest ON -> posts RESTING during rest, null when rest finishes
        val restOnlyDuringRest = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = false, liveRestTimerPillEnabled = true),
            restTimer = activeRest,
            restEndWallClockMs = 2_000_000L,
            activeWorkout = activeWorkout
        )
        assertEquals(LivePillMode.RESTING, restOnlyDuringRest?.mode)

        val restOnlyAfterRest = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = false, liveRestTimerPillEnabled = true),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = activeWorkout
        )
        assertNull(restOnlyAfterRest)

        // 4. Both OFF -> suppressed (except explicit TEST_PILL tested separately)
        val bothOff = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = false, liveRestTimerPillEnabled = false),
            restTimer = activeRest,
            restEndWallClockMs = 2_000_000L,
            activeWorkout = activeWorkout
        )
        assertNull(bothOff)
    }

    @Test
    fun legacyExerciseNames_areSanitizedInRestingAndActiveWorkoutSpecs() {
        val restSpec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = RestTimerState(
                isActive = true,
                remainingSeconds = 45,
                totalSeconds = 90,
                remainingMs = 45_000L,
                totalDurationMs = 90_000L,
                exerciseName = "Smith Machine RDL (Alt: DB RDL)",
                nextSetLabel = "Set 2/3"
            ),
            restEndWallClockMs = 2_000_000L,
            activeWorkout = ActiveWorkoutLiveState()
        )
        assertEquals("Smith Machine RDL", restSpec?.title)

        val workoutSpec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState(
                isActive = true,
                dayTitle = "Saturday · Legs B",
                startedAtEpochMs = 1_000_000L,
                completedWorkingSets = 3,
                totalWorkingSets = 18,
                nextExerciseName = "Smith Machine RDL (Alt: DB RDL)",
                nextExerciseSetSummary = "Set 1/3"
            )
        )
        assertEquals("Next: Smith Machine RDL (Set 1/3)", workoutSpec?.contentText)
    }

    @Test
    fun lockscreenPrivacyRedaction_neverLeaksExerciseWeightOrSplit() {
        val privateSettings = NotificationSettings(showLockscreenDetails = false)
        val workoutSpec = LiveNotificationContentCalculator.compute(
            settings = privateSettings,
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState(
                isActive = true,
                dayTitle = "Monday · Push",
                startedAtEpochMs = 1_000_000L,
                completedWorkingSets = 4,
                totalWorkingSets = 18,
                nextExerciseName = "Incline Press",
                nextExerciseSetSummary = "Set 2/3"
            )
        )!!
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, workoutSpec.visibility)
        assertEquals("Workout Active", workoutSpec.publicRedactedTitle)
        assertFalse(workoutSpec.publicRedactedTitle.contains("Push"))
        assertFalse(workoutSpec.publicRedactedContentText.contains("Incline"))

        val restSpec = LiveNotificationContentCalculator.compute(
            settings = privateSettings,
            restTimer = RestTimerState(
                isActive = true,
                remainingSeconds = 60,
                totalSeconds = 90,
                remainingMs = 60_000L,
                totalDurationMs = 90_000L,
                exerciseName = "Incline Press",
                nextSetLabel = "Set 2/3",
                nextSetTargetText = "Next: Set 2/3 · 85 kg × 8–10"
            ),
            restEndWallClockMs = 2_000_000L,
            activeWorkout = ActiveWorkoutLiveState()
        )!!
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, restSpec.visibility)
        assertEquals("Rest Timer", restSpec.publicRedactedTitle)
        assertFalse(restSpec.publicRedactedContentText.contains("85 kg"))
        assertFalse(restSpec.publicRedactedContentText.contains("Incline"))
    }

    @Test
    fun shortCriticalText_enforcesUnderSevenChars_andNullDuringActiveChronometer() {
        assertNull(LiveNotificationContentCalculator.sanitizeShortCriticalText("Paused", usesChronometer = true))
        assertEquals("Paused", LiveNotificationContentCalculator.sanitizeShortCriticalText("Paused", usesChronometer = false))
        val clamped = LiveNotificationContentCalculator.sanitizeShortCriticalText("LongStatusLabel", usesChronometer = false)
        assertNotNull(clamped)
        assertTrue(clamped!!.length < 7)
        assertNull(LiveNotificationContentCalculator.sanitizeShortCriticalText("   ", usesChronometer = false))
    }

    @Test
    fun metricSlots_respectMaxCountAndTenCharLabelLimit_andDeleteIntentSuppressesRest() {
        val rest = RestTimerState(
            isActive = true,
            remainingSeconds = 45,
            totalSeconds = 90,
            remainingMs = 45_000L,
            totalDurationMs = 90_000L,
            exerciseName = "Hack Squat",
            nextSetLabel = "Set 2/3"
        )
        val workout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Wednesday · Legs A",
            startedAtEpochMs = 1_000_000L,
            completedWorkingSets = 6,
            totalWorkingSets = 18
        )

        val spec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = rest,
            restEndWallClockMs = 2_000_000L,
            activeWorkout = workout
        )!!
        assertTrue(spec.metrics.size in 1..LiveNotificationContentCalculator.MAX_METRICS_COUNT)
        assertTrue(spec.metrics.all { it.label.length <= LiveNotificationContentCalculator.MAX_METRIC_LABEL_CHARS })
        assertTrue(spec.metrics.any { it.isCritical })

        // deleteIntent dismissal suppresses active rest too
        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(),
                restTimer = rest,
                restEndWallClockMs = 2_000_000L,
                activeWorkout = workout,
                userDismissedCurrent = true
            )
        )
    }

    @Test
    fun edgeCases_incompleteWorkoutWithNullNextExercise_finishedRestFallback_andClamping() {
        // Incomplete workout with null nextExerciseName must NOT claim "All 4/18 sets logged"
        val partialNoNext = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState(
                isActive = true,
                dayTitle = "Monday · Push",
                startedAtEpochMs = 1_000_000L,
                completedWorkingSets = 4,
                totalWorkingSets = 18,
                nextExerciseName = null,
                nextExerciseDefaultRestSeconds = 5 // should clamp to >= 15
            )
        )!!
        assertEquals("4/18 sets logged", partialNoNext.contentText)
        assertEquals(15, partialNoNext.defaultRestSeconds)

        // Finished rest (finishedAlert = true) falls back to ACTIVE_WORKOUT if workout active, else null
        val finishedRest = RestTimerState(
            isActive = true,
            remainingSeconds = 0,
            totalSeconds = 90,
            finishedAlert = true,
            exerciseName = "Incline Press"
        )
        val fallbackWorkout = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = finishedRest,
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState(
                isActive = true,
                dayTitle = "Monday · Push",
                startedAtEpochMs = 1_000_000L,
                completedWorkingSets = 20, // > totalWorkingSets should clamp to 18
                totalWorkingSets = 18,
                nextExerciseDefaultRestSeconds = 900 // should clamp to <= 600
            )
        )!!
        assertEquals(LivePillMode.ACTIVE_WORKOUT, fallbackWorkout.mode)
        assertEquals(1000, fallbackWorkout.progressValue)
        assertEquals(600, fallbackWorkout.defaultRestSeconds)

        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(),
                restTimer = finishedRest,
                restEndWallClockMs = 0L,
                activeWorkout = ActiveWorkoutLiveState(isActive = false)
            )
        )

        // RestTimerState with 0ms duration fields falls back to whole-second fields & uses restTimer.exerciseId
        val secondsOnlyRest = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(),
            restTimer = RestTimerState(
                isActive = true,
                remainingSeconds = 45,
                totalSeconds = 90,
                remainingMs = 0L,
                totalDurationMs = 0L,
                exerciseId = 402L,
                exerciseName = "Cable Fly"
            ),
            restEndWallClockMs = 2_000_000L,
            activeWorkout = ActiveWorkoutLiveState(isActive = true, nextExerciseId = 401L, dayOfWeek = 5, weekNumber = 3)
        )!!
        assertEquals(500, secondsOnlyRest.progressValue)
        assertEquals(402L, secondsOnlyRest.nextExerciseId)
        assertEquals(5, secondsOnlyRest.dayOfWeek)
        assertEquals(3, secondsOnlyRest.weekNumber)

        // Active workout with invalid startedAtEpochMs <= 0 returns null
        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(),
                restTimer = RestTimerState(),
                restEndWallClockMs = 0L,
                activeWorkout = ActiveWorkoutLiveState(isActive = true, startedAtEpochMs = 0L)
            )
        )

        // Test pill with showLockscreenDetails = false redacts cleanly; expired test pill (0ms) falls through
        val privateTest = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(showLockscreenDetails = false),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState(),
            testPill = TestLivePillState(isActive = true, fixedEndWallClockMs = 9_000L, remainingMs = 5_000L, totalDurationMs = 15_000L)
        )!!
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, privateTest.visibility)
        assertEquals("Rest Timer", privateTest.publicRedactedTitle)
        assertFalse(privateTest.publicRedactedContentText.contains("80 kg"))

        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(),
                restTimer = RestTimerState(),
                restEndWallClockMs = 0L,
                activeWorkout = ActiveWorkoutLiveState(),
                testPill = TestLivePillState(isActive = true, remainingMs = 0L)
            )
        )
    }
}
