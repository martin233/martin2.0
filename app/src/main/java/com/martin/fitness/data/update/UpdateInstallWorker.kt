package com.martin.fitness.data.update

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors

/**
 * Foreground-backed one-time `WorkManager` job triggered by either the notification's `Update` /
 * `Retry` action or the manual `Update` button in Settings / Update sheet.
 *
 * Downloads the verified `.apk` into app cache with live `0–100%` progress, validates non-empty
 * size + `PK` zip header + package/version/signer, and streams directly into
 * `PackageInstaller.Session`.
 */
class UpdateInstallWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            AutoUpdateWorkerEntryPoint::class.java
        )
        val updater = entryPoint.appUpdater()
        val notificationHelper = entryPoint.updateNotificationHelper()

        val inputRelease = parseReleaseFromInputData()
        val tagHint = inputRelease?.tagName
            ?: inputData.getString(KEY_RELEASE_TAG).orEmpty()

        // 1. Verify "Install unknown apps" permission before downloading
        if (!ApkInstaller.canRequestPackageInstalls(applicationContext)) {
            notificationHelper.cancelProgressNotification()
            notificationHelper.postInstallPermissionNeededNotification(tagHint)
            if (AppForegroundTracker.isForeground) {
                ApkInstaller.openUnknownSourcesSettings(applicationContext)
            }
            return Result.success()
        }

        // 2. Promote worker to foreground with live download progress notification
        trySetForegroundSafely(
            notificationHelper = notificationHelper,
            releaseTag = tagHint,
            progressPercent = 0,
            indeterminate = true,
            isInstalling = false
        )

        val outcome = updater.downloadAndCommitPackageInstaller(
            explicitRelease = inputRelease,
            onProgress = { tag, percent, isInstalling ->
                notificationHelper.updateDownloadProgressNotification(
                    releaseTag = tag,
                    progressPercent = percent,
                    indeterminate = percent <= 0 && !isInstalling,
                    isInstalling = isInstalling
                )
            }
        )

        return when (outcome) {
            is OneTapUpdateOutcome.SessionCommitted -> {
                // Keep progress notification briefly until UpdateInstallResultReceiver replaces/cancels it
                Result.success()
            }
            is OneTapUpdateOutcome.PermissionRequired -> {
                notificationHelper.cancelProgressNotification()
                notificationHelper.postInstallPermissionNeededNotification(outcome.releaseTag)
                Result.success()
            }
            is OneTapUpdateOutcome.AlreadyUpToDate -> {
                notificationHelper.cancelProgressNotification()
                Result.success()
            }
            is OneTapUpdateOutcome.Failed -> {
                notificationHelper.postInstallFailureNotification(
                    releaseTag = outcome.releaseTag,
                    message = outcome.message,
                    canRetry = outcome.canRetry
                )
                Result.failure()
            }
        }
    }

    private suspend fun trySetForegroundSafely(
        notificationHelper: AutoUpdateNotificationHelper,
        releaseTag: String,
        progressPercent: Int,
        indeterminate: Boolean,
        isInstalling: Boolean
    ) {
        val notification = notificationHelper.buildDownloadProgressNotification(
            releaseTag = releaseTag,
            progressPercent = progressPercent,
            indeterminate = indeterminate,
            isInstalling = isInstalling
        )
        val foregroundInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                AutoUpdateNotificationHelper.NOTIFICATION_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(
                AutoUpdateNotificationHelper.NOTIFICATION_ID_PROGRESS,
                notification
            )
        }
        try {
            setForeground(foregroundInfo)
        } catch (e: Throwable) {
            // Fall back to regular progress notification if OEM blocks background FGS promotion
            Log.w(TAG, "Unable to promote UpdateInstallWorker to foreground: ${e.message}")
            notificationHelper.updateDownloadProgressNotification(
                releaseTag = releaseTag,
                progressPercent = progressPercent,
                indeterminate = indeterminate,
                isInstalling = isInstalling
            )
        }
    }

    private fun parseReleaseFromInputData(): AppUpdateRelease? {
        val tag = inputData.getString(KEY_RELEASE_TAG).orEmpty().trim()
        val url = inputData.getString(KEY_DOWNLOAD_URL).orEmpty().trim()
        val assetId = inputData.getLong(KEY_ASSET_ID, 0L)
        if (tag.isEmpty() || (url.isEmpty() && assetId <= 0L)) return null
        return AppUpdateRelease(
            tagName = tag,
            title = inputData.getString(KEY_RELEASE_TITLE).orEmpty().ifBlank { tag },
            changelog = inputData.getString(KEY_RELEASE_CHANGELOG).orEmpty(),
            assetId = assetId,
            assetName = inputData.getString(KEY_ASSET_NAME).orEmpty().ifBlank { "app-release.apk" },
            assetSizeBytes = inputData.getLong(KEY_ASSET_SIZE, 0L),
            browserDownloadUrl = url
        )
    }

    companion object {
        private const val TAG = "UpdateInstallWorker"
        const val KEY_RELEASE_TAG = "release_tag"
        const val KEY_RELEASE_TITLE = "release_title"
        const val KEY_RELEASE_CHANGELOG = "release_changelog"
        const val KEY_ASSET_ID = "asset_id"
        const val KEY_ASSET_NAME = "asset_name"
        const val KEY_ASSET_SIZE = "asset_size"
        const val KEY_DOWNLOAD_URL = "download_url"
    }
}
