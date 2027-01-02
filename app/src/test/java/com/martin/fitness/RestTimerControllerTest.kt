package com.martin.fitness

import com.martin.fitness.ui.timer.RestTimerAlarmScheduler
import com.martin.fitness.ui.timer.RestTimerController
import com.martin.fitness.ui.timer.RestTimerPersistence
import com.martin.fitness.ui.timer.RestTimerRehydrationResult
import com.martin.fitness.ui.timer.RestTimerSnapshot
import com.martin.fitness.ui.timer.RestTimerSnapshotMath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RestTimerControllerTest {

    private class FakeRestTimerPersistence(
        var snapshot: RestTimerSnapshot? = null,
        private val loadGate: CompletableDeferred<Unit>? = null
    ) : RestTimerPersistence {
        var saveCount: Int = 0
        var clearCount: Int = 0

        override suspend fun loadSnapshot(): RestTimerSnapshot? {
            loadGate?.await()
            return snapshot
        }

        override suspend fun saveSnapshot(snapshot: RestTimerSnapshot) {
            saveCount++
            this.snapshot = snapshot
        }

        override suspend fun clearSnapshot() {
            clearCount++
            snapshot = null
        }
    }

    private class FakeAlarmScheduler : RestTimerAlarmScheduler {
        var scheduledWallClockMs: Long? = null
        var scheduledExerciseName: String? = null
        var scheduleCalls: Int = 0
        var cancelCalls: Int = 0

        override fun schedule(triggerAtWallClockMs: Long, exerciseName: String) {
            scheduleCalls++
            scheduledWallClockMs = triggerAtWallClockMs
            scheduledExerciseName = exerciseName
        }

        override fun cancel() {
            cancelCalls++
            scheduledWallClockMs = null
        }
    }

    @Test
    fun start_adjust_togglePause_and_completion_manageStatePersistenceAndDozeAlarms() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var elapsedMs = 10_000L
        var wallMs = 1_750_000_000_000L
        val persistence = FakeRestTimerPersistence()
        val alarms = FakeAlarmScheduler()

        val controller = RestTimerController(
            context = null,
            restTimerPersistence = persistence,
            alarmScheduler = alarms,
            elapsedRealtimeProvider = { elapsedMs },
            wallClockProvider = { wallMs },
            screenInteractiveProvider = { true },
            notificationPermissionProvider = { true },
            mainDispatcher = dispatcher,
            dispatchSystemEffects = false
        )
        runCurrent()

        controller.start(
            seconds = 90,
            exerciseName = "Incline Converging Press",
            exerciseId = 101L,
            nextSetLabel = "Set 2/3",
            nextSetTargetText = "Next: 8-10 reps",
            dayTitle = "Monday · Push"
        )
        runCurrent()

        assertTrue(controller.state.value.isActive)
        assertFalse(controller.state.value.isPaused)
        assertEquals(90, controller.state.value.remainingSeconds)
        assertEquals(101L, controller.state.value.exerciseId)
        assertEquals(wallMs + 90_000L, alarms.scheduledWallClockMs)
        assertNotNull(persistence.snapshot)
        assertEquals(wallMs + 90_000L, persistence.snapshot?.endWallClockMs)

        // Adjust -15s -> 75s remaining, Doze alarm rescheduled
        controller.adjust(-15)
        runCurrent()
        assertEquals(75, controller.state.value.remainingSeconds)
        assertEquals(wallMs + 75_000L, alarms.scheduledWallClockMs)
        assertEquals(wallMs + 75_000L, persistence.snapshot?.endWallClockMs)

        // Pause -> cancels Doze alarm and persists pausedRemainingMs
        controller.togglePause()
        runCurrent()
        assertTrue(controller.state.value.isPaused)
        assertNull(alarms.scheduledWallClockMs)
        assertEquals(true, persistence.snapshot?.isPaused)
        assertEquals(75_000L, persistence.snapshot?.pausedRemainingMs)

        // Resume -> reschedules Doze alarm
        elapsedMs += 5_000L
        wallMs += 5_000L
        controller.togglePause()
        runCurrent()
        assertFalse(controller.state.value.isPaused)
        assertEquals(wallMs + 75_000L, alarms.scheduledWallClockMs)
        assertEquals(false, persistence.snapshot?.isPaused)

        // Complete at 0:00 -> sets finishedAlert, clears persistence, cancels Doze alarm
        elapsedMs += 75_000L
        wallMs += 75_000L
        controller.syncWithClock()
        runCurrent()
        assertTrue(controller.state.value.finishedAlert)
        assertEquals(0, controller.state.value.remainingSeconds)
        assertNull(alarms.scheduledWallClockMs)
        assertNull(persistence.snapshot)

        controller.dismiss()
        runCurrent()
    }

    @Test
    fun screenOff_gatesPhaseBoundaryRepush_andScreenOnSnapsAndResumes() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var elapsedMs = 5_000L
        var wallMs = 1_750_000_000_000L
        var screenOn = false
        val controller = RestTimerController(
            context = null,
            restTimerPersistence = FakeRestTimerPersistence(),
            alarmScheduler = FakeAlarmScheduler(),
            elapsedRealtimeProvider = { elapsedMs },
            wallClockProvider = { wallMs },
            screenInteractiveProvider = { screenOn },
            notificationPermissionProvider = { true },
            mainDispatcher = dispatcher,
            dispatchSystemEffects = false
        )
        runCurrent()

        // Screen off: ProgressStyle repush loop MUST NOT run (zero pocket IPC drain)
        controller.start(seconds = 90, exerciseName = "Wide T-Bar Row")
        runCurrent()
        assertFalse(
            "Phase repush job must stay inactive while screen is off",
            controller.isPhaseRepushActive
        )

        // 30s pass in pocket
        elapsedMs += 30_000L
        wallMs += 30_000L
        assertFalse(controller.isPhaseRepushActive)

        // Screen wakes -> immediately snaps remaining time and starts ProgressStyle repush loop
        screenOn = true
        controller.onScreenTurnedOn()
        runCurrent()
        assertEquals(60, controller.state.value.remainingSeconds)
        assertTrue(
            "Phase repush job should resume immediately when screen turns on",
            controller.isPhaseRepushActive
        )

        // Also confirm Test Live Pill respects screen-off gating
        screenOn = false
        controller.triggerTestLivePill(durationSeconds = 15)
        runCurrent()
        assertFalse(
            "Test pill phase repush must stay inactive while screen is off",
            controller.isTestPhaseRepushActive
        )

        controller.resetForRestoreOrMesocycleChange()
        runCurrent()
    }

    @Test
    fun rehydration_recoversActiveAndPausedSnapshots_andSilentlyClearsExpiredSnapshot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val nowElapsed = 50_000L
        val nowWall = 1_750_000_100_000L

        // 1. Active snapshot recovers remaining countdown & re-arms Doze alarm
        val activePersistence = FakeRestTimerPersistence(
            snapshot = RestTimerSnapshot(
                isActive = true,
                isPaused = false,
                endWallClockMs = nowWall + 45_000L,
                pausedRemainingMs = 0L,
                totalDurationMs = 90_000L,
                exerciseId = 202L,
                exerciseName = "Wide T-Bar Row",
                nextSetLabel = "Set 2/3",
                dayTitle = "Tuesday · Pull"
            )
        )
        val activeAlarms = FakeAlarmScheduler()
        val activeController = RestTimerController(
            context = null,
            restTimerPersistence = activePersistence,
            alarmScheduler = activeAlarms,
            elapsedRealtimeProvider = { nowElapsed },
            wallClockProvider = { nowWall },
            screenInteractiveProvider = { false },
            notificationPermissionProvider = { true },
            mainDispatcher = dispatcher,
            dispatchSystemEffects = false
        )
        runCurrent()
        assertTrue(activeController.state.value.isActive)
        assertFalse(activeController.state.value.isPaused)
        assertEquals(45, activeController.state.value.remainingSeconds)
        assertEquals(202L, activeController.state.value.exerciseId)
        assertEquals(nowWall + 45_000L, activeAlarms.scheduledWallClockMs)
        activeController.resetForRestoreOrMesocycleChange()

        // 2. Paused snapshot recovers paused state without arming Doze alarm
        val pausedPersistence = FakeRestTimerPersistence(
            snapshot = RestTimerSnapshot(
                isActive = true,
                isPaused = true,
                endWallClockMs = 0L,
                pausedRemainingMs = 30_000L,
                totalDurationMs = 120_000L,
                exerciseName = "Hack Squat"
            )
        )
        val pausedAlarms = FakeAlarmScheduler()
        val pausedController = RestTimerController(
            context = null,
            restTimerPersistence = pausedPersistence,
            alarmScheduler = pausedAlarms,
            elapsedRealtimeProvider = { nowElapsed },
            wallClockProvider = { nowWall },
            screenInteractiveProvider = { false },
            notificationPermissionProvider = { true },
            mainDispatcher = dispatcher,
            dispatchSystemEffects = false
        )
        runCurrent()
        assertTrue(pausedController.state.value.isActive)
        assertTrue(pausedController.state.value.isPaused)
        assertEquals(30, pausedController.state.value.remainingSeconds)
        assertNull(pausedAlarms.scheduledWallClockMs)
        pausedController.resetForRestoreOrMesocycleChange()

        // 3. Stale expired snapshot is silently cleared (no phantom finishedAlert)
        val expiredPersistence = FakeRestTimerPersistence(
            snapshot = RestTimerSnapshot(
                isActive = true,
                isPaused = false,
                endWallClockMs = nowWall - 15_000L,
                totalDurationMs = 90_000L,
                exerciseName = "Old Exercise"
            )
        )
        val expiredAlarms = FakeAlarmScheduler()
        val expiredController = RestTimerController(
            context = null,
            restTimerPersistence = expiredPersistence,
            alarmScheduler = expiredAlarms,
            elapsedRealtimeProvider = { nowElapsed },
            wallClockProvider = { nowWall },
            screenInteractiveProvider = { true },
            notificationPermissionProvider = { true },
            mainDispatcher = dispatcher,
            dispatchSystemEffects = false
        )
        runCurrent()
        assertFalse(expiredController.state.value.isActive)
        assertFalse(expiredController.state.value.finishedAlert)
        assertNull(expiredPersistence.snapshot)
        assertTrue(expiredPersistence.clearCount >= 1)
        assertNull(expiredAlarms.scheduledWallClockMs)
    }

    @Test
    fun rehydration_mutationGuard_neverOverwritesFreshUserStart() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val nowElapsed = 1_000L
        val nowWall = 1_750_000_000_000L
        val loadGate = CompletableDeferred<Unit>()
        val persistence = FakeRestTimerPersistence(
            snapshot = RestTimerSnapshot(
                isActive = true,
                isPaused = false,
                endWallClockMs = nowWall + 30_000L,
                totalDurationMs = 60_000L,
                exerciseName = "Stale Exercise From Disk"
            ),
            loadGate = loadGate
        )
        val alarms = FakeAlarmScheduler()

        val controller = RestTimerController(
            context = null,
            restTimerPersistence = persistence,
            alarmScheduler = alarms,
            elapsedRealtimeProvider = { nowElapsed },
            wallClockProvider = { nowWall },
            screenInteractiveProvider = { false },
            notificationPermissionProvider = { true },
            mainDispatcher = dispatcher,
            dispatchSystemEffects = false
        )
        runCurrent()

        // User starts a fresh 120s timer before disk rehydration finishes
        controller.start(seconds = 120, exerciseName = "Fresh User Exercise")
        runCurrent()

        // Now complete the slow disk read -> MUST be ignored by mutation guard
        loadGate.complete(Unit)
        runCurrent()

        assertTrue(controller.state.value.isActive)
        assertEquals("Fresh User Exercise", controller.state.value.exerciseName)
        assertEquals(120, controller.state.value.remainingSeconds)
        assertEquals(nowWall + 120_000L, alarms.scheduledWallClockMs)

        controller.resetForRestoreOrMesocycleChange()
        runCurrent()
    }

    @Test
    fun dozeCompletionAlarm_andSnapshotMath_handleEdgeCases() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var elapsedMs = 20_000L
        var wallMs = 1_750_000_000_000L
        val persistence = FakeRestTimerPersistence()
        val alarms = FakeAlarmScheduler()

        // Pure math checks
        assertEquals(
            RestTimerRehydrationResult.NoneOrExpired,
            RestTimerSnapshotMath.resolveRehydration(
                snapshot = RestTimerSnapshot(isActive = true, isPaused = false, endWallClockMs = wallMs),
                nowWallClockMs = wallMs,
                nowElapsedRealtimeMs = elapsedMs
            )
        )

        val controller = RestTimerController(
            context = null,
            restTimerPersistence = persistence,
            alarmScheduler = alarms,
            elapsedRealtimeProvider = { elapsedMs },
            wallClockProvider = { wallMs },
            screenInteractiveProvider = { false },
            notificationPermissionProvider = { true },
            mainDispatcher = dispatcher,
            dispatchSystemEffects = false
        )
        runCurrent()

        controller.start(seconds = 60, exerciseName = "Smith RDL")
        runCurrent()

        // Advance to exact Doze alarm trigger
        elapsedMs += 60_000L
        wallMs += 60_000L
        controller.onDozeCompletionAlarmFired(fallbackExerciseName = "Smith RDL")
        runCurrent()

        assertTrue(controller.state.value.finishedAlert)
        assertEquals(0, controller.state.value.remainingSeconds)
        assertNull(alarms.scheduledWallClockMs)
        assertNull(persistence.snapshot)

        // Hard reset clears active state, alarms, and persistence cleanly
        controller.start(seconds = 90, exerciseName = "Flat Press")
        runCurrent()
        controller.resetForRestoreOrMesocycleChange()
        runCurrent()
        assertFalse(controller.state.value.isActive)
        assertNull(controller.liveSpec.value)
        assertNull(alarms.scheduledWallClockMs)
        assertNull(persistence.snapshot)
    }
}
