package com.martin.fitness.ui.timer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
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
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val wallClockProvider: () -> Long = { System.currentTimeMillis() }
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var autoDismissJob: Job? = null

    private var endElapsedRealtimeMs: Long = 0L
    private var pausedRemainingMs: Long = 0L

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    fun start(seconds: Int, exerciseName: String) {
        if (seconds <= 0) return
        timerJob?.cancel()
        autoDismissJob?.cancel()
        val now = elapsedRealtimeProvider()
        endElapsedRealtimeMs = now + seconds * 1_000L
        pausedRemainingMs = 0L
        _state.value = RestTimerState(
            isActive = true,
            isPaused = false,
            remainingSeconds = seconds,
            totalSeconds = seconds,
            exerciseName = exerciseName,
            finishedAlert = false,
            notificationVersion = _state.value.notificationVersion + 1L
        )
        launchTicker()
        RestTimerService.clearCompletionAlert(context)
        syncForegroundService()
    }

    fun adjust(deltaSeconds: Int) {
        val current = _state.value
        if (!current.isActive) return
        autoDismissJob?.cancel()

        val now = elapsedRealtimeProvider()
        val deltaMs = deltaSeconds * 1_000L

        if (current.isPaused) {
            pausedRemainingMs = (pausedRemainingMs + deltaMs).coerceAtLeast(0L)
            val updatedRemaining = RestTimerClockMath.remainingSecondsFromEnd(pausedRemainingMs, 0L)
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
                syncForegroundService()
            }
        } else {
            val baseEnd = maxOf(now, endElapsedRealtimeMs)
            endElapsedRealtimeMs = maxOf(now, baseEnd + deltaMs)
            val updatedRemaining = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, now)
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
                syncForegroundService()
            }
        }
    }

    fun togglePause() {
        val current = _state.value
        if (!current.isActive) return
        autoDismissJob?.cancel()
        val now = elapsedRealtimeProvider()

        if (!current.isPaused) {
            pausedRemainingMs = (endElapsedRealtimeMs - now).coerceAtLeast(0L)
            timerJob?.cancel()
            val remaining = RestTimerClockMath.remainingSecondsFromEnd(pausedRemainingMs, 0L)
            _state.update {
                it.copy(
                    isPaused = true,
                    remainingSeconds = remaining,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            syncForegroundService()
        } else {
            if (pausedRemainingMs <= 0L) {
                onTimerCompleted()
                return
            }
            endElapsedRealtimeMs = now + pausedRemainingMs
            val remaining = RestTimerClockMath.remainingSecondsFromEnd(endElapsedRealtimeMs, now)
            _state.update {
                it.copy(
                    isPaused = false,
                    remainingSeconds = remaining,
                    finishedAlert = false,
                    notificationVersion = it.notificationVersion + 1L
                )
            }
            launchTicker()
            syncForegroundService()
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

    fun onNotificationPermissionGranted() {
        val current = _state.value
        if (current.isActive && !current.finishedAlert) {
            syncForegroundService()
        }
    }

    fun dismiss() {
        timerJob?.cancel()
        autoDismissJob?.cancel()
        endElapsedRealtimeMs = 0L
        pausedRemainingMs = 0L
        _state.value = RestTimerState()
        RestTimerService.stop(context)
        RestTimerService.clearCompletionAlert(context)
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

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun syncForegroundService() {
        val current = _state.value
        if (!current.isActive || current.finishedAlert) {
            RestTimerService.stop(context)
            return
        }
        // Gracefully fall back to the in-app banner if POST_NOTIFICATIONS is denied on Android 13+
        if (canPostNotifications()) {
            RestTimerService.startOrUpdate(context)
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
        _state.update { it.copy(isPaused = false, remainingSeconds = 0, finishedAlert = true) }
        RestTimerService.stop(context)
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
