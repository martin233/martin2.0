package com.martin.fitness

import androidx.core.app.NotificationCompat
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.LiveNotificationAction
import com.martin.fitness.ui.notifications.LiveNotificationContentCalculator
import com.martin.fitness.ui.notifications.LiveNotificationIcon
import com.martin.fitness.ui.notifications.LivePillMode
import com.martin.fitness.ui.notifications.NotificationSettings
import com.martin.fitness.ui.notifications.RestTimerPhase
import com.martin.fitness.ui.notifications.RestTimerPhaseCalculator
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
        assertEquals(RestTimerPhase.RECOVERING, spec.restPhase)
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
    fun restPhaseColors_standardAndShortRests_exactBoundarySecondsAndPausedSlate() {
        // Verify exact hex values
        assertEquals(0xFF1A8CFF.toInt(), RestTimerPhase.RECOVERING.colorArgb)
        assertEquals(0xFFFF9F0A.toInt(), RestTimerPhase.GET_SET.colorArgb)
        assertEquals(0xFF30D158.toInt(), RestTimerPhase.GO_TIME.colorArgb)
        assertEquals(0xFF8E8E93.toInt(), RestTimerPhase.PAUSED.colorArgb)

        // Standard 180s rest (> 60s): > 30s Recovering, 11..30s Get Set, <= 10s Go Time
        assertEquals(RestTimerPhase.RECOVERING, RestTimerPhaseCalculator.resolvePhase(31_000L, 180_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(30_000L, 180_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(11_000L, 180_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(10_000L, 180_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(0L, 180_000L, isPaused = false))

        // Standard 90s rest: exact boundary checks 31/30, 11/10, 0
        assertEquals(RestTimerPhase.RECOVERING, RestTimerPhaseCalculator.resolvePhase(31_000L, 90_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(30_000L, 90_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(11_000L, 90_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(10_000L, 90_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(0L, 90_000L, isPaused = false))
        assertEquals(RestTimerPhase.PAUSED, RestTimerPhaseCalculator.resolvePhase(70_000L, 90_000L, isPaused = true))

        // Short 45s rest (<= 60s): > 50% (22.5s) Blue, > 20% (9s)..50% Amber, <= 20% (9s) Emerald
        assertEquals(RestTimerPhase.RECOVERING, RestTimerPhaseCalculator.resolvePhase(23_000L, 45_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(22_500L, 45_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(9_001L, 45_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(9_000L, 45_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(0L, 45_000L, isPaused = false))

        // Short 15s Settings test pill (<= 60s): > 50% (7.5s) Blue, > 20% (3s)..50% Amber, <= 20% (3s) Emerald
        assertEquals(RestTimerPhase.RECOVERING, RestTimerPhaseCalculator.resolvePhase(8_000L, 15_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(7_500L, 15_000L, isPaused = false))
        assertEquals(RestTimerPhase.GET_SET, RestTimerPhaseCalculator.resolvePhase(3_001L, 15_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(3_000L, 15_000L, isPaused = false))
        assertEquals(RestTimerPhase.GO_TIME, RestTimerPhaseCalculator.resolvePhase(0L, 15_000L, isPaused = false))
    }

    @Test
    fun phaseBoundaryRepushSchedule_computesExactDelays_andReschedulesCleanlyOnAdjustments() {
        // Fresh 90s rest: exact repushes at 60s (30s left -> Get Set) and 80s (10s left -> Go Time)
        assertEquals(
            60_000L,
            RestTimerPhaseCalculator.nextTransitionDelayMs(90_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            listOf(60_000L, 80_000L),
            RestTimerPhaseCalculator.computeRepushScheduleMs(90_000L, 90_000L, isPaused = false)
        )

        // Fresh 180s rest: exact repushes at 150s (30s left) and 170s (10s left)
        assertEquals(
            listOf(150_000L, 170_000L),
            RestTimerPhaseCalculator.computeRepushScheduleMs(180_000L, 180_000L, isPaused = false)
        )

        // User taps -15s when 40s remain -> 25s remain (immediately Get Set), only 10s boundary left in 15s
        assertEquals(
            RestTimerPhase.GET_SET,
            RestTimerPhaseCalculator.resolvePhase(25_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            15_000L,
            RestTimerPhaseCalculator.nextTransitionDelayMs(25_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            listOf(15_000L),
            RestTimerPhaseCalculator.computeRepushScheduleMs(25_000L, 90_000L, isPaused = false)
        )

        // User taps +15s when 20s remain -> 35s remain (back in Recovering), reschedules 5s & 25s
        assertEquals(
            RestTimerPhase.RECOVERING,
            RestTimerPhaseCalculator.resolvePhase(35_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            5_000L,
            RestTimerPhaseCalculator.nextTransitionDelayMs(35_000L, 90_000L, isPaused = false)
        )
        assertEquals(
            listOf(5_000L, 25_000L),
            RestTimerPhaseCalculator.computeRepushScheduleMs(35_000L, 90_000L, isPaused = false)
        )

        // Short 45s rest +15s at 40s remaining -> expandedTotal = 55s (still <= 60s short rest):
        // 50% = 27.5s, 20% = 11s -> delays 27_500ms & 44_000ms
        assertEquals(
            listOf(27_500L, 44_000L),
            RestTimerPhaseCalculator.computeRepushScheduleMs(55_000L, 55_000L, isPaused = false)
        )

        // 15s Settings test pill: 50% = 7.5s (delay 7_500ms), 20% = 3s (delay 12_000ms)
        assertEquals(
            listOf(7_500L, 12_000L),
            RestTimerPhaseCalculator.computeRepushScheduleMs(15_000L, 15_000L, isPaused = false)
        )

        // Already in final Go Time phase, paused, or 0ms -> no further repushes scheduled
        assertNull(RestTimerPhaseCalculator.nextTransitionDelayMs(10_000L, 90_000L, isPaused = false))
        assertEquals(emptyList<Long>(), RestTimerPhaseCalculator.computeRepushScheduleMs(8_000L, 90_000L, isPaused = false))
        assertNull(RestTimerPhaseCalculator.nextTransitionDelayMs(50_000L, 90_000L, isPaused = true))
        assertNull(RestTimerPhaseCalculator.nextTransitionDelayMs(0L, 90_000L, isPaused = false))
    }

    @Test
    fun restProgressBarTickCadence_distinguishesShortVsStandard_snapsOnPhaseBoundaries_andStopsWhenPaused() {
        // Short rests (<= 60s, incl. 15s Settings test pill) tick every 1s
        assertEquals(1_000L, RestTimerPhaseCalculator.progressBarTickIntervalMs(15_000L, isPaused = false))
        assertEquals(1_000L, RestTimerPhaseCalculator.progressBarTickIntervalMs(45_000L, isPaused = false))
        assertEquals(1_000L, RestTimerPhaseCalculator.progressBarTickIntervalMs(60_000L, isPaused = false))

        // Standard rests (> 60s) tick every 2s
        assertEquals(2_000L, RestTimerPhaseCalculator.progressBarTickIntervalMs(90_000L, isPaused = false))
        assertEquals(2_000L, RestTimerPhaseCalculator.progressBarTickIntervalMs(180_000L, isPaused = false))

        // Paused or zero duration -> null (zero polling)
        assertNull(RestTimerPhaseCalculator.progressBarTickIntervalMs(90_000L, isPaused = true))
        assertNull(RestTimerPhaseCalculator.progressBarTickIntervalMs(0L, isPaused = false))

        // Standard 90s rest: 2s tick far from boundaries, snaps immediately to 30s & 10s boundaries
        assertEquals(2_000L, RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(50_000L, 90_000L, isPaused = false))
        assertEquals(500L, RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(30_500L, 90_000L, isPaused = false))
        assertEquals(1_200L, RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(11_200L, 90_000L, isPaused = false))
        assertEquals(2_000L, RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(8_000L, 90_000L, isPaused = false))
        assertEquals(600L, RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(600L, 90_000L, isPaused = false))

        // Short 15s test pill: 1s tick, snaps cleanly to 7.5s (50%) and 3s (20%)
        assertEquals(1_000L, RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(12_000L, 15_000L, isPaused = false))
        assertEquals(500L, RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(8_000L, 15_000L, isPaused = false))

        // After +15s extends a 55s short rest to 70s -> automatically switches to 2s standard cadence
        assertEquals(2_000L, RestTimerPhaseCalculator.progressBarTickIntervalMs(70_000L, isPaused = false))

        // Paused or expired -> null
        assertNull(RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(40_000L, 90_000L, isPaused = true))
        assertNull(RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(0L, 90_000L, isPaused = false))
    }

    @Test
    fun activeWorkoutSubtitle_stripsEquipmentParens_truncatesLongNames_andFallsBackCleanly() {
        // Strips trailing parenthetical equipment tags so "Lying Leg Curl · 5/20 sets" fits cleanly on 1 line
        assertEquals(
            "Lying Leg Curl · 5/20 sets",
            LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
                exerciseName = "Lying Leg Curl (Machine)",
                completedWorkingSets = 5,
                totalWorkingSets = 20
            )
        )
        assertEquals(
            "Face Pull · 12/19 sets",
            LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
                exerciseName = "Face Pull (Cable)",
                completedWorkingSets = 12,
                totalWorkingSets = 19
            )
        )
        assertEquals(
            "Lateral Raise · 6/24 sets",
            LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
                exerciseName = "Lateral Raise (Dumbbell)",
                completedWorkingSets = 6,
                totalWorkingSets = 24
            )
        )
        assertEquals(
            "Smith Machine RDL · 4/20 sets",
            LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
                exerciseName = "Smith Machine RDL (Alt: DB RDL)",
                completedWorkingSets = 4,
                totalWorkingSets = 20
            )
        )

        // Long exercise name truncates cleanly within 19 chars so "· X/Y sets" never wraps onto line 2
        val longSub = LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
            exerciseName = "Incline Converging Chest Press (Machine)",
            completedWorkingSets = 7,
            totalWorkingSets = 18
        )
        assertTrue(longSub.endsWith("… · 7/18 sets"))
        assertTrue(longSub.substringBefore(" · ").length <= LiveNotificationContentCalculator.MAX_SUBTITLE_EXERCISE_CHARS)
        assertFalse(longSub.contains("Machine"))

        // Null / blank exercise falls back cleanly to sets count or "Live Workout"
        assertEquals(
            "Live · 18/18 sets",
            LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
                exerciseName = null,
                completedWorkingSets = 18,
                totalWorkingSets = 18
            )
        )
        assertEquals(
            "Live Workout",
            LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
                exerciseName = "   ",
                completedWorkingSets = 0,
                totalWorkingSets = 0
            )
        )

        // Exercise with 0 total sets shows just the cleaned base name
        assertEquals(
            "Hack Squat",
            LiveNotificationContentCalculator.formatActiveWorkoutSubtitle(
                exerciseName = "Hack Squat (Machine)",
                completedWorkingSets = 0,
                totalWorkingSets = 0
            )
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
        assertEquals("Hack Squat · 9/18 sets", spec.subText)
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
        assertEquals(9, spec.completedWorkingSets)
        assertEquals(18, spec.totalWorkingSets)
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
        assertEquals("Live Session", workoutSpec.publicRedactedSubText)
        assertFalse(workoutSpec.publicRedactedTitle.contains("Push"))
        assertFalse(workoutSpec.publicRedactedSubText.contains("Incline"))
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
