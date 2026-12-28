package com.martin.fitness.ui.timer

import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import com.martin.fitness.ui.notifications.LiveNotificationAction
import com.martin.fitness.ui.notifications.LiveNotificationIcon
import com.martin.fitness.ui.notifications.LiveNotificationPermissionHelper
import com.martin.fitness.ui.notifications.LiveNotificationSpec
import com.martin.fitness.ui.notifications.LivePillMode
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RestTimerService : Service() {

    @Inject
    lateinit var restTimerController: RestTimerController

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var isInForeground = false
    private var lastPostedSpec: LiveNotificationSpec? = null
    private var isScreenOnReceiverRegistered = false

    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_ON) {
                restTimerController.onScreenTurnedOn()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureLiveNotificationChannel()

        serviceScope.launch {
            restTimerController.liveSpec.collect { spec ->
                syncScreenOnReceiver(spec)
                if (spec == null) {
                    stopForegroundAndSelf()
                } else if (isInForeground) {
                    updateOngoingNotificationIfChanged(spec)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureLiveNotificationChannel()

        when (intent?.action) {
            ACTION_SUB_15S -> {
                restTimerController.adjust(-15)
                val spec = restTimerController.currentLiveSpec()
                syncScreenOnReceiver(spec)
                if (spec != null) promoteOrUpdateForeground(spec) else stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            ACTION_ADD_15S -> {
                restTimerController.adjust(15)
                val spec = restTimerController.currentLiveSpec()
                syncScreenOnReceiver(spec)
                if (spec != null) promoteOrUpdateForeground(spec) else stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_PAUSE -> {
                restTimerController.togglePause()
                val spec = restTimerController.currentLiveSpec()
                syncScreenOnReceiver(spec)
                if (spec != null) promoteOrUpdateForeground(spec) else stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            ACTION_SKIP -> {
                restTimerController.onSkipActionFromNotification()
                val spec = restTimerController.currentLiveSpec()
                syncScreenOnReceiver(spec)
                if (spec != null) promoteOrUpdateForeground(spec) else stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            ACTION_USER_DISMISSED -> {
                restTimerController.onUserDismissedNotification()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            else -> {
                val spec = restTimerController.currentLiveSpec()
                val reportDiag = intent?.getBooleanExtra(EXTRA_REPORT_TEST_DIAGNOSTICS, false) == true
                syncScreenOnReceiver(spec)
                if (spec != null) {
                    val notification = promoteOrUpdateForeground(spec, forcePost = reportDiag)
                    if (reportDiag && spec.mode == LivePillMode.TEST_PILL) {
                        val promotable = notification?.let {
                            LiveNotificationPermissionHelper.hasPromotableCharacteristics(it)
                        }
                        restTimerController.reportTestPillDiagnostics(promotable)
                    }
                } else {
                    stopForegroundAndSelf()
                }
                return START_NOT_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterScreenOnReceiverSafely()
        serviceScope.cancel()
        clearNotification()
        super.onDestroy()
    }

    private fun syncScreenOnReceiver(spec: LiveNotificationSpec?) {
        val needsScreenOnSync = spec != null &&
            (spec.mode == LivePillMode.RESTING || spec.mode == LivePillMode.TEST_PILL) &&
            spec.usesChronometer
        if (needsScreenOnSync) {
            registerScreenOnReceiverIfNeeded()
        } else {
            unregisterScreenOnReceiverSafely()
        }
    }

    private fun registerScreenOnReceiverIfNeeded() {
        if (isScreenOnReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenOnReceiver,
                IntentFilter(Intent.ACTION_SCREEN_ON),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isScreenOnReceiverRegistered = true
        }
    }

    private fun unregisterScreenOnReceiverSafely() {
        if (!isScreenOnReceiverRegistered) return
        try {
            unregisterReceiver(screenOnReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver was already unregistered by the system
        } finally {
            isScreenOnReceiverRegistered = false
        }
    }

    @SuppressLint("MissingPermission")
    private fun promoteOrUpdateForeground(
        spec: LiveNotificationSpec,
        forcePost: Boolean = false
    ): Notification? {
        if (isInForeground && !forcePost && spec == lastPostedSpec) {
            return null
        }
        val notification = buildLiveNotification(this, spec)
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)
            isInForeground = true
            lastPostedSpec = spec
        } catch (e: Throwable) {
            // Gracefully guard against ForegroundServiceStartNotAllowedException on Android 12+/16
            // and fall back directly to NotificationManagerCompat.notify() so the live pill still posts.
            val isStartNotAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e is ForegroundServiceStartNotAllowedException
            if (isStartNotAllowed || e is SecurityException || e is IllegalStateException) {
                isInForeground = false
                if (restTimerController.canPostNotifications()) {
                    runCatching {
                        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
                        lastPostedSpec = spec
                    }
                }
            } else {
                stopSelf()
                return null
            }
        }
        return notification
    }

    @SuppressLint("MissingPermission")
    private fun updateOngoingNotificationIfChanged(spec: LiveNotificationSpec) {
        if (!restTimerController.canPostNotifications()) return
        if (spec == lastPostedSpec) return
        val notification = buildLiveNotification(this, spec)
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
            lastPostedSpec = spec
        }
    }

    private fun stopForegroundAndSelf() {
        unregisterScreenOnReceiverSafely()
        isInForeground = false
        lastPostedSpec = null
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

    private fun ensureLiveNotificationChannel() {
        ensureLiveChannel(this)
    }

    companion object {
        // Dedicated IMPORTANCE_DEFAULT silent channel so Android 16 / ColorOS Live Alerts
        // qualifies notifications for promotion even on devices upgrading from IMPORTANCE_LOW.
        const val LIVE_CHANNEL_ID = "martin_live_workout_channel"
        const val COMPLETE_CHANNEL_ID = "martin_rest_timer_complete_channel"
        const val NOTIFICATION_ID = 2001
        const val COMPLETE_NOTIFICATION_ID = 2002

        const val ACTION_START_OR_UPDATE = "com.martin.fitness.timer.START_OR_UPDATE"
        const val ACTION_SUB_15S = "com.martin.fitness.timer.SUB_15S"
        const val ACTION_ADD_15S = "com.martin.fitness.timer.ADD_15S"
        const val ACTION_TOGGLE_PAUSE = "com.martin.fitness.timer.TOGGLE_PAUSE"
        const val ACTION_SKIP = "com.martin.fitness.timer.SKIP"
        const val ACTION_USER_DISMISSED = "com.martin.fitness.timer.USER_DISMISSED"
        const val ACTION_STOP = "com.martin.fitness.timer.STOP"

        private const val EXTRA_REPORT_TEST_DIAGNOSTICS = "extra_report_test_diagnostics"
        private const val EXTRA_REQUEST_PROMOTED_ONGOING_KEY = "android.requestPromotedOngoing"

        private const val REQUEST_OPEN_APP = 100
        private const val REQUEST_ADD_15S = 101
        private const val REQUEST_SKIP = 102
        private const val REQUEST_TOGGLE_PAUSE = 103
        private const val REQUEST_SUB_15S = 104
        private const val REQUEST_DISMISSED = 105
        // Distinct requestCode so Android never reuses Open/contentIntent extras when tapping Finish
        private const val REQUEST_FINISH_WORKOUT = 106

        fun ensureLiveChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(LIVE_CHANNEL_ID) != null) return

            val channel = NotificationChannel(
                LIVE_CHANNEL_ID,
                "Live Workout & Rest Timer",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Live status bar pill & lockscreen updates for active workouts and rest countdowns"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }

        fun buildLiveNotification(context: Context, spec: LiveNotificationSpec): Notification {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val deletePendingIntent = PendingIntent.getService(
                context,
                REQUEST_DISMISSED,
                Intent(context, RestTimerService::class.java).apply { action = ACTION_USER_DISMISSED },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val smallIconRes = when (spec.icon) {
                LiveNotificationIcon.WORKOUT_DUMBBELL -> R.drawable.ic_stat_workout
                LiveNotificationIcon.REST_STOPWATCH -> R.drawable.ic_stat_timer
            }

            val builder = NotificationCompat.Builder(context, LIVE_CHANNEL_ID)
                .setSmallIcon(smallIconRes)
                .setColor(spec.accentColorArgb)
                // Never call setColorized(true): Android 16 promotion requires colorized = false
                .setContentTitle(spec.title)
                .setContentText(spec.contentText)
                .setOngoing(spec.ongoing)
                .setRequestPromotedOngoing(spec.requestPromotedOngoing)
                .addExtras(
                    Bundle().apply {
                        putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING_KEY, spec.requestPromotedOngoing)
                    }
                )
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setVisibility(spec.visibility)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(contentPendingIntent)
                .setDeleteIntent(deletePendingIntent)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

            if (!spec.subText.isNullOrBlank()) {
                builder.setSubText(spec.subText)
            }

            // On API 36+, use ProgressStyle exclusively (do NOT also call builder.setProgress);
            // fall back to standard builder.setProgress on API < 36.
            val clampedProgress = spec.progressValue.coerceIn(0, spec.progressMax)
            if (Build.VERSION.SDK_INT >= 36) {
                val segment = NotificationCompat.ProgressStyle.Segment(spec.progressMax)
                    .setColor(spec.accentColorArgb)
                val progressStyle = NotificationCompat.ProgressStyle()
                    .setProgressSegments(listOf(segment))
                    .setProgress(clampedProgress)
                    .setStyledByProgress(true)
                builder.setStyle(progressStyle)
            } else {
                builder.setProgress(spec.progressMax, clampedProgress, false)
            }

            if (spec.showWhen && spec.whenEpochMs > 0L) {
                builder
                    .setShowWhen(true)
                    .setWhen(spec.whenEpochMs)
                    .setUsesChronometer(spec.usesChronometer)
                    .setChronometerCountDown(spec.chronometerCountDown)
            } else {
                builder
                    .setShowWhen(false)
                    .setUsesChronometer(false)
            }

            // Only attach shortCriticalText when chronometer is NOT ticking (e.g. Paused),
            // so Android 16 / ColorOS pills display the live ticking clock while running.
            if (!spec.usesChronometer && !spec.shortCriticalText.isNullOrBlank()) {
                builder.setShortCriticalText(spec.shortCriticalText)
            }

            spec.actions.forEach { liveAction ->
                when (liveAction) {
                    LiveNotificationAction.SUB_15S -> {
                        val pi = PendingIntent.getService(
                            context,
                            REQUEST_SUB_15S,
                            Intent(context, RestTimerService::class.java).apply { this.action = ACTION_SUB_15S },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        builder.addAction(0, "-15s", pi)
                    }
                    LiveNotificationAction.ADD_15S -> {
                        val pi = PendingIntent.getService(
                            context,
                            REQUEST_ADD_15S,
                            Intent(context, RestTimerService::class.java).apply { this.action = ACTION_ADD_15S },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        builder.addAction(0, "+15s", pi)
                    }
                    LiveNotificationAction.SKIP -> {
                        val pi = PendingIntent.getService(
                            context,
                            REQUEST_SKIP,
                            Intent(context, RestTimerService::class.java).apply { this.action = ACTION_SKIP },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        builder.addAction(0, "Skip", pi)
                    }
                    LiveNotificationAction.OPEN -> {
                        builder.addAction(0, "Open", contentPendingIntent)
                    }
                    LiveNotificationAction.FINISH -> {
                        val finishIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(UnfinishedWorkoutReminderScheduler.EXTRA_OPEN_FINISH_REVIEW, true)
                            putExtra(UnfinishedWorkoutReminderScheduler.EXTRA_FROM_INACTIVITY_REMINDER, false)
                            putExtra(UnfinishedWorkoutReminderScheduler.EXTRA_REMINDER_DAY_OF_WEEK, spec.dayOfWeek)
                            putExtra(UnfinishedWorkoutReminderScheduler.EXTRA_REMINDER_WEEK, spec.weekNumber)
                        }
                        val finishPi = PendingIntent.getActivity(
                            context,
                            REQUEST_FINISH_WORKOUT,
                            finishIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        builder.addAction(0, "Finish", finishPi)
                    }
                }
            }

            return builder.build()
        }

        @SuppressLint("MissingPermission")
        fun startOrUpdate(context: Context, reportTestDiagnostics: Boolean = false) {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_REPORT_TEST_DIAGNOSTICS, reportTestDiagnostics)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Throwable) {
                runCatching { context.startService(intent) }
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
