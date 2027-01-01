package com.martin.fitness.ui.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.UnfinishedWorkoutReminderCalculator
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class UnfinishedWorkoutReminderScheduler(
    private val context: Context,
    private val notificationPreferences: NotificationPreferences,
    private val repository: FitnessRepository
) {

    /**
     * Called when a working or warm-up set is checked off: updates BOTH lastSetLoggedEpochMs
     * and reminderAnchorEpochMs, dismisses any shown reminder, and schedules the next check.
     */
    suspend fun onSetLogged(nowMs: Long = System.currentTimeMillis()) {
        notificationPreferences.recordSetLoggedActivity(nowMs)
        dismissReminderNotification()
        val settings = notificationPreferences.notificationSettingsFlow.first()
        if (settings.unfinishedWorkoutReminderEnabled) {
            enqueueReminder(delayMs = settings.unfinishedWorkoutTimeoutMinutes * 60_000L)
        } else {
            cancelWorkOnly()
        }
    }

    /**
     * Called on non-set workout activity (startWorkout, resumeWorkout, rest timer start/complete,
     * or "Still Training" snooze): advances ONLY reminderAnchorEpochMs (preserving lastSetLoggedEpochMs
     * so suggestedDurationMinutes is never inflated by snoozes), dismisses any shown reminder,
     * and schedules the next check.
     */
    suspend fun onWorkoutActivityAnchor(nowMs: Long = System.currentTimeMillis()) {
        notificationPreferences.recordReminderAnchor(nowMs)
        dismissReminderNotification()
        val settings = notificationPreferences.notificationSettingsFlow.first()
        if (settings.unfinishedWorkoutReminderEnabled) {
            enqueueReminder(delayMs = settings.unfinishedWorkoutTimeoutMinutes * 60_000L)
        } else {
            cancelWorkOnly()
        }
    }

    /**
     * Called when the user toggles the reminder or changes the timeout threshold in Settings:
     * cancels immediately if disabled or no active session exists; otherwise schedules using the
     * exact remaining time `(anchor + timeoutMs - nowMs).coerceAtLeast(1_000L)`.
     */
    suspend fun rescheduleIfWorkoutActive(nowMs: Long = System.currentTimeMillis()) {
        val settings = notificationPreferences.notificationSettingsFlow.first()
        if (!settings.unfinishedWorkoutReminderEnabled) {
            cancelReminder(clearActivity = false)
            return
        }
        val active = repository.findActiveWorkoutReminderContext()
        if (active == null) {
            cancelWorkOnly()
            return
        }
        val remainingMs = UnfinishedWorkoutReminderCalculator.remainingDelayMillis(
            sessionStartedAtMs = active.startedAtEpochMs,
            lastSetLoggedEpochMs = settings.lastSetLoggedEpochMs,
            reminderAnchorEpochMs = settings.reminderAnchorEpochMs,
            nowMs = nowMs,
            timeoutMinutes = settings.unfinishedWorkoutTimeoutMinutes
        )
        enqueueReminder(delayMs = remainingMs)
    }

    suspend fun cancelReminder(clearActivity: Boolean = true) {
        cancelWorkOnly()
        dismissReminderNotification()
        if (clearActivity) {
            notificationPreferences.clearWorkoutActivity()
        }
    }

    fun dismissReminderNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(REMINDER_NOTIFICATION_ID)
        }
    }

    private fun cancelWorkOnly() {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }

    private fun enqueueReminder(delayMs: Long) {
        val safeDelayMs = delayMs.coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<UnfinishedWorkoutReminderWorker>()
            .setInitialDelay(safeDelayMs, TimeUnit.MILLISECONDS)
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun postReminderNotification(
        dayTitle: String,
        weekNumber: Int,
        dayOfWeek: Int,
        completedWorkingSets: Int,
        totalWorkingSets: Int,
        minutesSinceLastSet: Int,
        suggestedDurationMinutes: Int,
        timeoutMinutes: Int,
        showLockscreenDetails: Boolean
    ) {
        if (!LiveNotificationPermissionHelper.canPostNotifications(context)) return

        ensureReminderChannel(context)

        val finishIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_FINISH_REVIEW, true)
            putExtra(EXTRA_FROM_INACTIVITY_REMINDER, true)
            putExtra(EXTRA_SUGGESTED_DURATION_MIN, suggestedDurationMinutes)
            putExtra(EXTRA_REMINDER_DAY_OF_WEEK, dayOfWeek)
            putExtra(EXTRA_REMINDER_WEEK, weekNumber)
        }
        val finishPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_FINISH_REVIEW,
            finishIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, WorkoutReminderActionReceiver::class.java).apply {
            action = ACTION_STILL_TRAINING
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_STILL_TRAINING,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val setsPart = if (totalWorkingSets > 0) {
            "$completedWorkingSets/$totalWorkingSets sets logged"
        } else {
            "$completedWorkingSets sets logged"
        }
        val body = "$dayTitle · $setsPart · Last set ${minutesSinceLastSet}m ago"
        val visibility = if (showLockscreenDetails) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_PRIVATE
        }

        val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("Workout still running")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(visibility)
            .setAutoCancel(true)
            .setContentIntent(finishPendingIntent)
            .addAction(0, "Finish Workout", finishPendingIntent)
            .addAction(0, "Still Training (+${timeoutMinutes}m)", snoozePendingIntent)

        if (!showLockscreenDetails) {
            val publicVersion = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_timer)
                .setContentTitle("Workout Reminder")
                .setContentText("An active session needs attention")
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(finishPendingIntent)
                .build()
            builder.setPublicVersion(publicVersion)
        }

        try {
            NotificationManagerCompat.from(context).notify(REMINDER_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between check and post
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "martin_unfinished_workout_reminder"
        const val REMINDER_CHANNEL_ID = "martin_workout_reminder_channel"
        const val REMINDER_NOTIFICATION_ID = 2003

        const val ACTION_STILL_TRAINING = "com.martin.fitness.reminder.STILL_TRAINING"
        const val EXTRA_OPEN_FINISH_REVIEW = "extra_open_finish_review"
        const val EXTRA_FROM_INACTIVITY_REMINDER = "extra_from_inactivity_reminder"
        const val EXTRA_SUGGESTED_DURATION_MIN = "extra_suggested_duration_min"
        const val EXTRA_REMINDER_DAY_OF_WEEK = "extra_reminder_day_of_week"
        const val EXTRA_REMINDER_WEEK = "extra_reminder_week"

        private const val REQUEST_OPEN_FINISH_REVIEW = 301
        private const val REQUEST_STILL_TRAINING = 302

        fun ensureReminderChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(REMINDER_CHANNEL_ID) != null) return

            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Unfinished Workout Reminder",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts if a workout session stays running with no sets logged"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
