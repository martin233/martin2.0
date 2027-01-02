package com.martin.fitness.data.update

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.martin.fitness.MainActivity
import com.martin.fitness.R

/**
 * Dedicated notification helper for Heracles app updates on channel `heracles_app_updates`
 * (`IMPORTANCE_DEFAULT`, user-facing name `"App Updates"`), keeping all workout/rest/backup
 * channels untouched.
 */
class AutoUpdateNotificationHelper(private val context: Context) {

    fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications for new Heracles GitHub releases, download progress, and install status."
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Posts `"Heracles vX.Y.Z available"` with concise release summary, body tap to open Settings /
     * Update dialog, and `Update` + `Later` notification actions.
     */
    fun postUpdateAvailableNotification(release: AppUpdateRelease) {
        if (!canPostNotifications()) return
        ensureChannel()

        val displayTag = UpdateStatePolicy.formatDisplayTag(release.tagName)
        val summary = UpdateStatePolicy.extractReleaseSummaryLine(release.changelog)

        val openSheetIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_UPDATE_SHEET, true)
            putExtra(EXTRA_UPDATE_TAG, release.tagName)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_SHEET,
            openSheetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val updateActionIntent = Intent(context, UpdateNotificationActionReceiver::class.java).apply {
            action = UpdateNotificationActionReceiver.ACTION_START_UPDATE
            putExtra(UpdateNotificationActionReceiver.EXTRA_RELEASE_TAG, release.tagName)
            putExtra(UpdateNotificationActionReceiver.EXTRA_RELEASE_TITLE, release.title)
            putExtra(UpdateNotificationActionReceiver.EXTRA_RELEASE_CHANGELOG, release.changelog)
            putExtra(UpdateNotificationActionReceiver.EXTRA_ASSET_ID, release.assetId)
            putExtra(UpdateNotificationActionReceiver.EXTRA_ASSET_NAME, release.assetName)
            putExtra(UpdateNotificationActionReceiver.EXTRA_ASSET_SIZE, release.assetSizeBytes)
            putExtra(UpdateNotificationActionReceiver.EXTRA_DOWNLOAD_URL, release.browserDownloadUrl)
        }
        val updatePendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_ACTION_UPDATE,
            updateActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val laterActionIntent = Intent(context, UpdateNotificationActionReceiver::class.java).apply {
            action = UpdateNotificationActionReceiver.ACTION_DISMISS_LATER
            putExtra(UpdateNotificationActionReceiver.EXTRA_RELEASE_TAG, release.tagName)
        }
        val laterPendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_ACTION_LATER,
            laterActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_IRIS_BLUE)
            .setContentTitle("Heracles $displayTag available")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Update", updatePendingIntent)
            .addAction(0, "Later", laterPendingIntent)
            .build()

        notifySafely(NOTIFICATION_ID_AVAILABLE, notification)
    }

    /**
     * Builds the foreground download / install progress notification for `UpdateInstallWorker`.
     */
    fun buildDownloadProgressNotification(
        releaseTag: String,
        progressPercent: Int,
        indeterminate: Boolean,
        isInstalling: Boolean = false
    ): Notification {
        ensureChannel()
        val displayTag = UpdateStatePolicy.formatDisplayTag(releaseTag).ifBlank { "update" }
        val clamped = progressPercent.coerceIn(0, 100)
        val title = if (isInstalling) {
            "Installing Heracles $displayTag"
        } else {
            "Downloading Heracles $displayTag"
        }
        val contentText = when {
            isInstalling -> "Verifying & installing package…"
            indeterminate -> "Starting download…"
            else -> "$clamped%"
        }
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_IRIS_BLUE)
            .setContentTitle(title)
            .setContentText(contentText)
            .setProgress(100, clamped, indeterminate || isInstalling)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun updateDownloadProgressNotification(
        releaseTag: String,
        progressPercent: Int,
        indeterminate: Boolean,
        isInstalling: Boolean = false
    ) {
        if (!canPostNotifications()) return
        val notification = buildDownloadProgressNotification(
            releaseTag = releaseTag,
            progressPercent = progressPercent,
            indeterminate = indeterminate,
            isInstalling = isInstalling
        )
        notifySafely(NOTIFICATION_ID_PROGRESS, notification)
    }

    /**
     * Prompts the user to grant `"Install unknown apps"` directly for `com.martin.fitness`.
     */
    fun postInstallPermissionNeededNotification(releaseTag: String) {
        if (!canPostNotifications()) return
        ensureChannel()

        val displayTag = UpdateStatePolicy.formatDisplayTag(releaseTag).ifBlank { "update" }
        val settingsIntent = ApkInstaller.createUnknownSourcesSettingsIntent(context)
        val pendingIntent = PendingIntent.getActivity(
            context,
            REQ_UNKNOWN_SOURCES,
            settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_AMBER)
            .setContentTitle("Permission needed to install Heracles $displayTag")
            .setContentText("Tap to allow \"Install unknown apps\" for Heracles.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notifySafely(NOTIFICATION_ID_AVAILABLE, notification)
    }

    /**
     * High-priority confirmation notification when `PackageInstaller` returns
     * `STATUS_PENDING_USER_ACTION` while Heracles is in the background.
     */
    fun postUpdateReadyNotification(
        releaseTag: String,
        confirmIntent: Intent? = null
    ) {
        if (!canPostNotifications()) return
        ensureChannel()
        cancelProgressNotification()

        val displayTag = UpdateStatePolicy.formatDisplayTag(releaseTag).ifBlank { "update" }
        val targetIntent = if (confirmIntent != null) {
            Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_UPDATE_SHEET, true)
                putExtra(EXTRA_UPDATE_TAG, releaseTag)
            }
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQ_TAP_INSTALL,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_EMERALD)
            .setContentTitle("Tap to finish installing Heracles $displayTag")
            .setContentText("Verified update is ready. Tap to confirm installation.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .build()

        notifySafely(NOTIFICATION_ID_CONFIRM, notification)
    }

    /**
     * Posts a clear failure notification with a `Retry` action (and distinct copy for signature
     * conflict errors).
     */
    fun postInstallFailureNotification(
        releaseTag: String,
        message: String,
        canRetry: Boolean
    ) {
        if (!canPostNotifications()) return
        ensureChannel()
        cancelProgressNotification()

        val displayTag = UpdateStatePolicy.formatDisplayTag(releaseTag).ifBlank { "update" }
        val openSheetIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_UPDATE_SHEET, true)
            putExtra(EXTRA_UPDATE_TAG, releaseTag)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_SHEET,
            openSheetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_ROSE)
            .setContentTitle("Heracles $displayTag update failed")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (canRetry) {
            val retryIntent = Intent(context, UpdateNotificationActionReceiver::class.java).apply {
                action = UpdateNotificationActionReceiver.ACTION_RETRY_UPDATE
                putExtra(UpdateNotificationActionReceiver.EXTRA_RELEASE_TAG, releaseTag)
            }
            val retryPendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_ACTION_RETRY,
                retryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Retry", retryPendingIntent)
        }

        notifySafely(NOTIFICATION_ID_RESULT, builder.build())
    }

    /**
     * Crisp post-update confirmation fired on `MY_PACKAGE_REPLACED`.
     */
    fun postUpdatedConfirmationNotification(versionName: String) {
        if (!canPostNotifications()) return
        ensureChannel()

        val displayTag = UpdateStatePolicy.formatDisplayTag(versionName)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_AFTER_UPDATE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_EMERALD)
            .setContentTitle("Heracles updated to $displayTag")
            .setContentText("Tap to open Heracles.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        notifySafely(NOTIFICATION_ID_RESULT, notification)
    }

    fun cancelUpdateAvailableNotification() {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_AVAILABLE) }
    }

    fun cancelProgressNotification() {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_PROGRESS) }
    }

    fun cancelUpdateReadyNotification() {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_CONFIRM) }
    }

    fun cancelAllUpdateNotifications() {
        val mgr = NotificationManagerCompat.from(context)
        runCatching { mgr.cancel(NOTIFICATION_ID_AVAILABLE) }
        runCatching { mgr.cancel(NOTIFICATION_ID_PROGRESS) }
        runCatching { mgr.cancel(NOTIFICATION_ID_CONFIRM) }
        runCatching { mgr.cancel(NOTIFICATION_ID_RESULT) }
    }

    private fun notifySafely(notificationId: Int, notification: Notification) {
        if (!canPostNotifications()) return
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently on Android 13+; safely skip posting
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val CHANNEL_ID = "heracles_app_updates"
        const val NOTIFICATION_ID_AVAILABLE = 4401
        const val NOTIFICATION_ID_PROGRESS = 4402
        const val NOTIFICATION_ID_CONFIRM = 4403
        const val NOTIFICATION_ID_RESULT = 4404

        private const val REQ_OPEN_SHEET = 4410
        private const val REQ_ACTION_UPDATE = 4411
        private const val REQ_ACTION_LATER = 4412
        private const val REQ_ACTION_RETRY = 4413
        private const val REQ_TAP_INSTALL = 4414
        private const val REQ_UNKNOWN_SOURCES = 4415
        private const val REQ_OPEN_AFTER_UPDATE = 4416

        private const val ACCENT_IRIS_BLUE = 0xFF1A8CFF.toInt()
        private const val ACCENT_EMERALD = 0xFF30D158.toInt()
        private const val ACCENT_AMBER = 0xFFFF9F0A.toInt()
        private const val ACCENT_ROSE = 0xFFFF453A.toInt()

        const val EXTRA_OPEN_UPDATE_SHEET = "com.martin.fitness.extra.OPEN_UPDATE_SHEET"
        const val EXTRA_UPDATE_TAG = "com.martin.fitness.extra.UPDATE_TAG"
    }
}
