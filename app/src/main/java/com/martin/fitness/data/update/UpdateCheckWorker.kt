package com.martin.fitness.data.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoUpdateWorkerEntryPoint {
    fun appUpdater(): AppUpdater
    fun updatePreferences(): UpdatePreferences
    fun updateNotificationHelper(): AutoUpdateNotificationHelper
}

/**
 * Periodic `WorkManager` job (12h, `NetworkType.CONNECTED`) checking GitHub Releases for newer
 * versions and notifying the user once per new release tag (`lastNotifiedVersionTag`).
 */
class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            AutoUpdateWorkerEntryPoint::class.java
        )
        val settings = entryPoint.updatePreferences().settingsFlow.first()
        if (!settings.autoCheckUpdatesEnabled) {
            return Result.success()
        }

        val succeeded = entryPoint.appUpdater().runBackgroundReleaseCheck()
        return if (succeeded) Result.success() else Result.retry()
    }
}
