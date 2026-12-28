package com.martin.fitness

import androidx.core.app.NotificationCompat
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.LiveNotificationAction
import com.martin.fitness.ui.notifications.LiveNotificationContentCalculator
import com.martin.fitness.ui.notifications.LivePillMode
import com.martin.fitness.ui.notifications.NotificationSettings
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
    fun restingMode_takesPriorityOverActiveWorkout_andOmitsShortCriticalTextWhileTicking() {
        val rest = RestTimerState(
            isActive = true,
            isPaused = false,
            remainingSeconds = 75,
            totalSeconds = 150,
            exerciseName = "Incline Chest Press",
            nextSetLabel = "Set 2",
            dayTitle = "Monday · Push"
        )
        val workout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Monday · Push",
            startedAtEpochMs = 1_000_000L,
            completedWorkingSets = 4,
            totalWorkingSets = 18,
            nextExerciseName = "Incline Chest Press"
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
        assertEquals("Rest · Incline Chest Press", spec.title)
        assertEquals("Next: Set 2 · Monday · Push", spec.contentText)
        assertEquals(50, spec.progressPercent)
        assertTrue(spec.usesChronometer)
        assertTrue(spec.chronometerCountDown)
        assertTrue(spec.showWhen)
        assertEquals(2_000_000L, spec.whenEpochMs)
        // Must omit shortCriticalText while chronometer is ticking so pill shows live countdown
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
    fun restingMode_whenPaused_disablesChronometerAndSetsPausedShortCriticalText() {
        val rest = RestTimerState(
            isActive = true,
            isPaused = true,
            remainingSeconds = 45,
            totalSeconds = 90,
            exerciseName = "Dual-Cable Fly",
            nextSetLabel = "Set 3",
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
        assertEquals("Rest Paused · Dual-Cable Fly", spec.title)
        assertFalse(spec.usesChronometer)
        assertFalse(spec.showWhen)
        assertEquals("Paused", spec.shortCriticalText)
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, spec.visibility)
        assertEquals(50, spec.progressPercent)
        assertFalse(spec.colorized)
    }

    @Test
    fun activeWorkoutMode_showsElapsedChronometerWithoutShortCriticalText_andTracksSetProgress() {
        val workout = ActiveWorkoutLiveState(
            isActive = true,
            dayTitle = "Wednesday · Legs A",
            startedAtEpochMs = 5_000_000L,
            completedWorkingSets = 9,
            totalWorkingSets = 18,
            nextExerciseName = "Hack Squat"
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
        assertEquals("Wednesday · Legs A", spec.title)
        assertEquals("9/18 sets · Next: Hack Squat", spec.contentText)
        assertEquals(50, spec.progressPercent)
        assertTrue(spec.usesChronometer)
        assertFalse(spec.chronometerCountDown)
        assertEquals(5_000_000L, spec.whenEpochMs)
        assertNull(spec.shortCriticalText)
        assertEquals(listOf(LiveNotificationAction.OPEN), spec.actions)
        assertFalse(spec.colorized)
    }

    @Test
    fun testPillMode_takesHighestPriority_andUsesLiveCountdownWithoutShortCriticalText() {
        val spec = LiveNotificationContentCalculator.compute(
            settings = NotificationSettings(liveWorkoutPillEnabled = false, liveRestTimerPillEnabled = false),
            restTimer = RestTimerState(),
            restEndWallClockMs = 0L,
            activeWorkout = ActiveWorkoutLiveState(),
            testPill = TestLivePillState(
                isActive = true,
                endWallClockMs = 9_000_000L,
                remainingSeconds = 12,
                totalSeconds = 15
            ),
            userDismissedCurrent = true
        )

        assertNotNull(spec)
        spec!!
        assertEquals(LivePillMode.TEST_PILL, spec.mode)
        assertEquals("Test Live Pill · 15s", spec.title)
        assertEquals(80, spec.progressPercent)
        assertTrue(spec.usesChronometer)
        assertTrue(spec.chronometerCountDown)
        assertNull(spec.shortCriticalText)
        assertTrue(spec.requestPromotedOngoing)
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

        // User dismissed -> suppressed
        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(),
                restTimer = RestTimerState(),
                restEndWallClockMs = 0L,
                activeWorkout = activeWorkout,
                userDismissedCurrent = true
            )
        )

        // Toggle disabled -> null
        assertNull(
            LiveNotificationContentCalculator.compute(
                settings = NotificationSettings(liveWorkoutPillEnabled = false),
                restTimer = RestTimerState(),
                restEndWallClockMs = 0L,
                activeWorkout = activeWorkout
            )
        )

        // Neither rest nor workout active -> clean teardown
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
    fun coarseProgressBucket_groupsFiveSecondIntervalsToAvoidOneSecondNotifySpam() {
        assertEquals(0, LiveNotificationContentCalculator.coarseProgressBucket(0))
        assertEquals(1, LiveNotificationContentCalculator.coarseProgressBucket(1))
        assertEquals(1, LiveNotificationContentCalculator.coarseProgressBucket(5))
        assertEquals(2, LiveNotificationContentCalculator.coarseProgressBucket(6))
        assertEquals(2, LiveNotificationContentCalculator.coarseProgressBucket(10))
        assertEquals(3, LiveNotificationContentCalculator.coarseProgressBucket(15))
    }
}
