package com.martin.fitness.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.martin.fitness.BuildConfig
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Internal (`exported="false"`) post-update confirmation receiver triggered by Android on
 * `MY_PACKAGE_REPLACED`. Purges cached APK files, clears lingering update progress notifications,
 * posts `"Heracles updated to vX.Y.Z"`, and resyncs periodic release checking.
 */
class PackageReplacedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(
                    appContext,
                    UpdateReceiverEntryPoint::class.java
                )
                ep.appUpdater().clearAllCachedApks()
                ep.updateNotificationHelper().cancelAllUpdateNotifications()
                ep.updateNotificationHelper().postUpdatedConfirmationNotification(BuildConfig.VERSION_NAME)
                ep.autoUpdateScheduler().syncSchedule(replaceExisting = false)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
