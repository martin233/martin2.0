package com.martin.fitness.data.backup.drive

import android.app.PendingIntent
import com.martin.fitness.data.backup.BackupManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface DriveOperationOutcome<out T> {
    data class Success<T>(val data: T, val message: String) : DriveOperationOutcome<T>
    data class ResolutionRequired(val pendingIntent: PendingIntent?) : DriveOperationOutcome<Nothing>
    data class TransientFailure(val message: String) : DriveOperationOutcome<Nothing>
    data class PermanentFailure(val message: String) : DriveOperationOutcome<Nothing>
}

/**
 * Pure, testable token-refresh executor for Google Drive REST calls:
 * - Attempts the operation with an initial access token (either freshly granted by consent or
 *   fetched silently with optional account pinning).
 * - On HTTP `401 Unauthorized`, clears the stale token via `clearToken(...)` ONCE, silently
 *   re-authorizes ONCE, and retries the operation.
 * - Never loops on repeated 401s or interactive `ResolutionRequired`.
 */
object DriveTokenRetryExecutor {

    suspend fun <T> execute(
        tokenProvider: DriveTokenProvider,
        pinnedAccountEmail: String?,
        explicitAccessToken: String? = null,
        onTokenUsed: ((String) -> Unit)? = null,
        onAccountResolved: (suspend (String) -> Unit)? = null,
        operation: suspend (accessToken: String) -> DriveApiResult<T>
    ): DriveOperationOutcome<T> {
        val initialToken: String = if (!explicitAccessToken.isNullOrBlank()) {
            explicitAccessToken
        } else {
            when (val auth = tokenProvider.authorizeSilently(accountEmail = pinnedAccountEmail)) {
                is DriveAuthOutcome.Authorized -> {
                    auth.accountEmail?.let { onAccountResolved?.invoke(it) }
                    auth.accessToken
                }

                is DriveAuthOutcome.ResolutionRequired ->
                    return DriveOperationOutcome.ResolutionRequired(auth.pendingIntent)

                is DriveAuthOutcome.Failed ->
                    return if (auth.isTransient) {
                        DriveOperationOutcome.TransientFailure(auth.message)
                    } else {
                        DriveOperationOutcome.PermanentFailure(auth.message)
                    }
            }
        }

        onTokenUsed?.invoke(initialToken)
        return when (val first = operation(initialToken)) {
            is DriveApiResult.Success -> DriveOperationOutcome.Success(first.data, "")
            is DriveApiResult.TransientError -> DriveOperationOutcome.TransientFailure(first.message)
            is DriveApiResult.PermanentError -> DriveOperationOutcome.PermanentFailure(first.message)
            is DriveApiResult.Unauthorized401 -> {
                tokenProvider.clearToken(initialToken)
                when (val retryAuth = tokenProvider.authorizeSilently(accountEmail = pinnedAccountEmail)) {
                    is DriveAuthOutcome.Authorized -> {
                        retryAuth.accountEmail?.let { onAccountResolved?.invoke(it) }
                        onTokenUsed?.invoke(retryAuth.accessToken)
                        when (val second = operation(retryAuth.accessToken)) {
                            is DriveApiResult.Success -> DriveOperationOutcome.Success(second.data, "")
                            is DriveApiResult.Unauthorized401 ->
                                DriveOperationOutcome.ResolutionRequired(null)
                            is DriveApiResult.TransientError ->
                                DriveOperationOutcome.TransientFailure(second.message)
                            is DriveApiResult.PermanentError ->
                                DriveOperationOutcome.PermanentFailure(second.message)
                        }
                    }

                    is DriveAuthOutcome.ResolutionRequired ->
                        DriveOperationOutcome.ResolutionRequired(retryAuth.pendingIntent)

                    is DriveAuthOutcome.Failed ->
                        if (retryAuth.isTransient) {
                            DriveOperationOutcome.TransientFailure(retryAuth.message)
                        } else {
                            DriveOperationOutcome.PermanentFailure(retryAuth.message)
                        }
                }
            }
        }
    }
}

/**
 * Coordinates Google Play Services authorization, OkHttp Drive REST v3 (`appDataFolder`),
 * Room v7 transactional backup/restore, and DataStore non-sensitive sync metadata.
 *
 * Guardrail 3: Serializes `backupNow`, `restoreSnapshot`, and `disconnect` via [syncMutex] so
 * manual Settings actions and background `DriveAutoBackupWorker` never overlap or race a restore.
 */
class DriveBackupManager(
    private val tokenProvider: DriveTokenProvider,
    private val driveClient: GoogleDriveBackupClient,
    private val backupManager: BackupManager,
    private val preferences: DriveBackupPreferences,
    private val autoBackupScheduler: DriveAutoBackupScheduler
) {
    private val syncMutex = Mutex()

    @Volatile
    private var lastAccessTokenInMemory: String? = null

    val settingsFlow: Flow<DriveBackupSettings> = preferences.settingsFlow

    /**
     * Initiates Google Drive connection. Omits account pinning on initial Connect so multi-account
     * devices can pick the desired Google account cleanly.
     */
    suspend fun connect(): DriveOperationOutcome<Unit> {
        return when (val auth = tokenProvider.authorizeSilently(accountEmail = null)) {
            is DriveAuthOutcome.Authorized -> completeConnect(auth.accessToken, auth.accountEmail)
            is DriveAuthOutcome.ResolutionRequired -> DriveOperationOutcome.ResolutionRequired(auth.pendingIntent)
            is DriveAuthOutcome.Failed -> if (auth.isTransient) {
                DriveOperationOutcome.TransientFailure(auth.message)
            } else {
                DriveOperationOutcome.PermanentFailure(auth.message)
            }
        }
    }

    suspend fun completeConnect(
        accessToken: String,
        accountEmail: String?
    ): DriveOperationOutcome<Unit> = syncMutex.withLock {
        lastAccessTokenInMemory = accessToken
        val resolvedEmail = accountEmail?.takeIf { it.isNotBlank() }
            ?: try {
                driveClient.fetchAccountEmail(accessToken)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                null
            }
        preferences.markConnected(
            accountEmail = resolvedEmail,
            clearEmailIfNull = resolvedEmail.isNullOrBlank()
        )
        DriveOperationOutcome.Success(
            data = Unit,
            message = if (!resolvedEmail.isNullOrBlank()) {
                "Connected to Google Drive ($resolvedEmail)."
            } else {
                "Connected to Google Drive."
            }
        )
    }

    /**
     * Exports local Room v7 + ThemeSettings JSON, uploads to `appDataFolder`, and prunes older
     * cloud snapshots beyond the newest 7.
     */
    suspend fun backupNow(
        explicitAccessToken: String? = null,
        fromBackgroundWorker: Boolean = false
    ): DriveOperationOutcome<DriveFileMetadata> = syncMutex.withLock {
        val current = preferences.currentSettings()
        if (fromBackgroundWorker && (!current.driveConnected || !current.autoBackupOnWifiEnabled)) {
            return@withLock DriveOperationOutcome.PermanentFailure("Auto-backup disabled.")
        }

        val exported = backupManager.exportToJsonString(prettyPrint = false).getOrElse { err ->
            val msg = "Backup export failed: ${err.message ?: "unknown error"}"
            preferences.recordBackupStatus(msg)
            return@withLock DriveOperationOutcome.PermanentFailure(msg)
        }

        val pinnedEmail = current.driveAccountEmail.takeIf { it.isNotBlank() }
        val nowMs = System.currentTimeMillis()
        val fileName = GoogleDriveBackupClient.buildBackupFileName(nowMs)
        var usedToken: String? = explicitAccessToken

        val uploadOutcome = DriveTokenRetryExecutor.execute(
            tokenProvider = tokenProvider,
            pinnedAccountEmail = pinnedEmail,
            explicitAccessToken = explicitAccessToken,
            onTokenUsed = { token ->
                usedToken = token
                lastAccessTokenInMemory = token
            },
            onAccountResolved = { email ->
                preferences.updateAccountEmail(email)
            },
            operation = { token ->
                driveClient.uploadSnapshot(
                    accessToken = token,
                    fileName = fileName,
                    jsonPayload = exported.json
                )
            }
        )

        when (uploadOutcome) {
            is DriveOperationOutcome.Success -> {
                val uploaded = uploadOutcome.data
                // Best-effort account email lookup (for Disconnect revoke) and pruning beyond newest 7
                val activeToken = usedToken
                if (!activeToken.isNullOrBlank()) {
                    if (pinnedEmail.isNullOrBlank()) {
                        try {
                            val fetchedEmail = driveClient.fetchAccountEmail(activeToken)
                            preferences.updateAccountEmail(fetchedEmail)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                            // Best-effort only
                        }
                    }
                    pruneOlderSnapshotsBestEffort(activeToken)
                }

                val summary = "Backed up ${exported.setLogsCount} sets to Google Drive."
                preferences.recordBackupSuccess(epochMs = nowMs, status = summary)
                DriveOperationOutcome.Success(uploaded, summary)
            }

            is DriveOperationOutcome.ResolutionRequired -> {
                preferences.recordReconnectRequired()
                uploadOutcome
            }

            is DriveOperationOutcome.TransientFailure -> {
                preferences.recordBackupStatus(uploadOutcome.message)
                uploadOutcome
            }

            is DriveOperationOutcome.PermanentFailure -> {
                preferences.recordBackupStatus(uploadOutcome.message)
                uploadOutcome
            }
        }
    }

    suspend fun listCloudSnapshots(
        explicitAccessToken: String? = null
    ): DriveOperationOutcome<List<DriveFileMetadata>> = syncMutex.withLock {
        val current = preferences.currentSettings()
        val pinnedEmail = current.driveAccountEmail.takeIf { it.isNotBlank() }
        var usedToken: String? = explicitAccessToken

        val outcome = DriveTokenRetryExecutor.execute(
            tokenProvider = tokenProvider,
            pinnedAccountEmail = pinnedEmail,
            explicitAccessToken = explicitAccessToken,
            onTokenUsed = { token ->
                usedToken = token
                lastAccessTokenInMemory = token
            },
            onAccountResolved = { preferences.updateAccountEmail(it) },
            operation = { token -> driveClient.listSnapshots(accessToken = token, pageSize = 20) }
        )

        if (outcome is DriveOperationOutcome.Success && pinnedEmail.isNullOrBlank() && !usedToken.isNullOrBlank()) {
            try {
                preferences.updateAccountEmail(driveClient.fetchAccountEmail(usedToken!!))
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Best-effort only
            }
        }
        if (outcome is DriveOperationOutcome.ResolutionRequired) {
            preferences.recordReconnectRequired()
        }
        outcome
    }

    /**
     * Downloads the selected cloud snapshot, validates the complete JSON payload in memory before
     * modifying Room, then restores atomically into Room v7 + DataStore + Glance widgets.
     */
    suspend fun restoreSnapshot(
        fileId: String,
        explicitAccessToken: String? = null
    ): DriveOperationOutcome<String> = syncMutex.withLock {
        val current = preferences.currentSettings()
        val pinnedEmail = current.driveAccountEmail.takeIf { it.isNotBlank() }

        val downloadOutcome = DriveTokenRetryExecutor.execute(
            tokenProvider = tokenProvider,
            pinnedAccountEmail = pinnedEmail,
            explicitAccessToken = explicitAccessToken,
            onTokenUsed = { lastAccessTokenInMemory = it },
            onAccountResolved = { preferences.updateAccountEmail(it) },
            operation = { token -> driveClient.downloadSnapshot(accessToken = token, fileId = fileId) }
        )

        when (downloadOutcome) {
            is DriveOperationOutcome.Success -> {
                // importFromJsonString validates full JSON strictly in memory BEFORE opening Room transaction
                backupManager.importFromJsonString(downloadOutcome.data).fold(
                    onSuccess = { msg ->
                        if (current.needsReconnect) {
                            preferences.markConnected()
                        }
                        DriveOperationOutcome.Success(msg, msg)
                    },
                    onFailure = { err ->
                        DriveOperationOutcome.PermanentFailure(
                            err.message ?: "Downloaded backup file is invalid or corrupted."
                        )
                    }
                )
            }

            is DriveOperationOutcome.ResolutionRequired -> {
                preferences.recordReconnectRequired()
                downloadOutcome
            }

            is DriveOperationOutcome.TransientFailure -> downloadOutcome
            is DriveOperationOutcome.PermanentFailure -> downloadOutcome
        }
    }

    suspend fun setAutoBackupOnWifiEnabled(enabled: Boolean) = syncMutex.withLock {
        val current = preferences.currentSettings()
        if (!current.driveConnected) {
            autoBackupScheduler.cancelSchedule()
            return@withLock
        }
        preferences.setAutoBackupOnWifiEnabled(enabled)
        autoBackupScheduler.applySchedule(enabled = enabled, replaceExisting = true)
    }

    /**
     * Cleanly disconnects Google Drive: cancels WorkManager auto-backup, revokes Play Services
     * OAuth access, and clears local connection metadata without deleting existing cloud backups.
     */
    suspend fun disconnect(): String = syncMutex.withLock {
        val current = preferences.currentSettings()
        autoBackupScheduler.cancelSchedule()
        val tokenToClear = lastAccessTokenInMemory
        lastAccessTokenInMemory = null
        tokenProvider.revokeAccess(
            accountEmail = current.driveAccountEmail.takeIf { it.isNotBlank() },
            lastAccessToken = tokenToClear
        )
        preferences.markDisconnected()
        "Disconnected Google Drive. Your existing cloud backups remain safely stored."
    }

    private suspend fun pruneOlderSnapshotsBestEffort(accessToken: String) {
        try {
            val listRes = driveClient.listSnapshots(accessToken = accessToken, pageSize = 50)
            if (listRes is DriveApiResult.Success) {
                val toDelete = GoogleDriveBackupClient.selectSnapshotsToPrune(
                    snapshots = listRes.data,
                    keepCount = GoogleDriveBackupClient.MAX_CLOUD_SNAPSHOTS
                )
                toDelete.forEach { oldFile ->
                    driveClient.deleteFile(accessToken = accessToken, fileId = oldFile.id)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Pruning is best-effort; never fail an already succeeded upload
        }
    }
}
