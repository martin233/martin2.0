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
 * Keeps the periodic background WorkManager update check schedule in sync after device reboot.
 * Post-update cleanup & confirmation for `MY_PACKAGE_REPLACED` is handled by internal
 * [PackageReplacedReceiver].
 */
class UpdateCleanupBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(
                    appContext,
                    UpdateReceiverEntryPoint::class.java
                )
                ep.appUpdater().clearAllCachedApks()
                ep.autoUpdateScheduler().syncSchedule(replaceExisting = false)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
