package com.martin.fitness.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Cleans up cached update APKs after the app updates itself (MY_PACKAGE_REPLACED)
 * and keeps the periodic background WorkManager update schedule in sync after reboot/update.
 */
class UpdateCleanupBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(
                    appContext,
                    UpdateReceiverEntryPoint::class.java
                )
                if (action == Intent.ACTION_MY_PACKAGE_REPLACED) {
                    ep.appUpdater().clearAllCachedApks()
                    ep.updateNotificationHelper().cancelUpdateReadyNotification()
                }
                ep.autoUpdateScheduler().syncSchedule(replaceExisting = false)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
