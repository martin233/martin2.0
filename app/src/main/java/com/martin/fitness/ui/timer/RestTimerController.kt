package com.martin.fitness.ui.timer

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.LiveNotificationContentCalculator
import com.martin.fitness.ui.notifications.LiveNotificationPermissionHelper
import com.martin.fitness.ui.notifications.LiveNotificationSpec
import com.martin.fitness.ui.notifications.LivePillMode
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
    val exerciseName: String = "",
    val nextSetLabel: String = "",
    val dayTitle: String = "",
    val finishedAlert: Boolean = false,
    val notificationVersion: Long = 0L
) {
    val progress: Float
        get() = if (totalSeconds > 0) {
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
    private var pausedRemainingMs: Long = 0L
    private var lastRestProgressBucket: Int = -1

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
        dayTitle: String = ""
    ) {
        if (seconds <= 0) return
        timerJob?.cancel()
        autoDismissJob?.cancel()
        userDismissedCurrentNotification = false
        val now = elapsedRealtimeProvider()
        endElapsedRealtimeMs = now + seconds * 1_000L
        pausedRemainingMs = 0L
        lastRestProgressBucket = LiveNotificationContentCalculator.coarseProgressBucket(seconds)
        _state.value = RestTimerState(
            isActive = true,
            isPaused = false,
            remainingSeconds = seconds,
            totalSeconds = seconds,
            exerciseName = exerciseName,
            nextSetLabel = nextSetLabel,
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
        val current = _state.value
        if (!current.isActive) return
        autoDismissJob?.cancel()
        userDismissedCurrentNotification = false

        val now = elapsedRealtimeProvider()
        val deltaMs = deltaSeconds * 1_000L

        if (current.isPaused) {
            pausedRemainingMs = (pausedRemainingMs + deltaMs).coerceAtLeast(0L)
            val updatedRemaining = RestTimerClockMath.remainingSecondsFromEnd(pausedRemainingMs, 0L)
            lastRestProgressBucket = LiveNotificationContentCalculator.coarseProgressBucket(updatedRemaining)
            _state.update {
                it.copy(
                    remainingSeconds = updatedRemaining,
                    totalSeconds = maxOf(it.totalSeconds, updatedRemaining),
                    finishedAlert = false,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            if (updatedRemaining == 0) {
                onTimerCompleted()
            } else {
                refreshLiveNotification()
            }
        } else {
            val baseEnd = maxOf(now, endElapsedRealtimeMs)
            endElapsedRealtimeMs = maxOf(now, baseEnd + deltaMs)
            val updatedRemaining = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, now)
            lastRestProgressBucket = LiveNotificationContentCalculator.coarseProgressBucket(updatedRemaining)
            _state.update {
                it.copy(
                    remainingSeconds = updatedRemaining,
                    totalSeconds = maxOf(it.totalSeconds, updatedRemaining),
                    finishedAlert = false,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            if (updatedRemaining == 0) {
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
        val now = elapsedRealtimeProvider()

        if (!current.isPaused) {
            pausedRemainingMs = (endElapsedRealtimeMs - now).coerceAtLeast(0L)
            timerJob?.cancel()
            val remaining = RestTimerClockMath.remainingSecondsFromEnd(pausedRemainingMs, 0L)
            lastRestProgressBucket = LiveNotificationContentCalculator.coarseProgressBucket(remaining)
            _state.update {
                it.copy(
                    isPaused = true,
                    remainingSeconds = remaining,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            refreshLiveNotification()
        } else {
            if (pausedRemainingMs <= 0L) {
                onTimerCompleted()
                return
            }
            endElapsedRealtimeMs = now + pausedRemainingMs
            val remaining = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, now)
            lastRestProgressBucket = LiveNotificationContentCalculator.coarseProgressBucket(remaining)
            _state.update {
                it.copy(
                    isPaused = false,
                    remainingSeconds = remaining,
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
        val now = elapsedRealtimeProvider()
        val remaining = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, now)
        if (remaining != current.remainingSeconds) {
            _state.update { it.copy(remainingSeconds = remaining) }
        }
        if (remaining == 0 && !current.finishedAlert) {
            timerJob?.cancel()
            onTimerCompleted()
        }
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
        pausedRemainingMs = 0L
        lastRestProgressBucket = -1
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
        val endWallMs = wallClockProvider() + safeDuration * 1_000L
        testPillState = TestLivePillState(
            isActive = true,
            endWallClockMs = endWallMs,
            remainingSeconds = safeDuration,
            totalSeconds = safeDuration
        )
        refreshLiveNotification(isTestPillPost = true)

        testPillJob = scope.launch {
            var remaining = safeDuration
            var lastBucket = LiveNotificationContentCalculator.coarseProgressBucket(remaining)
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                if (remaining <= 0) break
                testPillState = testPillState.copy(remainingSeconds = remaining)
                val bucket = LiveNotificationContentCalculator.coarseProgressBucket(remaining)
                if (bucket != lastBucket) {
                    lastBucket = bucket
                    refreshLiveNotification()
                }
            }
            cancelTestLivePill()
        }
    }

    fun cancelTestLivePill() {
        testPillJob?.cancel()
        testPillJob = null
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

    fun currentChronometerTargetWallClockMs(): Long {
        val nowElapsed = elapsedRealtimeProvider()
        val nowWall = wallClockProvider()
        return RestTimerClockMath.computeChronometerTargetWallClockMs(
            endElapsedRealtimeMs = endElapsedRealtimeMs,
            nowElapsedRealtimeMs = nowElapsed,
            nowWallClockMs = nowWall
        )
    }

    fun canPostNotifications(): Boolean = LiveNotificationPermissionHelper.canPostNotifications(context)

    fun currentLiveSpec(): LiveNotificationSpec? = LiveNotificationContentCalculator.compute(
        settings = notificationSettings,
        restTimer = _state.value,
        restEndWallClockMs = currentChronometerTargetWallClockMs(),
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
            if (isTestPillPost) {
                RestTimerService.startOrUpdate(context, reportTestDiagnostics = true)
            } else {
                RestTimerService.startOrUpdate(context, reportTestDiagnostics = false)
            }
        } else {
            RestTimerService.stop(context)
        }
    }

    private fun launchTicker() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_state.value.isActive && !_state.value.isPaused) {
                val now = elapsedRealtimeProvider()
                val remaining = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, now)
                if (remaining != _state.value.remainingSeconds) {
                    _state.update { it.copy(remainingSeconds = remaining) }
                    // Avoid 1-second notify() spam: rely on native chronometer and only re-post
                    // on coarse ~5s ProgressStyle bucket transitions during rest countdown.
                    if (remaining > 0) {
                        val bucket = LiveNotificationContentCalculator.coarseProgressBucket(remaining)
                        if (bucket != lastRestProgressBucket) {
                            lastRestProgressBucket = bucket
                            refreshLiveNotification()
                        }
                    }
                }
                if (remaining <= 0) {
                    onTimerCompleted()
                    break
                }
                val remainingMs = (endElapsedRealtimeMs - now).coerceAtLeast(0L)
                val nextTickDelay = minOf(250L, remainingMs).coerceAtLeast(50L)
                delay(nextTickDelay)
            }
        }
    }

    private fun onTimerCompleted() {
        val exerciseName = _state.value.exerciseName
        lastRestProgressBucket = -1
        _state.update { it.copy(isPaused = false, remainingSeconds = 0, finishedAlert = true) }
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
