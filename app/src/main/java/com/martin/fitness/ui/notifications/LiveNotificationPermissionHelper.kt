package com.martin.fitness.ui.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

enum class LivePromotionSupportStatus {
    PROMOTED_READY,
    NEEDS_SYSTEM_TOGGLE,
    STANDARD_PRE_ANDROID_16
}

data class LiveNotificationPermissionSnapshot(
    val notificationsGranted: Boolean,
    val promotionStatus: LivePromotionSupportStatus
) {
    val isAndroid16OrAbove: Boolean
        get() = promotionStatus != LivePromotionSupportStatus.STANDARD_PRE_ANDROID_16
}

object LiveNotificationPermissionHelper {

    fun isAndroid16OrAbove(): Boolean = Build.VERSION.SDK_INT >= 36

    fun canPostNotifications(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (!isAndroid16OrAbove()) return false
        return runCatching {
            NotificationManagerCompat.from(context).canPostPromotedNotifications()
        }.getOrElse {
            runCatching {
                val nm = context.getSystemService(NotificationManager::class.java)
                if (Build.VERSION.SDK_INT >= 36 && nm != null) {
                    nm.canPostPromotedNotifications()
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    fun hasPromotableCharacteristics(notification: Notification): Boolean? {
        if (!isAndroid16OrAbove()) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= 36) {
                notification.hasPromotableCharacteristics()
            } else {
                null
            }
        }.getOrNull()
    }

    fun inspect(context: Context): LiveNotificationPermissionSnapshot {
        val granted = canPostNotifications(context)
        val promo = when {
            !isAndroid16OrAbove() -> LivePromotionSupportStatus.STANDARD_PRE_ANDROID_16
            canPostPromotedNotifications(context) -> LivePromotionSupportStatus.PROMOTED_READY
            else -> LivePromotionSupportStatus.NEEDS_SYSTEM_TOGGLE
        }
        return LiveNotificationPermissionSnapshot(
            notificationsGranted = granted,
            promotionStatus = promo
        )
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openPromotionSettings(context: Context) {
        if (isAndroid16OrAbove()) {
            val promoIntent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(promoIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall back to standard app notification settings on OEM ROMs without dedicated activity
            } catch (_: Exception) {
                // Fall back cleanly
            }
        }
        openAppNotificationSettings(context)
    }
}
