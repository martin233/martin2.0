package com.martin.fitness.ui.timer

import android.app.Notification
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.LiveNotificationContentCalculator
import com.martin.fitness.ui.notifications.LiveNotificationPermissionHelper
import com.martin.fitness.ui.notifications.LiveNotificationSpec
import com.martin.fitness.ui.notifications.NotificationPreferences
import com.martin.fitness.ui.notifications.NotificationSettings
import com.martin.fitness.ui.notifications.RestTimerPhaseCalculator
import com.martin.fitness.ui.notifications.TestLivePillState
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class RestTimerState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val remainingMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val exerciseId: Long? = null,
    val exerciseName: String = "",
    val nextSetLabel: String = "",
    val nextSetTargetText: String = "",
    val dayTitle: String = "",
    val finishedAlert: Boolean = false,
    val notificationVersion: Long = 0L
) {
    val progress: Float
        get() = if (totalDurationMs > 0L) {
            (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
        } else if (totalSeconds > 0) {
            (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

internal object RestTimerClockMath {
    /**
     * Computes ceiling whole seconds remaining from a monotonic elapsedRealtime end-timestamp.
     */
    fun remainingSecondsFromEnd(endElapsedRealtimeMs: Long, nowElapsedRealtimeMs: Long): Int {
        val remainingMs = (endElapsedRealtimeMs - nowElapsedRealtimeMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return 0
        return ((remainingMs + 999L) / 1_000L).toInt()
    }

    /**
     * Converts monotonic elapsedRealtime countdown into a wall-clock epoch target timestamp
     * suitable for NotificationCompat.Builder.setWhen(...) + setUsesChronometer(true).
     */
    fun computeChronometerTargetWallClockMs(
        endElapsedRealtimeMs: Long,
        nowElapsedRealtimeMs: Long,
        nowWallClockMs: Long
    ): Long {
        val remainingMs = (endElapsedRealtimeMs - nowElapsedRealtimeMs).coerceAtLeast(0L)
        return nowWallClockMs + remainingMs
    }

    fun formatCountdown(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

class RestTimerController(
    private val context: Context?,
    private val notificationPreferences: NotificationPreferences? = null,
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler? = null,
    private val restTimerPersistence: RestTimerPersistence? = null,
    private val alarmScheduler: RestTimerAlarmScheduler? = context?.let { AndroidRestTimerAlarmScheduler(it) },
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val wallClockProvider: () -> Long = { System.currentTimeMillis() },
    private val screenInteractiveProvider: (() -> Boolean)? = null,
    private val notificationPermissionProvider: (() -> Boolean)? = null,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val dispatchSystemEffects: Boolean = true
) {

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private var timerJob: Job? = null
    private var phaseRepushJob: Job? = null
    private var autoDismissJob: Job? = null
    private var testPillJob: Job? = null
    private var testPhaseRepushJob: Job? = null
    private var testDiagnosticsJob: Job? = null
    private var rehydrationJob: Job? = null
    private var persistenceJob: Job? = null

    private val stateMutationSeq = AtomicLong(0L)
    private val persistenceWriteSeq = AtomicLong(0L)
    private var lastRehydratedExpiredSnapshot: RestTimerSnapshot? = null

    private var endElapsedRealtimeMs: Long = 0L
    // Fixed wall-clock end timestamp set ONLY on start/resume/-15s/+15s so phase-boundary
    // repushes NEVER jitter or stutter Android's native chronometer.
    private var fixedEndWallClockMs: Long = 0L
    private var pausedRemainingMs: Long = 0L

    private var testEndElapsedRealtimeMs: Long = 0L

    private var notificationSettings: NotificationSettings = NotificationSettings()
    private var activeWorkoutState: ActiveWorkoutLiveState = ActiveWorkoutLiveState()
    private var testPillState: TestLivePillState = TestLivePillState()
    private var userDismissedCurrentNotification: Boolean = false

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private val _liveSpec = MutableStateFlow<LiveNotificationSpec?>(null)
    val liveSpec: StateFlow<LiveNotificationSpec?> = _liveSpec.asStateFlow()

    private val _testPillFeedback = MutableStateFlow<String?>(null)
    val testPillFeedback: StateFlow<String?> = _testPillFeedback.asStateFlow()

    internal val isPhaseRepushActive: Boolean
        get() = phaseRepushJob?.isActive == true

    internal val isTestPhaseRepushActive: Boolean
        get() = testPhaseRepushJob?.isActive == true

    init {
        if (notificationPreferences != null) {
            scope.launch {
                notificationPreferences.notificationSettingsFlow
                    .map {
                        Triple(
                            it.liveWorkoutPillEnabled,
                            it.liveRestTimerPillEnabled,
                            it.showLockscreenDetails
                        )
                    }
                    .distinctUntilChanged()
                    .collect { (workoutOn, restOn, showDetails) ->
                        val reEnabledPill = (!notificationSettings.liveWorkoutPillEnabled && workoutOn) ||
                            (!notificationSettings.liveRestTimerPillEnabled && restOn)
                        notificationSettings = notificationSettings.copy(
                            liveWorkoutPillEnabled = workoutOn,
                            liveRestTimerPillEnabled = restOn,
                            showLockscreenDetails = showDetails
                        )
                        if (reEnabledPill) {
                            userDismissedCurrentNotification = false
                        }
                        refreshLiveNotification(fromBackgroundAction = !isScreenInteractive())
                    }
            }
        }
        rehydrateFromPersistence()
    }

    /**
     * Rehydrates an active or paused rest countdown after process death.
     * Protected by [stateMutationSeq] so a delayed disk read can never overwrite a fresh `start()`.
     * Expired snapshots (`endWallClockMs <= now`) are silently cleared without firing phantom buzzes.
     */
    fun rehydrateFromPersistence() {
        val persistence = restTimerPersistence ?: return
        if (rehydrationJob?.isActive == true) return
        val expectedMutationSeq = stateMutationSeq.get()
        rehydrationJob = scope.launch {
            val snapshot = runCatching { persistence.loadSnapshot() }.getOrNull() ?: return@launch
            if (stateMutationSeq.get() != expectedMutationSeq || _state.value.isActive) {
                return@launch
            }
            val nowWall = wallClockProvider()
            val nowElapsed = elapsedRealtimeProvider()
            when (val resolved = RestTimerSnapshotMath.resolveRehydration(snapshot, nowWall, nowElapsed)) {
                RestTimerRehydrationResult.NoneOrExpired -> {
                    if (snapshot.isActive && !snapshot.isPaused && snapshot.endWallClockMs > 0L) {
                        lastRehydratedExpiredSnapshot = snapshot
                    }
                    clearPersistedSnapshot()
                    alarmScheduler?.cancel()
                }

                is RestTimerRehydrationResult.Paused -> {
                    lastRehydratedExpiredSnapshot = null
                    endElapsedRealtimeMs = 0L
                    fixedEndWallClockMs = 0L
                    pausedRemainingMs = resolved.pausedRemainingMs
                    _state.value = RestTimerState(
                        isActive = true,
                        isPaused = true,
                        remainingSeconds = resolved.remainingSeconds,
                        totalSeconds = resolved.totalSeconds,
                        remainingMs = resolved.pausedRemainingMs,
                        totalDurationMs = resolved.totalDurationMs,
                        exerciseId = resolved.snapshot.exerciseId,
                        exerciseName = resolved.snapshot.exerciseName,
                        nextSetLabel = resolved.snapshot.nextSetLabel,
                        nextSetTargetText = resolved.snapshot.nextSetTargetText,
                        dayTitle = resolved.snapshot.dayTitle,
                        finishedAlert = false,
                        notificationVersion = _state.value.notificationVersion + 1L
                    )
                    alarmScheduler?.cancel()
                    refreshLiveNotification(fromBackgroundAction = true)
                }

                is RestTimerRehydrationResult.Running -> {
                    lastRehydratedExpiredSnapshot = null
                    endElapsedRealtimeMs = resolved.endElapsedRealtimeMs
                    fixedEndWallClockMs = resolved.fixedEndWallClockMs
                    pausedRemainingMs = 0L
                    _state.value = RestTimerState(
                        isActive = true,
                        isPaused = false,
                        remainingSeconds = resolved.remainingSeconds,
                        totalSeconds = resolved.totalSeconds,
                        remainingMs = resolved.remainingMs,
                        totalDurationMs = resolved.totalDurationMs,
                        exerciseId = resolved.snapshot.exerciseId,
                        exerciseName = resolved.snapshot.exerciseName,
                        nextSetLabel = resolved.snapshot.nextSetLabel,
                        nextSetTargetText = resolved.snapshot.nextSetTargetText,
                        dayTitle = resolved.snapshot.dayTitle,
                        finishedAlert = false,
                        notificationVersion = _state.value.notificationVersion + 1L
                    )
                    alarmScheduler?.schedule(
                        triggerAtWallClockMs = resolved.fixedEndWallClockMs,
                        exerciseName = resolved.snapshot.exerciseName
                    )
                    launchTicker()
                    schedulePhaseBoundaryRepush()
                    refreshLiveNotification(fromBackgroundAction = true)
                }
            }
        }
    }

    /**
     * Called by [RestTimerAlarmReceiver] when the Doze wakeup alarm fires at `fixedEndWallClockMs`.
     * NEVER starts a foreground service from the background — updates state, posts the silent
     * completion alert + `VibrationAttributes.USAGE_ALARM` vibration directly, and cleans up.
     */
    suspend fun onDozeCompletionAlarmFired(fallbackExerciseName: String = "") {
        rehydrationJob?.join()
        val current = _state.value
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()

        if (current.isActive && !current.isPaused && !current.finishedAlert) {
            val remainingMs = endElapsedRealtimeMs - nowElapsed
            if (remainingMs <= DOZE_ALARM_EARLY_TOLERANCE_MS) {
                timerJob?.cancel()
                phaseRepushJob?.cancel()
                onTimerCompleted()
            } else {
                // User extended rest (e.g., +15s) after this alarm was scheduled — re-arm exact end.
                alarmScheduler?.schedule(fixedEndWallClockMs, current.exerciseName)
            }
            return
        }

        // Cold-start Doze wakeup: process died mid-rest and rehydration just observed the expired
        // snapshot within a recent window of its scheduled end timestamp.
        val expired = lastRehydratedExpiredSnapshot
        if (!current.isActive && !current.finishedAlert && expired != null) {
            val elapsedSinceEndMs = nowWall - expired.endWallClockMs
            lastRehydratedExpiredSnapshot = null
            if (elapsedSinceEndMs in -DOZE_ALARM_EARLY_TOLERANCE_MS..DOZE_COLD_START_WINDOW_MS) {
                clearPersistedSnapshot()
                alarmScheduler?.cancel()
                val label = expired.exerciseName.ifBlank { fallbackExerciseName }
                refreshLiveNotification(fromBackgroundAction = true)
                if (!activeWorkoutState.isActive && dispatchSystemEffects && context != null) {
                    RestTimerService.stop(context)
                }
                if (canPostNotifications() && dispatchSystemEffects && context != null) {
                    RestTimerService.postCompletionAlert(
                        context = context,
                        exerciseName = label,
                        showLockscreenDetails = notificationSettings.showLockscreenDetails
                    )
                }
                if (dispatchSystemEffects) {
                    triggerVibration()
                }
            }
        }
    }

    /**
     * Hard reset used after a local/Drive backup restore or mesocycle reset so stale timers,
     * Doze alarms, persisted snapshots, and Fluid Cloud pills never leak across datasets.
     */
    fun resetForRestoreOrMesocycleChange() {
        stateMutationSeq.incrementAndGet()
        lastRehydratedExpiredSnapshot = null
        timerJob?.cancel()
        phaseRepushJob?.cancel()
        autoDismissJob?.cancel()
        testPillJob?.cancel()
        testPhaseRepushJob?.cancel()
        testDiagnosticsJob?.cancel()
        endElapsedRealtimeMs = 0L
        fixedEndWallClockMs = 0L
        pausedRemainingMs = 0L
        testEndElapsedRealtimeMs = 0L
        testPillState = TestLivePillState()
        activeWorkoutState = ActiveWorkoutLiveState()
        userDismissedCurrentNotification = false
        _state.value = RestTimerState()
        _liveSpec.value = null
        alarmScheduler?.cancel()
        clearPersistedSnapshot()
        if (dispatchSystemEffects && context != null) {
            RestTimerService.clearCompletionAlert(context)
            RestTimerService.stop(context)
        }
    }

    fun isTestPillActive(): Boolean = testPillState.isActive

    fun start(
        seconds: Int,
        exerciseName: String,
        exerciseId: Long? = null,
        nextSetLabel: String = "",
        nextSetTargetText: String = "",
        dayTitle: String = "",
        fromBackgroundAction: Boolean = false
    ) {
        if (seconds <= 0) return
        stateMutationSeq.incrementAndGet()
        lastRehydratedExpiredSnapshot = null
        timerJob?.cancel()
        phaseRepushJob?.cancel()
        autoDismissJob?.cancel()
        userDismissedCurrentNotification = false
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()
        val durationMs = seconds * 1_000L
        endElapsedRealtimeMs = nowElapsed + durationMs
        fixedEndWallClockMs = nowWall + durationMs
        pausedRemainingMs = 0L
        _state.value = RestTimerState(
            isActive = true,
            isPaused = false,
            remainingSeconds = seconds,
            totalSeconds = seconds,
            remainingMs = durationMs,
            totalDurationMs = durationMs,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            nextSetLabel = nextSetLabel,
            nextSetTargetText = nextSetTargetText,
            dayTitle = dayTitle,
            finishedAlert = false,
            notificationVersion = _state.value.notificationVersion + 1L
        )
        persistCurrentSnapshot()
        alarmScheduler?.schedule(fixedEndWallClockMs, exerciseName)
        launchTicker()
        schedulePhaseBoundaryRepush()
        if (dispatchSystemEffects && context != null) {
            RestTimerService.clearCompletionAlert(context)
        }
        refreshLiveNotification(fromBackgroundAction = fromBackgroundAction)
        if (activeWorkoutState.isActive && !fromBackgroundAction) {
            scope.launch { reminderScheduler?.onWorkoutActivityAnchor() }
        }
    }

    /**
     * Triggered from the Active Workout pill's `"Start Rest"` quick action.
     * Launches the next exercise's default rest duration safely without triggering a background FGS start.
     * Returns `true` if a rest timer was started.
     */
    fun startRestFromActiveWorkoutPill(
        fromBackgroundAction: Boolean = true,
        fallbackRestSeconds: Int = 90,
        fallbackExerciseName: String = ""
    ): Boolean {
        val workout = activeWorkoutState
        val restSeconds = if (workout.isActive) {
            workout.nextExerciseDefaultRestSeconds.coerceIn(15, 600)
        } else {
            fallbackRestSeconds.coerceIn(15, 600)
        }
        val exerciseLabel = if (workout.isActive) {
            workout.nextExerciseName.orEmpty().ifBlank { workout.dayTitle }
        } else {
            fallbackExerciseName.ifBlank { "Rest" }
        }
        val nextSet = if (workout.isActive) workout.nextExerciseSetSummary.orEmpty() else ""
        val targetText = if (nextSet.isNotBlank()) "Next: $nextSet" else "Next set ready at 0:00"
        start(
            seconds = restSeconds,
            exerciseName = exerciseLabel,
            exerciseId = if (workout.isActive) workout.nextExerciseId else null,
            nextSetLabel = nextSet,
            nextSetTargetText = targetText,
            dayTitle = if (workout.isActive) workout.dayTitle else fallbackExerciseName,
            fromBackgroundAction = fromBackgroundAction
        )
        return true
    }

    fun adjust(deltaSeconds: Int, fromBackgroundAction: Boolean = false) {
        // Safeguard: when Test Live Pill is active, route -15s/+15s directly to the test pill
        // without touching any real rest timer!
        if (testPillState.isActive) {
            adjustTestLivePill(deltaSeconds, fromBackgroundAction = fromBackgroundAction)
            return
        }

        val current = _state.value
        if (!current.isActive) return
        // Avoid re-triggering completion alert/vibration if user taps -15s during 6s finished window
        if (current.finishedAlert && deltaSeconds <= 0) return
        stateMutationSeq.incrementAndGet()
        lastRehydratedExpiredSnapshot = null
        autoDismissJob?.cancel()
        userDismissedCurrentNotification = false

        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()
        val deltaMs = deltaSeconds * 1_000L

        if (current.isPaused) {
            pausedRemainingMs = (pausedRemainingMs + deltaMs).coerceAtLeast(0L)
            val updatedRemainingSec = RestTimerClockMath.remainingSecondsFromEnd(pausedRemainingMs, 0L)
            val expandedTotalMs = maxOf(current.totalDurationMs, pausedRemainingMs)
            val expandedTotalSec = maxOf(current.totalSeconds, updatedRemainingSec)
            _state.update {
                it.copy(
                    remainingSeconds = updatedRemainingSec,
                    totalSeconds = expandedTotalSec,
                    remainingMs = pausedRemainingMs,
                    totalDurationMs = expandedTotalMs,
                    finishedAlert = false,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            if (updatedRemainingSec == 0) {
                onTimerCompleted()
            } else {
                persistCurrentSnapshot()
                alarmScheduler?.cancel()
                refreshLiveNotification(fromBackgroundAction = fromBackgroundAction)
            }
        } else {
            val baseEnd = maxOf(nowElapsed, endElapsedRealtimeMs)
            endElapsedRealtimeMs = maxOf(nowElapsed, baseEnd + deltaMs)
            val remainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
            fixedEndWallClockMs = nowWall + remainingMs
            val updatedRemainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, nowElapsed)
            val expandedTotalMs = maxOf(current.totalDurationMs, remainingMs)
            val expandedTotalSec = maxOf(current.totalSeconds, updatedRemainingSec)
            _state.update {
                it.copy(
                    remainingSeconds = updatedRemainingSec,
                    totalSeconds = expandedTotalSec,
                    remainingMs = remainingMs,
                    totalDurationMs = expandedTotalMs,
                    finishedAlert = false,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            if (updatedRemainingSec == 0) {
                timerJob?.cancel()
                phaseRepushJob?.cancel()
                onTimerCompleted()
            } else {
                persistCurrentSnapshot()
                alarmScheduler?.schedule(fixedEndWallClockMs, current.exerciseName)
                if (timerJob?.isActive != true) {
                    launchTicker()
                }
                schedulePhaseBoundaryRepush()
                if (dispatchSystemEffects && context != null) {
                    RestTimerService.clearCompletionAlert(context)
                }
                refreshLiveNotification(fromBackgroundAction = fromBackgroundAction)
            }
        }
    }

    fun togglePause() {
        val current = _state.value
        if (!current.isActive) return
        stateMutationSeq.incrementAndGet()
        lastRehydratedExpiredSnapshot = null
        autoDismissJob?.cancel()
        userDismissedCurrentNotification = false
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()

        if (!current.isPaused) {
            pausedRemainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
            timerJob?.cancel()
            phaseRepushJob?.cancel()
            alarmScheduler?.cancel()
            val remainingSec = RestTimerClockMath.remainingSecondsFromEnd(pausedRemainingMs, 0L)
            _state.update {
                it.copy(
                    isPaused = true,
                    remainingSeconds = remainingSec,
                    remainingMs = pausedRemainingMs,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            persistCurrentSnapshot()
            refreshLiveNotification()
        } else {
            if (pausedRemainingMs <= 0L) {
                onTimerCompleted()
                return
            }
            endElapsedRealtimeMs = nowElapsed + pausedRemainingMs
            fixedEndWallClockMs = nowWall + pausedRemainingMs
            val remainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, nowElapsed)
            _state.update {
                it.copy(
                    isPaused = false,
                    remainingSeconds = remainingSec,
                    remainingMs = pausedRemainingMs,
                    finishedAlert = false,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            persistCurrentSnapshot()
            alarmScheduler?.schedule(fixedEndWallClockMs, current.exerciseName)
            launchTicker()
            schedulePhaseBoundaryRepush()
            refreshLiveNotification()
        }
    }

    fun syncWithClock() {
        val current = _state.value
        if (!current.isActive || current.isPaused) return
        val nowElapsed = elapsedRealtimeProvider()
        val remainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
        val remainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, nowElapsed)
        if (remainingSec != current.remainingSeconds || remainingMs != current.remainingMs) {
            _state.update { it.copy(remainingSeconds = remainingSec, remainingMs = remainingMs) }
        }
        if (remainingSec == 0 && !current.finishedAlert) {
            timerJob?.cancel()
            phaseRepushJob?.cancel()
            onTimerCompleted()
        } else if (remainingSec > 0) {
            schedulePhaseBoundaryRepush()
            refreshLiveNotification()
        }
    }

    /**
     * Immediately re-syncs the ProgressStyle bar when the user wakes the screen (`ACTION_SCREEN_ON`)
     * after pocket sleep, keeping the drained bar locked to the chronometer without burning pocket battery.
     */
    fun onScreenTurnedOn() {
        val nowElapsed = elapsedRealtimeProvider()
        if (testPillState.isActive) {
            val remMs = (testEndElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
            if (remMs <= 0L) {
                cancelTestLivePill(fromBackgroundAction = true)
            } else {
                testPillState = testPillState.copy(remainingMs = remMs)
                scheduleTestPhaseBoundaryRepush()
                refreshLiveNotification(fromBackgroundAction = true)
            }
            return
        }
        val current = _state.value
        if (!current.isActive || current.isPaused) return
        val remainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
        val remainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, nowElapsed)
        if (remainingSec != current.remainingSeconds || remainingMs != current.remainingMs) {
            _state.update { it.copy(remainingSeconds = remainingSec, remainingMs = remainingMs) }
        }
        if (remainingSec == 0 && !current.finishedAlert) {
            timerJob?.cancel()
            phaseRepushJob?.cancel()
            onTimerCompleted()
        } else if (remainingSec > 0) {
            schedulePhaseBoundaryRepush()
            refreshLiveNotification(fromBackgroundAction = true)
        }
    }

    fun syncActiveWorkoutSession(
        state: ActiveWorkoutLiveState,
        resetUserDismissal: Boolean = false
    ) {
        // Guard: previewing another day in Today/Plan must NOT kill an active session running on a different day
        if (!state.isActive &&
            activeWorkoutState.isActive &&
            state.dayOfWeek in 1..7 &&
            state.dayOfWeek != activeWorkoutState.dayOfWeek
        ) {
            return
        }
        val becameActive = state.isActive && !activeWorkoutState.isActive
        val restarted = state.isActive && state.startedAtEpochMs != activeWorkoutState.startedAtEpochMs
        val loggedNewSet = state.isActive &&
            activeWorkoutState.isActive &&
            state.completedWorkingSets > activeWorkoutState.completedWorkingSets
        if (resetUserDismissal || becameActive || restarted || loggedNewSet) {
            userDismissedCurrentNotification = false
        }
        if (state == activeWorkoutState && !resetUserDismissal) return
        activeWorkoutState = state
        refreshLiveNotification()
    }

    fun clearActiveWorkoutSession() {
        activeWorkoutState = ActiveWorkoutLiveState()
        userDismissedCurrentNotification = false
        refreshLiveNotification()
    }

    fun onUserDismissedNotification() {
        if (testPillState.isActive) {
            cancelTestLivePill(fromBackgroundAction = true)
            return
        }
        cancelScheduledPhaseRepushes()
        userDismissedCurrentNotification = true
        _liveSpec.value = null
        if (dispatchSystemEffects && context != null && !RestTimerService.isServiceRunning) {
            RestTimerService.clearNotificationOnly(context)
        }
    }

    fun onSkipActionFromNotification(fromBackgroundAction: Boolean = false) {
        if (testPillState.isActive) {
            cancelTestLivePill(fromBackgroundAction = fromBackgroundAction)
        } else if (_state.value.isActive) {
            dismiss(fromBackgroundAction = fromBackgroundAction)
        } else {
            onUserDismissedNotification()
        }
    }

    fun onNotificationPermissionGranted() {
        userDismissedCurrentNotification = false
        refreshLiveNotification()
    }

    fun cancelScheduledPhaseRepushes() {
        phaseRepushJob?.cancel()
        phaseRepushJob = null
        testPhaseRepushJob?.cancel()
        testPhaseRepushJob = null
    }

    fun dismiss(fromBackgroundAction: Boolean = false) {
        stateMutationSeq.incrementAndGet()
        lastRehydratedExpiredSnapshot = null
        timerJob?.cancel()
        phaseRepushJob?.cancel()
        autoDismissJob?.cancel()
        endElapsedRealtimeMs = 0L
        fixedEndWallClockMs = 0L
        pausedRemainingMs = 0L
        _state.value = RestTimerState()
        alarmScheduler?.cancel()
        clearPersistedSnapshot()
        if (dispatchSystemEffects && context != null) {
            RestTimerService.clearCompletionAlert(context)
        }
        refreshLiveNotification(fromBackgroundAction = fromBackgroundAction)
    }

    fun triggerTestLivePill(durationSeconds: Int = 15) {
        if (!canPostNotifications()) {
            _testPillFeedback.value = "Notifications are blocked — tap Notifications above to enable."
            return
        }
        testPillJob?.cancel()
        testPhaseRepushJob?.cancel()
        testDiagnosticsJob?.cancel()
        val safeDuration = durationSeconds.coerceIn(5, 60)
        val durationMs = safeDuration * 1_000L
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()
        testEndElapsedRealtimeMs = nowElapsed + durationMs
        testPillState = TestLivePillState(
            isActive = true,
            fixedEndWallClockMs = nowWall + durationMs,
            remainingMs = durationMs,
            totalDurationMs = durationMs
        )
        refreshLiveNotification(isTestPillPost = true)
        launchTestPillCompletionTimer()
        scheduleTestPhaseBoundaryRepush()
    }

    private fun adjustTestLivePill(
        deltaSeconds: Int,
        fromBackgroundAction: Boolean = false
    ) {
        if (!testPillState.isActive) return
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()
        val deltaMs = deltaSeconds * 1_000L
        val newEndElapsed = maxOf(nowElapsed, testEndElapsedRealtimeMs + deltaMs)
        val newRemainingMs = (newEndElapsed - nowElapsed).coerceAtLeast(0L)
        if (newRemainingMs <= 0L) {
            cancelTestLivePill(fromBackgroundAction = fromBackgroundAction)
            return
        }
        testEndElapsedRealtimeMs = newEndElapsed
        val newTotalMs = maxOf(testPillState.totalDurationMs, newRemainingMs)
        testPillState = testPillState.copy(
            fixedEndWallClockMs = nowWall + newRemainingMs,
            remainingMs = newRemainingMs,
            totalDurationMs = newTotalMs
        )
        refreshLiveNotification(fromBackgroundAction = fromBackgroundAction)
        launchTestPillCompletionTimer()
        scheduleTestPhaseBoundaryRepush()
    }

    /**
     * Waits once for the exact test-pill completion time without polling.
     */
    private fun launchTestPillCompletionTimer() {
        testPillJob?.cancel()
        testPillJob = scope.launch {
            while (testPillState.isActive) {
                val remMs = (testEndElapsedRealtimeMs - elapsedRealtimeProvider()).coerceAtLeast(0L)
                if (remMs <= 0L) {
                    cancelTestLivePill(fromBackgroundAction = true)
                    break
                }
                delay(remMs + PHASE_BOUNDARY_CUSHION_MS)
            }
        }
    }

    /**
     * Silently updates the expanded Fluid Cloud `ProgressStyle` bar during the Test Live Pill
     * (`1s` cadence for `<= 60s` + exact `50%` / `20%` phase boundary snaps) while keeping
     * `fixedEndWallClockMs` pinned so the native chronometer never stutters.
     */
    private fun scheduleTestPhaseBoundaryRepush() {
        testPhaseRepushJob?.cancel()
        if (!testPillState.isActive || !isScreenInteractive()) return
        testPhaseRepushJob = scope.launch {
            while (testPillState.isActive && isScreenInteractive()) {
                val nowElapsed = elapsedRealtimeProvider()
                val remMs = (testEndElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
                if (remMs <= 0L) break
                val nextDelayMs = RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(
                    remainingMs = remMs,
                    totalDurationMs = testPillState.totalDurationMs,
                    isPaused = false
                ) ?: break
                delay(nextDelayMs + PHASE_BOUNDARY_CUSHION_MS)
                if (!testPillState.isActive || !isScreenInteractive()) break
                val afterRemMs = (testEndElapsedRealtimeMs - elapsedRealtimeProvider()).coerceAtLeast(0L)
                if (afterRemMs <= 0L) break
                testPillState = testPillState.copy(remainingMs = afterRemMs)
                refreshLiveNotification(fromBackgroundAction = true)
            }
        }
    }

    fun cancelTestLivePill(fromBackgroundAction: Boolean = false) {
        testPillJob?.cancel()
        testPillJob = null
        testPhaseRepushJob?.cancel()
        testPhaseRepushJob = null
        testEndElapsedRealtimeMs = 0L
        if (testPillState.isActive) {
            testPillState = TestLivePillState()
            refreshLiveNotification(fromBackgroundAction = fromBackgroundAction)
        }
    }

    fun clearTestPillFeedback() {
        _testPillFeedback.value = null
    }

    /**
     * Delays ~250ms after posting the Test Live Pill so SystemUI has time to apply
     * `Notification.FLAG_PROMOTED_ONGOING`, then publishes full real-time diagnostics to Settings.
     */
    fun scheduleTestPillDiagnostics(postedNotification: Notification?) {
        val appContext = context ?: return
        testDiagnosticsJob?.cancel()
        testDiagnosticsJob = scope.launch {
            delay(250L)
            val diag = LiveNotificationPermissionHelper.collectDiagnostics(
                context = appContext,
                postedNotification = postedNotification,
                notificationId = RestTimerService.NOTIFICATION_ID
            )
            if (!diag.isAndroid16OrAbove) {
                _testPillFeedback.value = "Sent (Standard Ongoing · API < 36) — check status bar & lockscreen"
                return@launch
            }
            val promotableStr = when (diag.hasPromotableCharacteristics) {
                true -> "yes"
                false -> "no"
                null -> "n/a"
            }
            val permStr = if (diag.canPostPromotedNotifications) "on" else "off"
            val flagStr = when (diag.activeFlagPromotedOngoing) {
                true -> "yes"
                false -> "no"
                null -> "n/a"
            }
            val headline = when {
                diag.activeFlagPromotedOngoing == true -> "Promoted active"
                diag.hasPromotableCharacteristics == true && diag.canPostPromotedNotifications ->
                    "Promotable & ready"
                diag.hasPromotableCharacteristics == true && !diag.canPostPromotedNotifications ->
                    "Enable Live Pill in System Settings"
                diag.hasPromotableCharacteristics == false ->
                    "Not promotable"
                else -> "Test pill posted"
            }
            _testPillFeedback.value =
                "$headline · promotable=$promotableStr · perm=$permStr · FLAG_PROMOTED_ONGOING=$flagStr"
        }
    }

    fun isScreenInteractive(): Boolean = screenInteractiveProvider?.invoke() ?: runCatching {
        val pm = context?.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isInteractive ?: true
    }.getOrDefault(true)

    fun canPostNotifications(): Boolean = notificationPermissionProvider?.invoke()
        ?: (context?.let { LiveNotificationPermissionHelper.canPostNotifications(it) } ?: false)

    fun currentLiveSpec(): LiveNotificationSpec? = LiveNotificationContentCalculator.compute(
        settings = notificationSettings,
        restTimer = _state.value,
        restEndWallClockMs = fixedEndWallClockMs,
        activeWorkout = activeWorkoutState,
        testPill = testPillState,
        userDismissedCurrent = userDismissedCurrentNotification
    )

    private fun refreshLiveNotification(
        isTestPillPost: Boolean = false,
        fromBackgroundAction: Boolean = false
    ) {
        val spec = currentLiveSpec()
        _liveSpec.value = spec
        if (!dispatchSystemEffects || context == null) return
        if (spec == null) {
            // When RestTimerService is active, its `liveSpec` collector cleanly calls
            // `stopForeground(STOP_FOREGROUND_REMOVE)` + `stopSelf()`. If not running, just cancel.
            if (!RestTimerService.isServiceRunning) {
                RestTimerService.clearNotificationOnly(context)
            }
            return
        }
        if (!canPostNotifications()) {
            if (!RestTimerService.isServiceRunning) {
                RestTimerService.clearNotificationOnly(context)
            } else if (!fromBackgroundAction) {
                RestTimerService.stop(context)
            }
            return
        }

        // If the foreground service is already running, its in-process `liveSpec` collector updates
        // the notification with ZERO `startForegroundService()` IPC!
        if (RestTimerService.isServiceRunning && !isTestPillPost) {
            return
        }

        if (fromBackgroundAction) {
            // Background BroadcastReceiver or ticker updates must NEVER call startForegroundService()
            RestTimerService.notifyDirectIfPermitted(context, spec)
        } else {
            val directFallbackNotif = RestTimerService.startOrUpdate(
                context = context,
                spec = spec,
                reportTestDiagnostics = isTestPillPost
            )
            if (isTestPillPost && directFallbackNotif != null) {
                scheduleTestPillDiagnostics(directFallbackNotif)
            }
        }
    }

    /**
     * Lightweight rest-only `ProgressStyle` bar tick loop (strictly while an unpaused rest
     * countdown is active AND the screen is interactive — zero pocket wakeups / Binder IPC when
     * the display is off; snaps & resumes immediately in [onScreenTurnedOn]):
     * - Short rests (`<= 60s`): silent repost every `1s` + exact `50%` / `20%` phase snaps
     * - Standard rests (`> 60s`): silent repost every `2s` + exact `30s` / `10s` phase snaps
     * Keeps `fixedEndWallClockMs` pinned so native chronometer ticking never stutters.
     * Cancelled cleanly on pause, skip, completion, dismiss, or `RestTimerService.onDestroy()`.
     */
    private fun schedulePhaseBoundaryRepush() {
        phaseRepushJob?.cancel()
        val current = _state.value
        if (!current.isActive || current.isPaused || current.finishedAlert || !isScreenInteractive()) return
        phaseRepushJob = scope.launch {
            while (isScreenInteractive()) {
                val snapshot = _state.value
                if (!snapshot.isActive || snapshot.isPaused || snapshot.finishedAlert) break
                val nowElapsed = elapsedRealtimeProvider()
                val remainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
                if (remainingMs <= 0L) break
                val totalMs = snapshot.totalDurationMs.coerceAtLeast(remainingMs)
                val nextDelayMs = RestTimerPhaseCalculator.nextProgressBarRepushDelayMs(
                    remainingMs = remainingMs,
                    totalDurationMs = totalMs,
                    isPaused = false
                ) ?: break
                delay(nextDelayMs + PHASE_BOUNDARY_CUSHION_MS)
                if (!isScreenInteractive()) break
                val after = _state.value
                if (!after.isActive || after.isPaused || after.finishedAlert) break
                val afterNow = elapsedRealtimeProvider()
                val afterRemainingMs = (endElapsedRealtimeMs - afterNow).coerceAtLeast(0L)
                if (afterRemainingMs <= 0L) break
                val afterRemainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, afterNow)
                _state.update {
                    it.copy(
                        remainingSeconds = afterRemainingSec,
                        remainingMs = afterRemainingMs
                    )
                }
                refreshLiveNotification(fromBackgroundAction = true)
            }
        }
    }

    private fun launchTicker() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_state.value.isActive && !_state.value.isPaused) {
                val nowElapsed = elapsedRealtimeProvider()
                val remainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
                val remainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, nowElapsed)
                val prevSec = _state.value.remainingSeconds
                if (remainingSec != prevSec) {
                    // Updates in-app IrisRestTimerPill UI smoothly; Fluid Cloud notification relies
                    // on native Chronometer + exact phase-boundary repushes (zero periodic polling).
                    _state.update { it.copy(remainingSeconds = remainingSec, remainingMs = remainingMs) }
                }
                if (remainingSec <= 0) {
                    onTimerCompleted()
                    break
                }
                val nextTickDelay = minOf(250L, remainingMs).coerceAtLeast(50L)
                delay(nextTickDelay)
            }
        }
    }

    private fun onTimerCompleted() {
        val exerciseName = _state.value.exerciseName
        stateMutationSeq.incrementAndGet()
        lastRehydratedExpiredSnapshot = null
        phaseRepushJob?.cancel()
        alarmScheduler?.cancel()
        clearPersistedSnapshot()
        _state.update {
            it.copy(
                isPaused = false,
                remainingSeconds = 0,
                remainingMs = 0L,
                finishedAlert = true
            )
        }
        // Seamless transition: if an active workout session is live, morph back to Active Workout Live Pill;
        // otherwise tear down the foreground service cleanly.
        refreshLiveNotification(fromBackgroundAction = true)
        if (activeWorkoutState.isActive) {
            scope.launch { reminderScheduler?.onWorkoutActivityAnchor() }
        }
        if (canPostNotifications() && dispatchSystemEffects && context != null) {
            RestTimerService.postCompletionAlert(
                context = context,
                exerciseName = exerciseName,
                showLockscreenDetails = notificationSettings.showLockscreenDetails
            )
        }
        if (dispatchSystemEffects) {
            triggerVibration()
        }
        autoDismissJob?.cancel()
        autoDismissJob = scope.launch {
            delay(6_000L)
            val current = _state.value
            if (current.isActive && (current.finishedAlert || current.remainingSeconds == 0)) {
                dismiss(fromBackgroundAction = true)
            }
        }
    }

    private fun persistCurrentSnapshot() {
        val persistence = restTimerPersistence ?: return
        val current = _state.value
        if (!current.isActive || current.finishedAlert) {
            clearPersistedSnapshot()
            return
        }
        val snapshot = RestTimerSnapshot(
            isActive = true,
            isPaused = current.isPaused,
            endWallClockMs = if (current.isPaused) 0L else fixedEndWallClockMs,
            pausedRemainingMs = if (current.isPaused) pausedRemainingMs else 0L,
            totalDurationMs = current.totalDurationMs,
            exerciseId = current.exerciseId,
            exerciseName = current.exerciseName,
            nextSetLabel = current.nextSetLabel,
            nextSetTargetText = current.nextSetTargetText,
            dayTitle = current.dayTitle
        )
        val seq = persistenceWriteSeq.incrementAndGet()
        persistenceJob?.cancel()
        persistenceJob = scope.launch {
            if (persistenceWriteSeq.get() != seq) return@launch
            runCatching { persistence.saveSnapshot(snapshot) }
        }
    }

    private fun clearPersistedSnapshot() {
        val persistence = restTimerPersistence ?: return
        val seq = persistenceWriteSeq.incrementAndGet()
        persistenceJob?.cancel()
        persistenceJob = scope.launch {
            if (persistenceWriteSeq.get() != seq) return@launch
            runCatching { persistence.clearSnapshot() }
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration() {
        val appContext = context ?: return
        runCatching {
            val vibrator: Vibrator = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }) ?: return
            if (!vibrator.hasVibrator()) return
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 220), -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                vibrator.vibrate(effect)
            }
        }
    }

    companion object {
        // Small scheduling cushion so phase-boundary wakeups land strictly inside the new phase.
        private const val PHASE_BOUNDARY_CUSHION_MS = 25L
        private const val DOZE_ALARM_EARLY_TOLERANCE_MS = 2_000L
        private const val DOZE_COLD_START_WINDOW_MS = 60_000L
    }
}
