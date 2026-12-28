package com.martin.fitness.ui.timer

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.LiveNotificationContentCalculator
import com.martin.fitness.ui.notifications.LiveNotificationPermissionHelper
import com.martin.fitness.ui.notifications.LiveNotificationSpec
import com.martin.fitness.ui.notifications.NotificationPreferences
import com.martin.fitness.ui.notifications.NotificationSettings
import com.martin.fitness.ui.notifications.TestLivePillState
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class RestTimerState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val remainingMs: Long = 0L,
    val totalDurationMs: Long = 0L,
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
    private val context: Context,
    private val notificationPreferences: NotificationPreferences? = null,
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler? = null,
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val wallClockProvider: () -> Long = { System.currentTimeMillis() }
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var autoDismissJob: Job? = null
    private var testPillJob: Job? = null

    private var endElapsedRealtimeMs: Long = 0L
    // Fixed wall-clock end timestamp set ONLY on start/resume/-15s/+15s so periodic 1s progress bar
    // updates NEVER jitter or stutter Android's native chronometer.
    private var fixedEndWallClockMs: Long = 0L
    private var pausedRemainingMs: Long = 0L

    private var testEndElapsedRealtimeMs: Long = 0L
    private var lastRestPhaseColor: Int = 0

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

    init {
        if (notificationPreferences != null) {
            scope.launch {
                notificationPreferences.notificationSettingsFlow.collect { updated ->
                    notificationSettings = updated
                    refreshLiveNotification()
                }
            }
        }
    }

    fun start(
        seconds: Int,
        exerciseName: String,
        nextSetLabel: String = "",
        nextSetTargetText: String = "",
        dayTitle: String = ""
    ) {
        if (seconds <= 0) return
        timerJob?.cancel()
        autoDismissJob?.cancel()
        userDismissedCurrentNotification = false
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()
        val durationMs = seconds * 1_000L
        endElapsedRealtimeMs = nowElapsed + durationMs
        fixedEndWallClockMs = nowWall + durationMs
        pausedRemainingMs = 0L
        lastRestPhaseColor = LiveNotificationContentCalculator.resolveRestPhaseColor(
            remainingMs = durationMs,
            totalDurationMs = durationMs,
            isPaused = false
        )
        _state.value = RestTimerState(
            isActive = true,
            isPaused = false,
            remainingSeconds = seconds,
            totalSeconds = seconds,
            remainingMs = durationMs,
            totalDurationMs = durationMs,
            exerciseName = exerciseName,
            nextSetLabel = nextSetLabel,
            nextSetTargetText = nextSetTargetText,
            dayTitle = dayTitle,
            finishedAlert = false,
            notificationVersion = _state.value.notificationVersion + 1L
        )
        launchTicker()
        RestTimerService.clearCompletionAlert(context)
        refreshLiveNotification()
        if (activeWorkoutState.isActive) {
            scope.launch { reminderScheduler?.onWorkoutActivityAnchor() }
        }
    }

    fun adjust(deltaSeconds: Int) {
        // Safeguard: when Test Live Pill is active, route -15s/+15s directly to the test pill
        // without touching any real rest timer!
        if (testPillState.isActive) {
            adjustTestLivePill(deltaSeconds)
            return
        }

        val current = _state.value
        if (!current.isActive) return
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
                refreshLiveNotification()
            }
        } else {
            val baseEnd = maxOf(nowElapsed, endElapsedRealtimeMs)
            endElapsedRealtimeMs = maxOf(nowElapsed, baseEnd + deltaMs)
            val remainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
            fixedEndWallClockMs = nowWall + remainingMs
            val updatedRemainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, nowElapsed)
            val expandedTotalMs = maxOf(current.totalDurationMs, remainingMs)
            val expandedTotalSec = maxOf(current.totalSeconds, updatedRemainingSec)
            lastRestPhaseColor = LiveNotificationContentCalculator.resolveRestPhaseColor(
                remainingMs = remainingMs,
                totalDurationMs = expandedTotalMs,
                isPaused = false
            )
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
                onTimerCompleted()
            } else {
                if (timerJob?.isActive != true) {
                    launchTicker()
                }
                RestTimerService.clearCompletionAlert(context)
                refreshLiveNotification()
            }
        }
    }

    fun togglePause() {
        val current = _state.value
        if (!current.isActive) return
        autoDismissJob?.cancel()
        userDismissedCurrentNotification = false
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()

        if (!current.isPaused) {
            pausedRemainingMs = (endElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
            timerJob?.cancel()
            val remainingSec = RestTimerClockMath.remainingSecondsFromEnd(pausedRemainingMs, 0L)
            _state.update {
                it.copy(
                    isPaused = true,
                    remainingSeconds = remainingSec,
                    remainingMs = pausedRemainingMs,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            refreshLiveNotification()
        } else {
            if (pausedRemainingMs <= 0L) {
                onTimerCompleted()
                return
            }
            endElapsedRealtimeMs = nowElapsed + pausedRemainingMs
            fixedEndWallClockMs = nowWall + pausedRemainingMs
            val remainingSec = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, nowElapsed)
            lastRestPhaseColor = LiveNotificationContentCalculator.resolveRestPhaseColor(
                remainingMs = pausedRemainingMs,
                totalDurationMs = current.totalDurationMs.coerceAtLeast(pausedRemainingMs),
                isPaused = false
            )
            _state.update {
                it.copy(
                    isPaused = false,
                    remainingSeconds = remainingSec,
                    remainingMs = pausedRemainingMs,
                    finishedAlert = false,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            launchTicker()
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
            onTimerCompleted()
        } else if (remainingSec > 0) {
            refreshLiveNotification()
        }
    }

    /**
     * Immediately re-syncs the ProgressStyle bar when the user wakes the screen (`ACTION_SCREEN_ON`)
     * after pocket sleep, keeping the drained bar locked to the chronometer without burning pocket battery.
     */
    fun onScreenTurnedOn() {
        if (testPillState.isActive) {
            val nowElapsed = elapsedRealtimeProvider()
            val remMs = (testEndElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
            if (remMs <= 0L) {
                cancelTestLivePill()
            } else {
                testPillState = testPillState.copy(remainingMs = remMs)
                refreshLiveNotification()
            }
            return
        }
        syncWithClock()
    }

    fun syncActiveWorkoutSession(
        state: ActiveWorkoutLiveState,
        resetUserDismissal: Boolean = false
    ) {
        val becameActive = state.isActive && !activeWorkoutState.isActive
        val restarted = state.isActive && state.startedAtEpochMs != activeWorkoutState.startedAtEpochMs
        if (resetUserDismissal || becameActive || restarted) {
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
            cancelTestLivePill()
            return
        }
        userDismissedCurrentNotification = true
        _liveSpec.value = null
        RestTimerService.stop(context)
    }

    fun onSkipActionFromNotification() {
        if (testPillState.isActive) {
            cancelTestLivePill()
        } else if (_state.value.isActive) {
            dismiss()
        } else {
            onUserDismissedNotification()
        }
    }

    fun onNotificationPermissionGranted() {
        userDismissedCurrentNotification = false
        refreshLiveNotification()
    }

    fun dismiss() {
        timerJob?.cancel()
        autoDismissJob?.cancel()
        endElapsedRealtimeMs = 0L
        fixedEndWallClockMs = 0L
        pausedRemainingMs = 0L
        lastRestPhaseColor = 0
        _state.value = RestTimerState()
        RestTimerService.clearCompletionAlert(context)
        refreshLiveNotification()
    }

    fun triggerTestLivePill(durationSeconds: Int = 15) {
        if (!canPostNotifications()) {
            _testPillFeedback.value = "Notifications are blocked — tap Notifications above to enable."
            return
        }
        testPillJob?.cancel()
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
        launchTestPillTicker()
    }

    private fun adjustTestLivePill(deltaSeconds: Int) {
        if (!testPillState.isActive) return
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()
        val deltaMs = deltaSeconds * 1_000L
        val newEndElapsed = maxOf(nowElapsed, testEndElapsedRealtimeMs + deltaMs)
        val newRemainingMs = (newEndElapsed - nowElapsed).coerceAtLeast(0L)
        if (newRemainingMs <= 0L) {
            cancelTestLivePill()
            return
        }
        testEndElapsedRealtimeMs = newEndElapsed
        val newTotalMs = maxOf(testPillState.totalDurationMs, newRemainingMs)
        testPillState = testPillState.copy(
            fixedEndWallClockMs = nowWall + newRemainingMs,
            remainingMs = newRemainingMs,
            totalDurationMs = newTotalMs
        )
        refreshLiveNotification()
        if (testPillJob?.isActive != true) {
            launchTestPillTicker()
        }
    }

    private fun launchTestPillTicker() {
        testPillJob?.cancel()
        testPillJob = scope.launch {
            var lastSec = ((testPillState.remainingMs + 999L) / 1_000L).toInt()
            var lastColor = LiveNotificationContentCalculator.resolveRestPhaseColor(
                remainingMs = testPillState.remainingMs,
                totalDurationMs = testPillState.totalDurationMs,
                isPaused = false
            )
            while (testPillState.isActive) {
                val nowElapsed = elapsedRealtimeProvider()
                val remMs = (testEndElapsedRealtimeMs - nowElapsed).coerceAtLeast(0L)
                if (remMs <= 0L) {
                    cancelTestLivePill()
                    break
                }
                val remSec = ((remMs + 999L) / 1_000L).toInt()
                if (remSec != lastSec) {
                    lastSec = remSec
                    testPillState = testPillState.copy(remainingMs = remMs)
                    val newColor = LiveNotificationContentCalculator.resolveRestPhaseColor(
                        remainingMs = remMs,
                        totalDurationMs = testPillState.totalDurationMs,
                        isPaused = false
                    )
                    val colorCrossed = newColor != lastColor
                    lastColor = newColor
                    if (isScreenInteractive() || colorCrossed) {
                        refreshLiveNotification()
                    }
                }
                delay(200L)
            }
        }
    }

    fun cancelTestLivePill() {
        testPillJob?.cancel()
        testPillJob = null
        testEndElapsedRealtimeMs = 0L
        if (testPillState.isActive) {
            testPillState = TestLivePillState()
            refreshLiveNotification()
        }
    }

    fun clearTestPillFeedback() {
        _testPillFeedback.value = null
    }

    fun reportTestPillDiagnostics(hasPromotableCharacteristics: Boolean?) {
        if (!LiveNotificationPermissionHelper.isAndroid16OrAbove()) {
            _testPillFeedback.value = "Sent (Standard Ongoing) — check status bar & lockscreen"
            return
        }
        val canPromote = LiveNotificationPermissionHelper.canPostPromotedNotifications(context)
        _testPillFeedback.value = when {
            hasPromotableCharacteristics == true && canPromote ->
                "Sent (Promoted Ready) — lock screen or check status bar"
            hasPromotableCharacteristics == true && !canPromote ->
                "Sent (Promotable — enable Live Pill in System Settings)"
            hasPromotableCharacteristics == false ->
                "Sent (Not promotable — check notification style)"
            canPromote ->
                "Sent (Promoted Ready) — lock screen or check status bar"
            else ->
                "Sent — enable Live Pill in System Settings to promote"
        }
    }

    fun isScreenInteractive(): Boolean = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isInteractive ?: true
    }.getOrDefault(true)

    fun canPostNotifications(): Boolean = LiveNotificationPermissionHelper.canPostNotifications(context)

    fun currentLiveSpec(): LiveNotificationSpec? = LiveNotificationContentCalculator.compute(
        settings = notificationSettings,
        restTimer = _state.value,
        restEndWallClockMs = fixedEndWallClockMs,
        activeWorkout = activeWorkoutState,
        testPill = testPillState,
        userDismissedCurrent = userDismissedCurrentNotification
    )

    private fun refreshLiveNotification(isTestPillPost: Boolean = false) {
        val spec = currentLiveSpec()
        _liveSpec.value = spec
        if (spec == null) {
            RestTimerService.stop(context)
            return
        }
        if (canPostNotifications()) {
            RestTimerService.startOrUpdate(context, reportTestDiagnostics = isTestPillPost)
        } else {
            RestTimerService.stop(context)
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
                    val totalMs = _state.value.totalDurationMs.coerceAtLeast(remainingMs)
                    _state.update { it.copy(remainingSeconds = remainingSec, remainingMs = remainingMs) }
                    if (remainingSec > 0) {
                        val newPhaseColor = LiveNotificationContentCalculator.resolveRestPhaseColor(
                            remainingMs = remainingMs,
                            totalDurationMs = totalMs,
                            isPaused = false
                        )
                        val colorCrossed = newPhaseColor != lastRestPhaseColor
                        lastRestPhaseColor = newPhaseColor
                        // Smooth 1-second ProgressStyle drain while screen is awake (or on color threshold crossing);
                        // pause periodic posts while screen is asleep and re-sync on ACTION_SCREEN_ON.
                        if (isScreenInteractive() || colorCrossed) {
                            refreshLiveNotification()
                        }
                    }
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
        lastRestPhaseColor = 0
        _state.update {
            it.copy(
                isPaused = false,
                remainingSeconds = 0,
                remainingMs = 0L,
                finishedAlert = true
            )
        }
        // Seamless transition: if an active workout session is live, fall back to Active Workout Live Pill;
        // otherwise tear down the ongoing live pill completely.
        refreshLiveNotification()
        if (activeWorkoutState.isActive) {
            scope.launch { reminderScheduler?.onWorkoutActivityAnchor() }
        }
        if (canPostNotifications()) {
            RestTimerService.postCompletionAlert(context, exerciseName)
        }
        triggerVibration()
        autoDismissJob?.cancel()
        autoDismissJob = scope.launch {
            delay(6_000L)
            val current = _state.value
            if (current.isActive && (current.finishedAlert || current.remainingSeconds == 0)) {
                dismiss()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration() {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 220), -1)
            )
        }
    }
}
