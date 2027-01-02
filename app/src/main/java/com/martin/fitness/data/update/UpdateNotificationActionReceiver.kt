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
 * Handles internal (`exported="false"`) notification action buttons (`Update`, `Later`, `Retry`).
 */
class UpdateNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            UpdateReceiverEntryPoint::class.java
        )
        val notificationHelper = entryPoint.updateNotificationHelper()
        val scheduler = entryPoint.autoUpdateScheduler()
        val updater = entryPoint.appUpdater()

        when (action) {
            ACTION_START_UPDATE, ACTION_RETRY_UPDATE -> {
                notificationHelper.cancelUpdateAvailableNotification()
                notificationHelper.cancelUpdateReadyNotification()
                val tag = intent.getStringExtra(EXTRA_RELEASE_TAG).orEmpty().trim()
                val url = intent.getStringExtra(EXTRA_DOWNLOAD_URL).orEmpty().trim()
                val assetId = intent.getLongExtra(EXTRA_ASSET_ID, 0L)
                val release = if (tag.isNotEmpty() && (url.isNotEmpty() || assetId > 0L)) {
                    AppUpdateRelease(
                        tagName = tag,
                        title = intent.getStringExtra(EXTRA_RELEASE_TITLE).orEmpty().ifBlank { tag },
                        changelog = intent.getStringExtra(EXTRA_RELEASE_CHANGELOG).orEmpty(),
                        assetId = assetId,
                        assetName = intent.getStringExtra(EXTRA_ASSET_NAME).orEmpty().ifBlank { "app-release.apk" },
                        assetSizeBytes = intent.getLongExtra(EXTRA_ASSET_SIZE, 0L),
                        browserDownloadUrl = url
                    )
                } else {
                    updater.getLastKnownRelease()
                }
                scheduler.enqueueOneTapInstall(release)
            }

            ACTION_DISMISS_LATER -> {
                notificationHelper.cancelUpdateAvailableNotification()
                val tag = intent.getStringExtra(EXTRA_RELEASE_TAG).orEmpty().trim()
                if (tag.isNotEmpty()) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            updater.markVersionNotified(tag)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_START_UPDATE = "com.martin.fitness.action.UPDATE_START"
        const val ACTION_RETRY_UPDATE = "com.martin.fitness.action.UPDATE_RETRY"
        const val ACTION_DISMISS_LATER = "com.martin.fitness.action.UPDATE_DISMISS_LATER"

        const val EXTRA_RELEASE_TAG = "extra_release_tag"
        const val EXTRA_RELEASE_TITLE = "extra_release_title"
        const val EXTRA_RELEASE_CHANGELOG = "extra_release_changelog"
        const val EXTRA_ASSET_ID = "extra_asset_id"
        const val EXTRA_ASSET_NAME = "extra_asset_name"
        const val EXTRA_ASSET_SIZE = "extra_asset_size"
        const val EXTRA_DOWNLOAD_URL = "extra_download_url"
    }
}
