package com.martin.fitness.data.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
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
            autoDownloadOnWifi = settings.autoDownloadOnWifi,
            replaceExisting = replaceExisting
        )
    }

    fun applySchedule(autoDownloadOnWifi: Boolean, replaceExisting: Boolean = true) {
        val workManager = WorkManager.getInstance(context)
        if (!autoDownloadOnWifi) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<AutoUpdateCheckWorker>(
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
        workManager.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, policy, request)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "martin_auto_update_check"
        private const val REPEAT_INTERVAL_HOURS = 12L
    }
}
