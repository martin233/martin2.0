package com.martin.fitness.ui.timer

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
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.notifications.LiveNotificationPermissionHelper
import com.martin.fitness.ui.notifications.LiveNotificationSpec
import com.martin.fitness.ui.notifications.LiveNotificationTemplateBuilder
import com.martin.fitness.ui.notifications.LivePillMode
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
    private var preserveNotificationOnDestroy = false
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
        isServiceRunning = true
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
                        restTimerController.scheduleTestPillDiagnostics(notification)
                    }
                } else {
                    // Satisfy Android's startForegroundService() contract if started while not yet
                    // in foreground before immediately tearing down.
                    if (!isInForeground) {
                        satisfyForegroundContractBriefly()
                    }
                    stopForegroundAndSelf()
                }
                return START_NOT_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isServiceRunning = false
        isInForeground = false
        unregisterScreenOnReceiverSafely()
        serviceScope.cancel()
        if (!preserveNotificationOnDestroy) {
            restTimerController.cancelScheduledPhaseRepushes()
            clearNotificationOnly(this)
        }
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

    private fun satisfyForegroundContractBriefly() {
        val minimal = NotificationCompat.Builder(this, LIVE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("Heracles")
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .build()
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, minimal, foregroundType)
            isInForeground = true
        }
    }

    private fun promoteOrUpdateForeground(
        spec: LiveNotificationSpec,
        forcePost: Boolean = false
    ): Notification? {
        if (!LiveNotificationPermissionHelper.canPostNotifications(this)) {
            if (!isInForeground) {
                satisfyForegroundContractBriefly()
            }
            stopForegroundAndSelf()
            return null
        }
        if (isInForeground && !forcePost && spec == lastPostedSpec) {
            return null
        }
        preserveNotificationOnDestroy = false
        val notification = buildLiveNotification(this, spec)
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)
            isInForeground = true
            isServiceRunning = true
            lastPostedSpec = spec
        } catch (e: Throwable) {
            // Gracefully guard against ForegroundServiceStartNotAllowedException on Android 12+/16:
            // fall back directly to NotificationManagerCompat.notify(), preserve the posted
            // notification across onDestroy(), and stopSelf() so isServiceRunning stays accurate.
            val isStartNotAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e is ForegroundServiceStartNotAllowedException
            if (isStartNotAllowed || e is SecurityException || e is IllegalStateException) {
                isInForeground = false
                isServiceRunning = false
                if (notifySafely(this, NOTIFICATION_ID, notification)) {
                    preserveNotificationOnDestroy = true
                    lastPostedSpec = spec
                }
                stopSelf()
            } else {
                isServiceRunning = false
                stopSelf()
                return null
            }
        }
        return notification
    }

    private fun updateOngoingNotificationIfChanged(spec: LiveNotificationSpec) {
        if (!LiveNotificationPermissionHelper.canPostNotifications(this)) {
            stopForegroundAndSelf()
            return
        }
        if (spec == lastPostedSpec) return
        val notification = buildLiveNotification(this, spec)
        if (notifySafely(this, NOTIFICATION_ID, notification)) {
            lastPostedSpec = spec
        }
    }

    private fun stopForegroundAndSelf() {
        unregisterScreenOnReceiverSafely()
        restTimerController.cancelScheduledPhaseRepushes()
        preserveNotificationOnDestroy = false
        isInForeground = false
        isServiceRunning = false
        lastPostedSpec = null
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        clearNotificationOnly(this)
        stopSelf()
    }

    private fun ensureLiveNotificationChannel() {
        ensureLiveChannel(this)
    }

    companion object {
        // Dedicated IMPORTANCE_DEFAULT silent channel so Android 16/17 / ColorOS Live Alerts
        // qualifies notifications for promotion even on devices upgrading from IMPORTANCE_LOW.
        const val LIVE_CHANNEL_ID = "martin_live_workout_channel"
        const val COMPLETE_CHANNEL_ID = "martin_rest_timer_complete_channel"
        const val NOTIFICATION_ID = 2001
        const val COMPLETE_NOTIFICATION_ID = 2002

        const val ACTION_START_OR_UPDATE = "com.martin.fitness.timer.START_OR_UPDATE"
        const val ACTION_STOP = "com.martin.fitness.timer.STOP"

        private const val EXTRA_REPORT_TEST_DIAGNOSTICS = "extra_report_test_diagnostics"
        private const val REQUEST_OPEN_APP = 100

        @Volatile
        var isServiceRunning: Boolean = false
            private set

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

        fun buildLiveNotification(context: Context, spec: LiveNotificationSpec): Notification =
            LiveNotificationTemplateBuilder.build(context, spec)

        /**
         * Posts/updates the live notification directly without starting a foreground service.
         * Safe to call from internal BroadcastReceiver actions while the app is backgrounded.
         */
        fun notifyDirectIfPermitted(context: Context, spec: LiveNotificationSpec): Notification? {
            if (!LiveNotificationPermissionHelper.canPostNotifications(context)) return null
            ensureLiveChannel(context)
            val notification = buildLiveNotification(context, spec)
            return if (notifySafely(context, NOTIFICATION_ID, notification)) notification else null
        }

        fun startOrUpdate(
            context: Context,
            spec: LiveNotificationSpec,
            reportTestDiagnostics: Boolean = false
        ): Notification? {
            if (!LiveNotificationPermissionHelper.canPostNotifications(context)) return null
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_REPORT_TEST_DIAGNOSTICS, reportTestDiagnostics)
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                null
            } catch (_: Throwable) {
                // Fall back directly to NotificationManagerCompat.notify() if background FGS is blocked
                notifyDirectIfPermitted(context, spec)
            }
        }

        fun stop(context: Context) {
            isServiceRunning = false
            runCatching {
                context.stopService(Intent(context, RestTimerService::class.java))
            }
            clearNotificationOnly(context)
        }

        fun clearNotificationOnly(context: Context) {
            runCatching {
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            }
        }

        fun postCompletionAlert(
            context: Context,
            exerciseName: String,
            showLockscreenDetails: Boolean = true
        ) {
            if (!LiveNotificationPermissionHelper.canPostNotifications(context)) return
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

            val label = TrainingCalculators.cleanExerciseDisplayName(exerciseName).ifBlank { "Next Set" }
            val visibility = if (showLockscreenDetails) {
                NotificationCompat.VISIBILITY_PUBLIC
            } else {
                NotificationCompat.VISIBILITY_PRIVATE
            }
            val builder = NotificationCompat.Builder(context, COMPLETE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_timer)
                .setColor(com.martin.fitness.ui.notifications.LiveNotificationContentCalculator.COLOR_REST_EMERALD)
                .setColorized(false)
                .setContentTitle("Rest Complete — $label")
                .setContentText("Ready for your next set")
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setSilent(true)
                .setVisibility(visibility)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setTimeoutAfter(15_000L)
                .setContentIntent(contentPendingIntent)

            if (!showLockscreenDetails) {
                val publicVersion = NotificationCompat.Builder(context, COMPLETE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_timer)
                    .setContentTitle("Rest Complete")
                    .setContentText("Ready for your next set")
                    .setCategory(NotificationCompat.CATEGORY_STATUS)
                    .setSilent(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setTimeoutAfter(15_000L)
                    .setContentIntent(contentPendingIntent)
                    .build()
                builder.setPublicVersion(publicVersion)
            }

            notifySafely(context, COMPLETE_NOTIFICATION_ID, builder.build())
        }

        fun clearCompletionAlert(context: Context) {
            runCatching {
                NotificationManagerCompat.from(context).cancel(COMPLETE_NOTIFICATION_ID)
            }
        }

        private fun notifySafely(
            context: Context,
            notificationId: Int,
            notification: Notification
        ): Boolean {
            if (!LiveNotificationPermissionHelper.canPostNotifications(context)) return false
            return try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
                true
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
