package com.martin.fitness.data.update

import android.Manifest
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
 * Dedicated high-priority notification helper for background-downloaded updates
 * that require a 1-tap user confirmation to finish installing (zero re-downloading).
 */
class AutoUpdateNotificationHelper(private val context: Context) {

    fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a new Heracles release APK is verified and ready to install."
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Posts "Update vX.Y.Z Ready — Tap to Install".
     * If [confirmIntent] is provided (from PackageInstaller STATUS_PENDING_USER_ACTION),
     * tapping the notification launches the system install dialog directly.
     * Otherwise, tapping opens MainActivity directly to the Update sheet with the cached APK ready.
     */
    fun postUpdateReadyNotification(
        releaseTag: String,
        confirmIntent: Intent? = null
    ) {
        if (!canPostNotifications()) return
        ensureChannel()

        val displayTag = if (releaseTag.startsWith("v", ignoreCase = true)) releaseTag else "v$releaseTag"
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
            .setContentTitle("Update $displayTag Ready — Tap to Install")
            .setContentText("Verified APK downloaded in background. Tap to finish installing.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently on Android 13+; safely skip posting
        }
    }

    fun cancelUpdateReadyNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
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
        const val CHANNEL_ID = "martin_app_update_channel"
        const val NOTIFICATION_ID = 4401
        private const val REQ_TAP_INSTALL = 4402
        const val EXTRA_OPEN_UPDATE_SHEET = "com.martin.fitness.extra.OPEN_UPDATE_SHEET"
        const val EXTRA_UPDATE_TAG = "com.martin.fitness.extra.UPDATE_TAG"
    }
}
