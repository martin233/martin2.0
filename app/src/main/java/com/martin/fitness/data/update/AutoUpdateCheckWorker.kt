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
}

class AutoUpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            AutoUpdateWorkerEntryPoint::class.java
        )
        val settings = entryPoint.updatePreferences().settingsFlow.first()
        if (!settings.autoDownloadOnWifi) {
            return Result.success()
        }

        val succeeded = entryPoint.appUpdater().runBackgroundAutoUpdate()
        return if (succeeded) Result.success() else Result.retry()
    }
}
