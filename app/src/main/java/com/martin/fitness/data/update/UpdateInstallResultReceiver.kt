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

/**
 * Explicit `PackageInstaller.Session.commit(...)` result receiver with ColorOS / Android 14–17
 * resilient fallback handling.
 */
class UpdateInstallResultReceiver : BroadcastReceiver() {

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

        when (val outcome = UpdateStatePolicy.classifyPackageInstallerStatus(status, statusMessage)) {
            UpdateStatePolicy.PackageInstallerOutcome.PendingUserAction -> {
                notificationHelper.cancelProgressNotification()
                val confirmIntent = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_INTENT,
                    Intent::class.java
                )
                updater.onInstallPendingUserAction(apkPath = apkPath)

                // Always post the tap-to-finish confirmation notification on STATUS_PENDING_USER_ACTION
                // (auto-cancelled on STATUS_SUCCESS / MY_PACKAGE_REPLACED) so Android 14–17 / ColorOS
                // silent Background Activity Launch drops can never strand the user.
                notificationHelper.postUpdateReadyNotification(
                    releaseTag = releaseTag,
                    confirmIntent = confirmIntent
                )

                if (confirmIntent != null && AppForegroundTracker.isForeground) {
                    val launched = runCatching {
                        val launchIntent = Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        appContext.startActivity(launchIntent)
                    }.isSuccess
                    if (!launched) {
                        Log.w(TAG, "Foreground confirmation launch blocked; tap-to-finish notification remains active.")
                    }
                }
            }

            UpdateStatePolicy.PackageInstallerOutcome.Success -> {
                notificationHelper.cancelProgressNotification()
                notificationHelper.cancelUpdateReadyNotification()
                notificationHelper.cancelUpdateAvailableNotification()
                updater.clearAllCachedApks()
                updater.onInstallSuccess()
            }

            is UpdateStatePolicy.PackageInstallerOutcome.Failure -> {
                Log.w(TAG, "PackageInstaller failed (status=$status, msg=$statusMessage)")
                if (sessionId >= 0) {
                    runCatching { appContext.packageManager.packageInstaller.abandonSession(sessionId) }
                }
                if (outcome.deleteCachedApk) {
                    if (!apkPath.isNullOrBlank()) {
                        runCatching { File(apkPath).delete() }
                    }
                    updater.clearAllCachedApks()
                }
                updater.onInstallFailed(
                    message = outcome.friendlyMessage,
                    apkPath = apkPath,
                    keepCachedApk = !outcome.deleteCachedApk
                )
                notificationHelper.postInstallFailureNotification(
                    releaseTag = releaseTag,
                    message = outcome.friendlyMessage,
                    canRetry = outcome.isRetryable
                )
            }
        }
    }

    companion object {
        private const val TAG = "UpdateInstallResult"
        const val ACTION_INSTALL_RESULT = "com.martin.fitness.action.UPDATE_INSTALL_RESULT"
        const val EXTRA_RELEASE_TAG = "com.martin.fitness.extra.RELEASE_TAG"
        const val EXTRA_APK_PATH = "com.martin.fitness.extra.APK_PATH"
        const val EXTRA_SESSION_ID = "com.martin.fitness.extra.SESSION_ID"
    }
}
