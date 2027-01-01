package com.martin.fitness.data.backup.drive

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DriveAutoBackupEntryPoint {
    fun driveBackupPreferences(): DriveBackupPreferences
    fun driveBackupManager(): DriveBackupManager
}

/**
 * Pure, unit-testable mapping from a background [DriveOperationOutcome] to a WorkManager
 * [ListenableWorker.Result]:
 * - `ResolutionRequired` -> `Result.failure()` (never loops retries since WorkManager cannot show consent UI)
 * - `TransientFailure` -> `Result.retry()` while `runAttemptCount < MAX_RETRY_ATTEMPTS`, then `Result.failure()`
 * - `PermanentFailure` -> `Result.failure()`
 */
object DriveAutoBackupPolicy {
    const val MAX_RETRY_ATTEMPTS = 3

    fun mapOutcomeToWorkResult(
        outcome: DriveOperationOutcome<*>,
        runAttemptCount: Int
    ): ListenableWorker.Result = when (outcome) {
        is DriveOperationOutcome.Success -> ListenableWorker.Result.success()
        is DriveOperationOutcome.ResolutionRequired -> ListenableWorker.Result.failure()
        is DriveOperationOutcome.TransientFailure ->
            if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                ListenableWorker.Result.retry()
            } else {
                ListenableWorker.Result.failure()
            }
        is DriveOperationOutcome.PermanentFailure -> ListenableWorker.Result.failure()
    }
}

/**
 * Standard `(Context, WorkerParameters)` WorkManager worker resolving dependencies via Hilt
 * `@EntryPoint` (no custom `HiltWorkerFactory` required).
 */
class DriveAutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            DriveAutoBackupEntryPoint::class.java
        )
        val prefs = entryPoint.driveBackupPreferences()
        val settings = prefs.currentSettings()
        if (!settings.driveConnected || !settings.autoBackupOnWifiEnabled) {
            return Result.success()
        }

        val outcome = entryPoint.driveBackupManager().backupNow(fromBackgroundWorker = true)
        return DriveAutoBackupPolicy.mapOutcomeToWorkResult(
            outcome = outcome,
            runAttemptCount = runAttemptCount
        )
    }
}
