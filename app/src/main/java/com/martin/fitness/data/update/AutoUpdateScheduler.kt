package com.martin.fitness.data.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class AutoUpdateScheduler(
    private val context: Context,
    private val updatePreferences: UpdatePreferences
) {

    suspend fun syncSchedule(replaceExisting: Boolean = false) {
        val settings = updatePreferences.settingsFlow.first()
        applySchedule(
            autoCheckEnabled = settings.autoCheckUpdatesEnabled,
            replaceExisting = replaceExisting
        )
    }

    fun applySchedule(autoCheckEnabled: Boolean, replaceExisting: Boolean = true) {
        val workManager = WorkManager.getInstance(context)
        // Cancel legacy worker name if upgrading from older versions
        workManager.cancelUniqueWork(LEGACY_UNIQUE_WORK_NAME)
        if (!autoCheckEnabled) {
            workManager.cancelUniqueWork(UNIQUE_CHECK_WORK_NAME)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            REPEAT_INTERVAL_HOURS,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        val policy = if (replaceExisting) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }
        workManager.enqueueUniquePeriodicWork(UNIQUE_CHECK_WORK_NAME, policy, request)
    }

    /**
     * Enqueues the shared foreground-backed `UpdateInstallWorker` for both 1-tap notification
     * updates and manual Settings / Update-sheet installs.
     */
    fun enqueueOneTapInstall(release: AppUpdateRelease? = null) {
        val dataBuilder = Data.Builder()
        if (release != null) {
            dataBuilder
                .putString(UpdateInstallWorker.KEY_RELEASE_TAG, release.tagName)
                .putString(UpdateInstallWorker.KEY_RELEASE_TITLE, release.title)
                .putString(UpdateInstallWorker.KEY_RELEASE_CHANGELOG, release.changelog)
                .putLong(UpdateInstallWorker.KEY_ASSET_ID, release.assetId)
                .putString(UpdateInstallWorker.KEY_ASSET_NAME, release.assetName)
                .putLong(UpdateInstallWorker.KEY_ASSET_SIZE, release.assetSizeBytes)
                .putString(UpdateInstallWorker.KEY_DOWNLOAD_URL, release.browserDownloadUrl)
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<UpdateInstallWorker>()
            .setInputData(dataBuilder.build())
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(UNIQUE_INSTALL_WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    companion object {
        const val UNIQUE_CHECK_WORK_NAME = "heracles_update_check"
        const val UNIQUE_INSTALL_WORK_NAME = "heracles_update_install"
        private const val LEGACY_UNIQUE_WORK_NAME = "martin_auto_update_check"
        private const val REPEAT_INTERVAL_HOURS = 12L
    }
}
