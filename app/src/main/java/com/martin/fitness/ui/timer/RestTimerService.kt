package com.martin.fitness.ui.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RestTimerService : Service() {

    @Inject
    lateinit var restTimerController: RestTimerController

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var isInForeground = false

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        serviceScope.launch {
            restTimerController.state
                .distinctUntilChangedBy {
                    Triple(it.isActive && !it.finishedAlert, it.isPaused, it.notificationVersion)
                }
                .collect { state ->
                    if (!state.isActive || state.finishedAlert) {
                        stopForegroundAndSelf()
                    } else if (isInForeground) {
                        updateOngoingNotification(state)
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()

        when (intent?.action) {
            ACTION_ADD_15S -> {
                restTimerController.adjust(15)
                val state = restTimerController.state.value
                if (state.isActive && !state.finishedAlert) {
                    promoteOrUpdateForeground(state)
                } else {
                    stopForegroundAndSelf()
                }
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_PAUSE -> {
                restTimerController.togglePause()
                val state = restTimerController.state.value
                if (state.isActive && !state.finishedAlert) {
                    promoteOrUpdateForeground(state)
                } else {
                    stopForegroundAndSelf()
                }
                return START_NOT_STICKY
            }

            ACTION_SKIP -> {
                restTimerController.dismiss()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            else -> {
                val state = restTimerController.state.value
                // Always satisfy Android's startForeground contract immediately when started
                promoteOrUpdateForeground(state)
                if (!state.isActive || state.finishedAlert) {
                    stopForegroundAndSelf()
                }
                return START_NOT_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        clearNotification()
        super.onDestroy()
    }

    private fun promoteOrUpdateForeground(state: RestTimerState) {
        val notification = buildChronometerNotification(state)
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)
            isInForeground = true
        }.onFailure {
            stopSelf()
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateOngoingNotification(state: RestTimerState) {
        if (!restTimerController.canPostNotifications()) return
        val notification = buildChronometerNotification(state)
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundAndSelf() {
        isInForeground = false
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        clearNotification()
        stopSelf()
    }

    private fun clearNotification() {
        runCatching {
            NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
        }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Rest Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Ongoing workout rest countdown for lock screen and status bar"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildChronometerNotification(state: RestTimerState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val add15PendingIntent = PendingIntent.getService(
            this,
            REQUEST_ADD_15S,
            Intent(this, RestTimerService::class.java).apply { action = ACTION_ADD_15S },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val togglePausePendingIntent = PendingIntent.getService(
            this,
            REQUEST_TOGGLE_PAUSE,
            Intent(this, RestTimerService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipPendingIntent = PendingIntent.getService(
            this,
            REQUEST_SKIP,
            Intent(this, RestTimerService::class.java).apply { action = ACTION_SKIP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val exerciseLabel = state.exerciseName.ifBlank { "Next Set" }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentPendingIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, if (state.isPaused) "Resume" else "Pause", togglePausePendingIntent)
            .addAction(0, "+15s", add15PendingIntent)
            .addAction(0, "Skip", skipPendingIntent)

        if (state.isPaused) {
            builder
                .setContentTitle("Rest Paused • $exerciseLabel")
                .setContentText("${RestTimerClockMath.formatCountdown(state.remainingSeconds)} remaining")
                .setShowWhen(false)
                .setUsesChronometer(false)
        } else {
            val endWallClockMs = restTimerController.currentChronometerTargetWallClockMs()
            builder
                .setContentTitle("Rest • $exerciseLabel")
                .setContentText("Martin 2.0 • Next set ready at 0:00")
                .setShowWhen(true)
                .setWhen(endWallClockMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }

        return builder.build()
    }

    companion object {
        const val CHANNEL_ID = "martin_rest_timer_channel"
        const val COMPLETE_CHANNEL_ID = "martin_rest_timer_complete_channel"
        const val NOTIFICATION_ID = 2001
        const val COMPLETE_NOTIFICATION_ID = 2002

        const val ACTION_START_OR_UPDATE = "com.martin.fitness.timer.START_OR_UPDATE"
        const val ACTION_ADD_15S = "com.martin.fitness.timer.ADD_15S"
        const val ACTION_TOGGLE_PAUSE = "com.martin.fitness.timer.TOGGLE_PAUSE"
        const val ACTION_SKIP = "com.martin.fitness.timer.SKIP"
        const val ACTION_STOP = "com.martin.fitness.timer.STOP"

        private const val REQUEST_OPEN_APP = 100
        private const val REQUEST_ADD_15S = 101
        private const val REQUEST_SKIP = 102
        private const val REQUEST_TOGGLE_PAUSE = 103

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_START_OR_UPDATE
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, RestTimerService::class.java))
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            }
        }

        @SuppressLint("MissingPermission")
        fun postCompletionAlert(context: Context, exerciseName: String) {
            runCatching {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(COMPLETE_CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        COMPLETE_CHANNEL_ID,
                        "Rest Complete Alert",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Alert when your workout rest countdown reaches 0:00"
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 180, 120, 220)
                    }
                    manager.createNotificationChannel(channel)
                }

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val contentPendingIntent = PendingIntent.getActivity(
                    context,
                    REQUEST_OPEN_APP,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val label = exerciseName.ifBlank { "Next Set" }
                val notification = NotificationCompat.Builder(context, COMPLETE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_timer)
                    .setContentTitle("Rest Complete — $label")
                    .setContentText("Ready for your next set")
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setTimeoutAfter(15_000L)
                    .setContentIntent(contentPendingIntent)
                    .build()

                NotificationManagerCompat.from(context).notify(COMPLETE_NOTIFICATION_ID, notification)
            }
        }

        fun clearCompletionAlert(context: Context) {
            runCatching {
                NotificationManagerCompat.from(context).cancel(COMPLETE_NOTIFICATION_ID)
            }
        }
    }
}
