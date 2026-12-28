package com.martin.fitness.ui.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles the "Still Training (+Xm)" notification action: dismisses the reminder notification,
 * advances ONLY `reminderAnchorEpochMs` (never inflating `lastSetLoggedEpochMs`), and reschedules
 * WorkManager for `+timeoutMinutes`.
 */
class WorkoutReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != UnfinishedWorkoutReminderScheduler.ACTION_STILL_TRAINING) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    WorkoutReminderEntryPoint::class.java
                )
                entryPoint.reminderScheduler().onWorkoutActivityAnchor()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
