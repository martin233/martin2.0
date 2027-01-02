package com.martin.fitness.ui.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

interface RestTimerAlarmScheduler {
    fun schedule(triggerAtWallClockMs: Long, exerciseName: String)
    fun cancel()
}

class AndroidRestTimerAlarmScheduler(
    private val context: Context
) : RestTimerAlarmScheduler {

    override fun schedule(triggerAtWallClockMs: Long, exerciseName: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(exerciseName = exerciseName, flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            ?: return
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
        try {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtWallClockMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtWallClockMs, pi)
            }
        } catch (_: SecurityException) {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtWallClockMs, pi)
            }
        } catch (_: Throwable) {
            // Non-fatal alarm scheduling error
        }
    }

    override fun cancel() {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(exerciseName = "", flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            ?: return
        runCatching { am.cancel(pi) }
        runCatching { pi.cancel() }
    }

    private fun buildPendingIntent(exerciseName: String, flags: Int): PendingIntent? {
        val intent = Intent(context, RestTimerAlarmReceiver::class.java).apply {
            action = RestTimerAlarmReceiver.ACTION_REST_TIMER_EXPIRED
            if (exerciseName.isNotEmpty()) {
                putExtra(RestTimerAlarmReceiver.EXTRA_EXERCISE_NAME, exerciseName)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REST_EXPIRED,
            intent,
            flags
        )
    }

    companion object {
        private const val REQUEST_CODE_REST_EXPIRED = 6101
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface RestTimerAlarmEntryPoint {
    fun restTimerController(): RestTimerController
}

/**
 * Internal (`android:exported="false"`) Doze wakeup receiver for rest timer `0:00` completion.
 *
 * CRITICAL Android 12–16 safety: NEVER calls `startForegroundService()` from this background
 * broadcast receiver. Completes state, posts the silent completion notification + `VibrationAttributes`
 * buzz directly via `NotificationManagerCompat` / [RestTimerController], and tears down any
 * lingering service cleanly.
 */
class RestTimerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REST_TIMER_EXPIRED) return
        val fallbackExerciseName = intent.getStringExtra(EXTRA_EXERCISE_NAME).orEmpty()
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            try {
                val entryPoint = runCatching {
                    EntryPointAccessors.fromApplication(
                        appContext,
                        RestTimerAlarmEntryPoint::class.java
                    )
                }.getOrNull() ?: return@launch
                entryPoint.restTimerController().onDozeCompletionAlarmFired(
                    fallbackExerciseName = fallbackExerciseName
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REST_TIMER_EXPIRED = "com.martin.fitness.timer.REST_TIMER_EXPIRED"
        const val EXTRA_EXERCISE_NAME = "extra_rest_timer_exercise_name"
    }
}
