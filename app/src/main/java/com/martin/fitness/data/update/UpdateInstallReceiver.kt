package com.martin.fitness.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import androidx.core.content.IntentCompat
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.File

@EntryPoint
@InstallIn(SingletonComponent::class)
interface UpdateReceiverEntryPoint {
    fun appUpdater(): AppUpdater
    fun updateNotificationHelper(): AutoUpdateNotificationHelper
    fun autoUpdateScheduler(): AutoUpdateScheduler
}

class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val releaseTag = intent.getStringExtra(EXTRA_RELEASE_TAG).orEmpty()
        val apkPath = intent.getStringExtra(EXTRA_APK_PATH)
        val sessionId = intent.getIntExtra(
            PackageInstaller.EXTRA_SESSION_ID,
            intent.getIntExtra(EXTRA_SESSION_ID, -1)
        )

        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            UpdateReceiverEntryPoint::class.java
        )
        val updater = entryPoint.appUpdater()
        val notificationHelper = entryPoint.updateNotificationHelper()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Safeguard 1: Keep cached APK intact so canceling the prompt allows instant retry.
                val confirmIntent = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_INTENT,
                    Intent::class.java
                )
                updater.onInstallPendingUserAction(apkPath = apkPath)

                if (confirmIntent == null) {
                    notificationHelper.postUpdateReadyNotification(
                        releaseTag = releaseTag,
                        confirmIntent = null
                    )
                    return
                }

                // Safeguard 2: Guard foreground launch with try/catch and fall back to notification if blocked.
                if (AppForegroundTracker.isForeground) {
                    val launched = runCatching {
                        val launchIntent = Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        appContext.startActivity(launchIntent)
                    }.isSuccess
                    if (!launched) {
                        Log.w(TAG, "Foreground confirmation launch blocked; falling back to notification.")
                        notificationHelper.postUpdateReadyNotification(
                            releaseTag = releaseTag,
                            confirmIntent = confirmIntent
                        )
                    }
                } else {
                    notificationHelper.postUpdateReadyNotification(
                        releaseTag = releaseTag,
                        confirmIntent = confirmIntent
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                // Wipe cached APKs only on confirmed success (MY_PACKAGE_REPLACED also cleans up).
                notificationHelper.cancelUpdateReadyNotification()
                updater.clearAllCachedApks()
                updater.onInstallSuccess()
            }

            else -> {
                Log.w(TAG, "PackageInstaller failed (status=$status, msg=$statusMessage)")
                if (sessionId >= 0) {
                    runCatching { appContext.packageManager.packageInstaller.abandonSession(sessionId) }
                }
                if (status == PackageInstaller.STATUS_FAILURE_INVALID && !apkPath.isNullOrBlank()) {
                    runCatching { File(apkPath).delete() }
                }
                val friendly = UpdateStatePolicy.mapPackageInstallerFailure(status, statusMessage)
                updater.onInstallFailed(
                    message = friendly,
                    apkPath = apkPath,
                    keepCachedApk = status != PackageInstaller.STATUS_FAILURE_INVALID
                )
            }
        }
    }

    companion object {
        private const val TAG = "UpdateInstallReceiver"
        const val ACTION_INSTALL_RESULT = "com.martin.fitness.action.UPDATE_INSTALL_RESULT"
        const val EXTRA_RELEASE_TAG = "com.martin.fitness.extra.RELEASE_TAG"
        const val EXTRA_APK_PATH = "com.martin.fitness.extra.APK_PATH"
        const val EXTRA_SESSION_ID = "com.martin.fitness.extra.SESSION_ID"
    }
}
