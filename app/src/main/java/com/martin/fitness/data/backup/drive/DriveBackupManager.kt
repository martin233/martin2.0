package com.martin.fitness.data.backup.drive

import android.app.PendingIntent
import com.martin.fitness.data.backup.BackupManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class DriveRemoteSyncStatus(
    val isChecking: Boolean = false,
    val hasVerifiedRemote: Boolean = false,
    val remoteSnapshotCount: Int? = null
)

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
    private val backupManager: BackupManager?,
    private val preferences: DriveBackupMetadataStore,
    private val autoBackupScheduler: DriveAutoBackupScheduler?
) {
    private val syncMutex = Mutex()

    @Volatile
    private var lastAccessTokenInMemory: String? = null

    @Volatile
    private var lastRemoteRefreshEpochMs: Long = 0L

    private val _remoteSyncStatus = MutableStateFlow(DriveRemoteSyncStatus())
    val remoteSyncStatus: StateFlow<DriveRemoteSyncStatus> = _remoteSyncStatus.asStateFlow()

    val settingsFlow: Flow<DriveBackupSettings> = preferences.settingsFlow

    /**
     * Serializes local JSON imports against background/manual Google Drive backup & restore
     * operations using the shared [syncMutex].
     */
    suspend fun <T> withBackupSyncLock(block: suspend () -> T): T = syncMutex.withLock { block() }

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
        // Immediately backfill remote cloud backup metadata so existing backups appear right away.
        syncRemoteMetadataLocked(
            pinnedEmail = resolvedEmail,
            explicitAccessToken = accessToken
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
     * Lightweight, `syncMutex`-guarded remote metadata refresh against `appDataFolder`.
     * - Updates cached `lastCloudBackupEpochMs` with the newest valid snapshot's `modifiedTime`
     *   (or `0L` only once Drive confirms `0` snapshots exist).
     * - Preserves any existing cached timestamp on transient offline/network errors.
     */
    suspend fun refreshRemoteBackupStatus(
        explicitAccessToken: String? = null,
        force: Boolean = false
    ): DriveOperationOutcome<Int> = syncMutex.withLock {
        val current = preferences.currentSettings()
        if (!current.driveConnected) {
            _remoteSyncStatus.value = DriveRemoteSyncStatus()
            return@withLock DriveOperationOutcome.PermanentFailure("Google Drive is not connected.")
        }
        val now = System.currentTimeMillis()
        val cachedStatus = _remoteSyncStatus.value
        if (!force &&
            cachedStatus.hasVerifiedRemote &&
            (now - lastRemoteRefreshEpochMs) < REMOTE_REFRESH_THROTTLE_MS
        ) {
            return@withLock DriveOperationOutcome.Success(
                data = cachedStatus.remoteSnapshotCount ?: 0,
                message = ""
            )
        }
        syncRemoteMetadataLocked(
            pinnedEmail = current.driveAccountEmail.takeIf { it.isNotBlank() },
            explicitAccessToken = explicitAccessToken
        )
    }

    private suspend fun syncRemoteMetadataLocked(
        pinnedEmail: String?,
        explicitAccessToken: String?
    ): DriveOperationOutcome<Int> {
        _remoteSyncStatus.update { it.copy(isChecking = true) }
        return try {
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
            when (outcome) {
                is DriveOperationOutcome.Success -> {
                    val snapshots = outcome.data
                    val newestEpochMs = GoogleDriveBackupClient.findNewestSnapshotEpochMs(snapshots)
                    preferences.syncRemoteBackupMetadata(newestEpochMs)
                    if (pinnedEmail.isNullOrBlank() && !usedToken.isNullOrBlank()) {
                        try {
                            preferences.updateAccountEmail(driveClient.fetchAccountEmail(usedToken!!))
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                            // Best-effort only
                        }
                    }
                    lastRemoteRefreshEpochMs = System.currentTimeMillis()
                    _remoteSyncStatus.value = DriveRemoteSyncStatus(
                        isChecking = false,
                        hasVerifiedRemote = true,
                        remoteSnapshotCount = snapshots.size
                    )
                    DriveOperationOutcome.Success(snapshots.size, "")
                }

                is DriveOperationOutcome.ResolutionRequired -> {
                    preferences.recordReconnectRequired()
                    _remoteSyncStatus.update { it.copy(isChecking = false) }
                    outcome
                }

                is DriveOperationOutcome.TransientFailure -> {
                    // Preserve cached timestamp cleanly when offline / transient error
                    _remoteSyncStatus.update { it.copy(isChecking = false) }
                    outcome
                }

                is DriveOperationOutcome.PermanentFailure -> {
                    _remoteSyncStatus.update { it.copy(isChecking = false) }
                    outcome
                }
            }
        } catch (ce: CancellationException) {
            _remoteSyncStatus.update { it.copy(isChecking = false) }
            throw ce
        } catch (t: Throwable) {
            _remoteSyncStatus.update { it.copy(isChecking = false) }
            DriveOperationOutcome.TransientFailure(t.message ?: "Unable to check Google Drive.")
        }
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

        val manager = backupManager ?: return@withLock DriveOperationOutcome.PermanentFailure(
            "Local backup engine unavailable."
        )
        val exported = manager.exportToJsonString(prettyPrint = false).getOrElse { err ->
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
                val uploadedEpochMs = GoogleDriveBackupClient.parseModifiedTimeEpochMs(uploaded.modifiedTime) ?: nowMs
                preferences.recordBackupSuccess(epochMs = uploadedEpochMs, status = summary)
                lastRemoteRefreshEpochMs = System.currentTimeMillis()
                _remoteSyncStatus.update { prev ->
                    DriveRemoteSyncStatus(
                        isChecking = false,
                        hasVerifiedRemote = true,
                        remoteSnapshotCount = ((prev.remoteSnapshotCount ?: 0) + 1)
                            .coerceAtMost(GoogleDriveBackupClient.MAX_CLOUD_SNAPSHOTS)
                    )
                }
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

        if (outcome is DriveOperationOutcome.Success) {
            val newestEpochMs = GoogleDriveBackupClient.findNewestSnapshotEpochMs(outcome.data)
            preferences.syncRemoteBackupMetadata(newestEpochMs)
            lastRemoteRefreshEpochMs = System.currentTimeMillis()
            _remoteSyncStatus.value = DriveRemoteSyncStatus(
                isChecking = false,
                hasVerifiedRemote = true,
                remoteSnapshotCount = outcome.data.size
            )
            if (pinnedEmail.isNullOrBlank() && !usedToken.isNullOrBlank()) {
                try {
                    preferences.updateAccountEmail(driveClient.fetchAccountEmail(usedToken!!))
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // Best-effort only
                }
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
        explicitAccessToken: String? = null,
        snapshotModifiedTime: String? = null
    ): DriveOperationOutcome<String> = syncMutex.withLock {
        val manager = backupManager ?: return@withLock DriveOperationOutcome.PermanentFailure(
            "Local backup engine unavailable."
        )
        val current = preferences.currentSettings()
        val pinnedEmail = current.driveAccountEmail.takeIf { it.isNotBlank() }
        var usedToken: String? = explicitAccessToken

        val downloadOutcome = DriveTokenRetryExecutor.execute(
            tokenProvider = tokenProvider,
            pinnedAccountEmail = pinnedEmail,
            explicitAccessToken = explicitAccessToken,
            onTokenUsed = { token ->
                usedToken = token
                lastAccessTokenInMemory = token
            },
            onAccountResolved = { preferences.updateAccountEmail(it) },
            operation = { token -> driveClient.downloadSnapshot(accessToken = token, fileId = fileId) }
        )

        when (downloadOutcome) {
            is DriveOperationOutcome.Success -> {
                // importFromJsonString validates full JSON strictly in memory BEFORE opening Room transaction
                manager.importFromJsonString(downloadOutcome.data).fold(
                    onSuccess = { msg ->
                        if (current.needsReconnect) {
                            preferences.markConnected()
                        }
                        val fallbackEpochMs = snapshotModifiedTime
                            ?.let(GoogleDriveBackupClient::parseModifiedTimeEpochMs)
                        if (fallbackEpochMs != null && current.lastCloudBackupEpochMs == 0L) {
                            preferences.syncRemoteBackupMetadata(fallbackEpochMs)
                        }
                        // Refresh newest remote snapshot metadata after restore (best-effort)
                        syncRemoteMetadataLocked(
                            pinnedEmail = pinnedEmail,
                            explicitAccessToken = usedToken
                        )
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
            autoBackupScheduler?.cancelSchedule()
            return@withLock
        }
        preferences.setAutoBackupOnWifiEnabled(enabled)
        autoBackupScheduler?.applySchedule(enabled = enabled, replaceExisting = true)
    }

    /**
     * Cleanly disconnects Google Drive: cancels WorkManager auto-backup, revokes Play Services
     * OAuth access, and clears local connection metadata without deleting existing cloud backups.
     */
    suspend fun disconnect(): String = syncMutex.withLock {
        val current = preferences.currentSettings()
        autoBackupScheduler?.cancelSchedule()
        val tokenToClear = lastAccessTokenInMemory
        lastAccessTokenInMemory = null
        lastRemoteRefreshEpochMs = 0L
        _remoteSyncStatus.value = DriveRemoteSyncStatus()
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

    companion object {
        private const val REMOTE_REFRESH_THROTTLE_MS = 60_000L
    }
}
