package com.martin.fitness.ui.supplements

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.ui.notifications.LiveNotificationPermissionHelper
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class SupplementAlarmScheduler(
    private val context: Context,
    private val preferences: SupplementReminderPreferences,
    private val repository: FitnessRepository
) {

    suspend fun rescheduleAllSlots() {
        val settings = preferences.settingsFlow.first()
        SupplementSlot.entries.forEach { slot ->
            val config = settings.configFor(slot)
            if (config.enabled) {
                scheduleSlotDaily(slot, config.hour, config.minute)
            } else {
                cancelSlotDaily(slot)
            }
        }
    }

    fun scheduleSlotDaily(
        slot: SupplementSlot,
        hour: Int,
        minute: Int,
        forceTomorrow: Boolean = false
    ) {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        var trigger = now
            .withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (forceTomorrow || !trigger.isAfter(now.plusSeconds(15))) {
            trigger = trigger.plusDays(1)
        }
        val pi = dailyPendingIntent(slot)
        scheduleExactOrFallback(trigger.toInstant().toEpochMilli(), pi)
    }

    fun cancelSlotDaily(slot: SupplementSlot) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching { am.cancel(dailyPendingIntent(slot)) }
    }

    fun scheduleSlotSnooze(slot: SupplementSlot, delayMinutes: Int = 30) {
        val triggerAtMs = System.currentTimeMillis() + delayMinutes.coerceAtLeast(1) * 60_000L
        scheduleExactOrFallback(triggerAtMs, snoozePendingIntent(slot))
    }

    fun scheduleSlotFollowUp(slot: SupplementSlot, delayMinutes: Int = 45) {
        val triggerAtMs = System.currentTimeMillis() + delayMinutes.coerceAtLeast(1) * 60_000L
        scheduleExactOrFallback(triggerAtMs, followUpPendingIntent(slot))
    }

    fun cancelSlotFollowUp(slot: SupplementSlot) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            am.cancel(followUpPendingIntent(slot))
            am.cancel(snoozePendingIntent(slot))
        }
    }

    fun cancelSlotNotification(slot: SupplementSlot) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationIdFor(slot))
        }
    }

    fun cancelSlotNotificationAndFollowUp(slot: SupplementSlot) {
        cancelSlotNotification(slot)
        cancelSlotFollowUp(slot)
    }

    /**
     * Smart Post-Workout trigger: when `Save & End Workout` runs, immediately fires the
     * POST_WORKOUT stack notification if enabled and untaken enabled items remain for today.
     */
    suspend fun triggerPostWorkoutStackIfDue() {
        val settings = preferences.settingsFlow.first()
        val config = settings.configFor(SupplementSlot.POST_WORKOUT)
        if (!config.enabled) return

        val today = LocalDate.now()
        val snapshot = repository.findSupplementSlotReminderSnapshot(
            slot = SupplementSlot.POST_WORKOUT,
            date = today
        )
        if (snapshot.untakenDueItems.isEmpty()) return

        postSlotReminderNotification(
            slot = SupplementSlot.POST_WORKOUT,
            untakenItems = snapshot.untakenDueItems,
            dateIso = today.toString(),
            isFollowUp = false
        )
        if (settings.followUpNudgeEnabled) {
            scheduleSlotFollowUp(SupplementSlot.POST_WORKOUT, delayMinutes = 45)
        }
    }

    @SuppressLint("MissingPermission")
    fun postSlotReminderNotification(
        slot: SupplementSlot,
        untakenItems: List<SupplementItemEntity>,
        dateIso: String,
        isFollowUp: Boolean
    ) {
        if (untakenItems.isEmpty()) return
        if (!LiveNotificationPermissionHelper.canPostNotifications(context)) return

        ensureSupplementChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SUPPLEMENTS, true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_BASE + slot.sortIndex,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takeAllIntent = Intent(context, SupplementActionReceiver::class.java).apply {
            action = ACTION_TAKE_ALL
            putExtra(EXTRA_SLOT_KEY, slot.key)
            putExtra(EXTRA_DATE_ISO, dateIso)
        }
        val takeAllPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_TAKE_ALL_BASE + slot.sortIndex,
            takeAllIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, SupplementActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_30M
            putExtra(EXTRA_SLOT_KEY, slot.key)
            putExtra(EXTRA_DATE_ISO, dateIso)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE_ACTION_BASE + slot.sortIndex,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val countLabel = if (untakenItems.size == 1) "1 item" else "${untakenItems.size} items"
        val title = if (isFollowUp) {
            "${slot.displayName} Stack Reminder · $countLabel"
        } else {
            "${slot.displayName} Stack · $countLabel"
        }
        val body = untakenItems.joinToString(" · ") { item ->
            if (item.dosage.isNotBlank()) "${item.name} ${item.dosage}" else item.name
        }

        val builder = NotificationCompat.Builder(context, SUPPLEMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pill)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (isFollowUp) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Take All", takeAllPendingIntent)
            .addAction(0, "Snooze 30m", snoozePendingIntent)

        if (isFollowUp) {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationIdFor(slot), builder.build())
        }
    }

    private fun scheduleExactOrFallback(triggerAtMs: Long, pendingIntent: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
        }.onFailure {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
        }
    }

    private fun dailyPendingIntent(slot: SupplementSlot): PendingIntent {
        val intent = Intent(context, SupplementAlarmReceiver::class.java).apply {
            action = ACTION_SLOT_ALARM
            putExtra(EXTRA_SLOT_KEY, slot.key)
            putExtra(EXTRA_ALARM_KIND, KIND_DAILY)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_DAILY_BASE + slot.sortIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun snoozePendingIntent(slot: SupplementSlot): PendingIntent {
        val intent = Intent(context, SupplementAlarmReceiver::class.java).apply {
            action = ACTION_SLOT_ALARM
            putExtra(EXTRA_SLOT_KEY, slot.key)
            putExtra(EXTRA_ALARM_KIND, KIND_SNOOZE)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE_ALARM_BASE + slot.sortIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun followUpPendingIntent(slot: SupplementSlot): PendingIntent {
        val intent = Intent(context, SupplementAlarmReceiver::class.java).apply {
            action = ACTION_SLOT_ALARM
            putExtra(EXTRA_SLOT_KEY, slot.key)
            putExtra(EXTRA_ALARM_KIND, KIND_FOLLOW_UP)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_FOLLOW_UP_BASE + slot.sortIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val SUPPLEMENT_CHANNEL_ID = "martin_supplement_reminder_channel"
        const val EXTRA_OPEN_SUPPLEMENTS = "extra_open_supplements"
        const val EXTRA_SLOT_KEY = "extra_supplement_slot_key"
        const val EXTRA_DATE_ISO = "extra_supplement_date_iso"
        const val EXTRA_ALARM_KIND = "extra_supplement_alarm_kind"

        const val ACTION_SLOT_ALARM = "com.martin.fitness.supplements.SLOT_ALARM"
        const val ACTION_TAKE_ALL = "com.martin.fitness.supplements.TAKE_ALL"
        const val ACTION_SNOOZE_30M = "com.martin.fitness.supplements.SNOOZE_30M"

        const val KIND_DAILY = "DAILY"
        const val KIND_SNOOZE = "SNOOZE"
        const val KIND_FOLLOW_UP = "FOLLOW_UP"

        private const val NOTIFICATION_ID_BASE = 2100
        private const val REQUEST_DAILY_BASE = 4100
        private const val REQUEST_SNOOZE_ALARM_BASE = 4200
        private const val REQUEST_FOLLOW_UP_BASE = 4300
        private const val REQUEST_OPEN_BASE = 4400
        private const val REQUEST_TAKE_ALL_BASE = 4500
        private const val REQUEST_SNOOZE_ACTION_BASE = 4600

        fun notificationIdFor(slot: SupplementSlot): Int = NOTIFICATION_ID_BASE + slot.sortIndex

        fun ensureSupplementChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(SUPPLEMENT_CHANNEL_ID) != null) return

            val channel = NotificationChannel(
                SUPPLEMENT_CHANNEL_ID,
                "Supplement Stack Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily time-slot supplement reminders with 1-tap Take All and Snooze actions"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
