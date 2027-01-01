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
import com.martin.fitness.ui.timer.RestTimerService

enum class LivePromotionSupportStatus {
    PROMOTED_READY,
    NEEDS_SYSTEM_TOGGLE,
    STANDARD_PRE_ANDROID_16
}

data class LiveNotificationPermissionSnapshot(
    val notificationsGranted: Boolean,
    val promotionStatus: LivePromotionSupportStatus,
    val isLivePillActivelyPromoted: Boolean = false
) {
    val isAndroid16OrAbove: Boolean
        get() = promotionStatus != LivePromotionSupportStatus.STANDARD_PRE_ANDROID_16
}

data class LivePillDiagnostics(
    val isAndroid16OrAbove: Boolean,
    val canPostPromotedNotifications: Boolean,
    val isLiveChannelEligible: Boolean,
    val hasPromotableCharacteristics: Boolean?,
    val activeFlagPromotedOngoing: Boolean?
)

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

    /**
     * Inspects `NotificationManager.activeNotifications` on API 36+ for [notificationId] and
     * checks whether SystemUI has applied `Notification.FLAG_PROMOTED_ONGOING`.
     * Returns `null` on API < 36 or if the notification is not currently active.
     */
    fun isNotificationPromoted(
        context: Context,
        notificationId: Int = RestTimerService.NOTIFICATION_ID
    ): Boolean? {
        if (Build.VERSION.SDK_INT < 36) return null
        return runCatching {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return@runCatching null
            val active = nm.activeNotifications.firstOrNull { it.id == notificationId } ?: return@runCatching null
            (active.notification.flags and Notification.FLAG_PROMOTED_ONGOING) != 0
        }.getOrNull()
    }

    fun isLiveChannelPromotionEligible(context: Context): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return true
        val channel = nm.getNotificationChannel(RestTimerService.LIVE_CHANNEL_ID) ?: return true
        return channel.importance >= NotificationManager.IMPORTANCE_LOW
    }

    fun collectDiagnostics(
        context: Context,
        postedNotification: Notification?,
        notificationId: Int = RestTimerService.NOTIFICATION_ID
    ): LivePillDiagnostics {
        val android16Plus = isAndroid16OrAbove()
        return LivePillDiagnostics(
            isAndroid16OrAbove = android16Plus,
            canPostPromotedNotifications = canPostPromotedNotifications(context),
            isLiveChannelEligible = isLiveChannelPromotionEligible(context),
            hasPromotableCharacteristics = postedNotification?.let { hasPromotableCharacteristics(it) },
            activeFlagPromotedOngoing = isNotificationPromoted(context, notificationId)
        )
    }

    fun inspect(context: Context): LiveNotificationPermissionSnapshot {
        val granted = canPostNotifications(context)
        val channelOk = isLiveChannelPromotionEligible(context)
        val promo = when {
            !isAndroid16OrAbove() -> LivePromotionSupportStatus.STANDARD_PRE_ANDROID_16
            canPostPromotedNotifications(context) && channelOk -> LivePromotionSupportStatus.PROMOTED_READY
            else -> LivePromotionSupportStatus.NEEDS_SYSTEM_TOGGLE
        }
        val activelyPromoted = if (promo == LivePromotionSupportStatus.PROMOTED_READY) {
            isNotificationPromoted(context, RestTimerService.NOTIFICATION_ID) == true
        } else {
            false
        }
        return LiveNotificationPermissionSnapshot(
            notificationsGranted = granted,
            promotionStatus = promo,
            isLivePillActivelyPromoted = activelyPromoted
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
