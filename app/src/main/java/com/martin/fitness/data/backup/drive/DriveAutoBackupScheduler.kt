package com.martin.fitness.data.backup.drive

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class DriveAutoBackupScheduler(
    private val context: Context,
    private val preferences: DriveBackupPreferences
) {
    suspend fun syncSchedule(replaceExisting: Boolean = false) {
        val settings = preferences.currentSettings()
        applySchedule(
            enabled = settings.driveConnected && settings.autoBackupOnWifiEnabled,
            replaceExisting = replaceExisting
        )
    }

    fun applySchedule(enabled: Boolean, replaceExisting: Boolean = false) {
        val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        if (!enabled) {
            wm.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<DriveAutoBackupWorker>(24L, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        val policy = if (replaceExisting) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }
        wm.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, policy, request)
    }

    fun cancelSchedule() {
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME) }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "heracles_drive_auto_backup_24h"
    }
}
