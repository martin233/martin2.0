package com.martin.fitness.ui.supplements

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.widget.MartinWidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SupplementReminderEntryPoint {
    fun fitnessRepository(): FitnessRepository
    fun supplementReminderPreferences(): SupplementReminderPreferences
    fun supplementAlarmScheduler(): SupplementAlarmScheduler
}

class SupplementAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val slotKey = intent?.getStringExtra(SupplementAlarmScheduler.EXTRA_SLOT_KEY) ?: return
        val slot = SupplementSlot.fromKey(slotKey)
        val kind = intent.getStringExtra(SupplementAlarmScheduler.EXTRA_ALARM_KIND)
            ?: SupplementAlarmScheduler.KIND_DAILY

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(appContext, SupplementReminderEntryPoint::class.java)
                val prefs = ep.supplementReminderPreferences()
                val repo = ep.fitnessRepository()
                val scheduler = ep.supplementAlarmScheduler()

                val settings = prefs.settingsFlow.first()
                val slotConfig = settings.configFor(slot)

                // Always re-arm tomorrow's daily alarm when a daily alarm fires
                if (kind == SupplementAlarmScheduler.KIND_DAILY && slotConfig.enabled) {
                    scheduler.scheduleSlotDaily(slot, slotConfig.hour, slotConfig.minute, forceTomorrow = true)
                }

                if (!slotConfig.enabled) return@launch

                val today = LocalDate.now()
                val snapshot = repo.findSupplementSlotReminderSnapshot(slot = slot, date = today)
                // Silently skip if all due items in this slot are already taken or excluded (Rest Day / Deload / Custom Days)
                if (snapshot.untakenDueItems.isEmpty()) return@launch

                val activeWorkoutContext = if (
                    slot == SupplementSlot.PRE_WORKOUT || slot == SupplementSlot.POST_WORKOUT
                ) {
                    repo.findActiveWorkoutReminderContext()
                } else {
                    null
                }

                val isFollowUp = kind == SupplementAlarmScheduler.KIND_FOLLOW_UP
                scheduler.postSlotReminderNotification(
                    slot = slot,
                    untakenItems = snapshot.untakenDueItems,
                    dateIso = today.toString(),
                    isFollowUp = isFollowUp,
                    activeWorkoutContext = activeWorkoutContext
                )

                // Schedule one-shot quiet 45m follow-up nudge only after the initial daily ping
                if (kind == SupplementAlarmScheduler.KIND_DAILY && settings.followUpNudgeEnabled) {
                    scheduler.scheduleSlotFollowUp(slot, delayMinutes = 45)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class SupplementActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val slotKey = intent.getStringExtra(SupplementAlarmScheduler.EXTRA_SLOT_KEY) ?: return
        val slot = SupplementSlot.fromKey(slotKey)
        val dateIso = intent.getStringExtra(SupplementAlarmScheduler.EXTRA_DATE_ISO)
            ?: LocalDate.now().toString()

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(appContext, SupplementReminderEntryPoint::class.java)
                val repo = ep.fitnessRepository()
                val scheduler = ep.supplementAlarmScheduler()

                when (action) {
                    SupplementAlarmScheduler.ACTION_TAKE_ALL -> {
                        val date = runCatching { LocalDate.parse(dateIso) }.getOrElse { LocalDate.now() }
                        val snapshot = repo.findSupplementSlotReminderSnapshot(slot = slot, date = date)
                        if (snapshot.untakenDueItems.isNotEmpty()) {
                            repo.markSupplementsTaken(
                                dateIso = date.toString(),
                                supplementIds = snapshot.untakenDueItems.map { it.id },
                                refreshWidget = false
                            )
                        }
                        scheduler.cancelSlotNotificationAndFollowUp(slot)
                        MartinWidgetUpdater.refreshImmediate(appContext)
                    }

                    SupplementAlarmScheduler.ACTION_SNOOZE_30M -> {
                        scheduler.cancelSlotNotification(slot)
                        scheduler.scheduleSlotSnooze(slot, delayMinutes = 30)
                    }

                    SupplementAlarmScheduler.ACTION_DISMISS -> {
                        scheduler.cancelSlotNotificationAndFollowUp(slot)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class SupplementBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val relevant = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        if (!relevant) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(appContext, SupplementReminderEntryPoint::class.java)
                ep.supplementAlarmScheduler().rescheduleAllSlots()
                MartinWidgetUpdater.refreshImmediate(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
