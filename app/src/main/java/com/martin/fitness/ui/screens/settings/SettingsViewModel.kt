package com.martin.fitness.ui.screens.settings

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.backup.BackupManager
import com.martin.fitness.data.backup.drive.DriveAuthOutcome
import com.martin.fitness.data.backup.drive.DriveBackupManager
import com.martin.fitness.data.backup.drive.DriveBackupSettings
import com.martin.fitness.data.backup.drive.DriveFileMetadata
import com.martin.fitness.data.backup.drive.DriveOperationOutcome
import com.martin.fitness.data.backup.drive.DriveTokenProvider
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.AutoUpdateScheduler
import com.martin.fitness.data.update.DownloadState
import java.io.File
import com.martin.fitness.ui.notifications.NotificationPreferences
import com.martin.fitness.ui.notifications.NotificationSettings
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.timer.RestTimerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeSettings: ThemeSettings = ThemeSettings(),
    val notificationSettings: NotificationSettings = NotificationSettings(),
    val mesocycle: MesocycleEntity? = null,
    val statusMessage: String? = null,
    val testPillFeedback: String? = null,
    val isLivePillActive: Boolean = false,
    val githubToken: String = "",
    val autoCheckUpdatesEnabled: Boolean = true,
    val autoDownloadOnWifi: Boolean = true,
    val silentInstallEnabled: Boolean = true,
    val downloadState: DownloadState = DownloadState.Idle
)

data class DriveBackupUiState(
    val settings: DriveBackupSettings = DriveBackupSettings(),
    val isBusy: Boolean = false,
    val busyLabel: String = "",
    val isCheckingRemote: Boolean = false,
    val hasVerifiedRemote: Boolean = false,
    val remoteSnapshotCount: Int? = null,
    val snapshots: List<DriveFileMetadata> = emptyList(),
    val showRestoreSheet: Boolean = false,
    val pendingConsentIntent: PendingIntent? = null
)

private sealed interface PendingDriveAction {
    data object ConnectOnly : PendingDriveAction
    data object BackupNow : PendingDriveAction
    data object OpenRestoreSheet : PendingDriveAction
    data class RestoreSnapshot(val snapshot: DriveFileMetadata) : PendingDriveAction
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val themePreferences: ThemePreferences,
    private val notificationPreferences: NotificationPreferences,
    private val backupManager: BackupManager,
    private val driveBackupManager: DriveBackupManager,
    private val driveTokenProvider: DriveTokenProvider,
    private val appUpdater: AppUpdater,
    private val autoUpdateScheduler: AutoUpdateScheduler,
    private val restTimerController: RestTimerController,
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler
) : ViewModel() {

    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val driveTransientFlow = MutableStateFlow(DriveTransientState())
    private var pendingDriveAction: PendingDriveAction? = null

    val driveUiState: StateFlow<DriveBackupUiState> = combine(
        driveBackupManager.settingsFlow,
        driveBackupManager.remoteSyncStatus,
        driveTransientFlow
    ) { settings, remoteStatus, transient ->
        DriveBackupUiState(
            settings = settings,
            isBusy = transient.isBusy,
            busyLabel = transient.busyLabel,
            isCheckingRemote = remoteStatus.isChecking,
            hasVerifiedRemote = remoteStatus.hasVerifiedRemote,
            remoteSnapshotCount = remoteStatus.remoteSnapshotCount,
            snapshots = transient.snapshots,
            showRestoreSheet = transient.showRestoreSheet,
            pendingConsentIntent = transient.pendingConsentIntent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DriveBackupUiState()
    )

    private val coreFlow = combine(
        themePreferences.themeSettingsFlow,
        notificationPreferences.notificationSettingsFlow,
        repository.observeActiveMesocycle(),
        statusMessageFlow
    ) { theme, notif, meso, msg -> CoreBundle(theme, notif, meso, msg) }

    val uiState: StateFlow<SettingsUiState> = combine(
        coreFlow,
        appUpdater.settingsFlow,
        appUpdater.downloadState,
        restTimerController.testPillFeedback,
        restTimerController.liveSpec.map { it != null }
    ) { core, updateSettings, downloadState, testFeedback, isLivePillActive ->
        SettingsUiState(
            themeSettings = core.theme,
            notificationSettings = core.notif,
            mesocycle = core.meso,
            statusMessage = core.msg,
            testPillFeedback = testFeedback,
            isLivePillActive = isLivePillActive,
            githubToken = updateSettings.githubToken,
            autoCheckUpdatesEnabled = updateSettings.autoCheckUpdatesEnabled,
            autoDownloadOnWifi = updateSettings.autoDownloadOnWifi,
            silentInstallEnabled = updateSettings.silentInstallEnabled,
            downloadState = downloadState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun setDarkMode(darkMode: DarkMode) {
        viewModelScope.launch { themePreferences.setDarkMode(darkMode) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setAmoledBlack(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setKeepScreenAwake(enabled) }
    }

    fun setLiveWorkoutPillEnabled(enabled: Boolean) {
        viewModelScope.launch { notificationPreferences.setLiveWorkoutPillEnabled(enabled) }
    }

    fun setLiveRestTimerPillEnabled(enabled: Boolean) {
        viewModelScope.launch { notificationPreferences.setLiveRestTimerPillEnabled(enabled) }
    }

    fun setShowLockscreenDetails(enabled: Boolean) {
        viewModelScope.launch { notificationPreferences.setShowLockscreenDetails(enabled) }
    }

    fun setUnfinishedWorkoutReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            notificationPreferences.setUnfinishedWorkoutReminderEnabled(enabled)
            if (enabled) {
                reminderScheduler.rescheduleIfWorkoutActive()
            } else {
                reminderScheduler.cancelReminder(clearActivity = false)
            }
        }
    }

    fun setUnfinishedWorkoutTimeoutMinutes(minutes: Int) {
        viewModelScope.launch {
            notificationPreferences.setUnfinishedWorkoutTimeoutMinutes(minutes)
            reminderScheduler.rescheduleIfWorkoutActive()
        }
    }

    fun triggerTestLivePill() {
        restTimerController.triggerTestLivePill(durationSeconds = 15)
    }

    fun onNotificationPermissionGranted() {
        restTimerController.onNotificationPermissionGranted()
    }

    fun startNewMesocycle() {
        viewModelScope.launch {
            driveBackupManager.withBackupSyncLock {
                repository.startNewMesocycle()
                backupManager.runPostRestoreRuntimeCleanup()
            }
            statusMessageFlow.value = "Started a fresh 7-week mesocycle at Week 1."
        }
    }

    fun resetActiveMesocycle() {
        val meso = uiState.value.mesocycle ?: return
        viewModelScope.launch {
            driveBackupManager.withBackupSyncLock {
                repository.resetActiveMesocycle(meso.id)
                backupManager.runPostRestoreRuntimeCleanup()
            }
            statusMessageFlow.value = "Reset ${meso.name} logs back to Week 1."
        }
    }

    fun restoreDefaultSeedProgram() {
        viewModelScope.launch {
            repository.resetProgramToDefaultSeed()
            statusMessageFlow.value = "Restored the default 99-set Heracles split."
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportToUri(uri)
            statusMessageFlow.value = result.fold(
                onSuccess = { it },
                onFailure = { "Export failed: ${it.message}" }
            )
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportCsvToUri(uri)
            statusMessageFlow.value = result.fold(
                onSuccess = { it },
                onFailure = { "CSV export failed: ${it.message}" }
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = driveBackupManager.withBackupSyncLock {
                backupManager.importFromUri(uri)
            }
            statusMessageFlow.value = result.fold(
                onSuccess = { it },
                onFailure = { "Import failed: ${it.message}" }
            )
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    // -------------------------------------------------------------------------
    // Google Drive Backup & Restore
    // -------------------------------------------------------------------------

    /**
     * Silently refreshes online cloud snapshot metadata from Google Drive when Settings opens
     * while connected. Never blocks UI or shows intrusive error banners when offline.
     */
    fun refreshDriveRemoteStatusIfConnected() {
        if (driveTransientFlow.value.isBusy) return
        viewModelScope.launch {
            driveBackupManager.refreshRemoteBackupStatus(force = false)
        }
    }

    fun connectGoogleDrive() {
        if (driveTransientFlow.value.isBusy) return
        pendingDriveAction = PendingDriveAction.ConnectOnly
        viewModelScope.launch {
            var waitingForConsent = false
            setDriveBusy(true, "Connecting...")
            try {
                when (val outcome = driveBackupManager.connect()) {
                    is DriveOperationOutcome.Success -> {
                        pendingDriveAction = null
                        statusMessageFlow.value = outcome.message
                    }
                    is DriveOperationOutcome.ResolutionRequired -> {
                        waitingForConsent = requestInteractiveConsent(
                            pendingIntent = outcome.pendingIntent,
                            allowFallback = false
                        )
                    }
                    is DriveOperationOutcome.TransientFailure -> {
                        pendingDriveAction = null
                        statusMessageFlow.value = outcome.message
                    }
                    is DriveOperationOutcome.PermanentFailure -> {
                        pendingDriveAction = null
                        statusMessageFlow.value = outcome.message
                    }
                }
            } finally {
                if (!waitingForConsent) {
                    setDriveBusy(false)
                }
            }
        }
    }

    fun consumePendingDriveConsentIntent() {
        driveTransientFlow.value = driveTransientFlow.value.copy(pendingConsentIntent = null)
    }

    fun onDriveConsentResult(resultCode: Int, data: Intent?) {
        val actionToResume = pendingDriveAction
        pendingDriveAction = null
        if (resultCode != Activity.RESULT_OK) {
            setDriveBusy(false)
            statusMessageFlow.value = "Google Drive authorization canceled."
            return
        }
        viewModelScope.launch {
            var waitingForConsent = false
            try {
                when (val parsed = driveTokenProvider.parseConsentResult(data)) {
                    is DriveAuthOutcome.Authorized -> {
                        setDriveBusy(true, "Connecting...")
                        val connectRes = driveBackupManager.completeConnect(
                            accessToken = parsed.accessToken,
                            accountEmail = parsed.accountEmail
                        )
                        when (actionToResume) {
                            PendingDriveAction.BackupNow -> {
                                setDriveBusy(true, "Backing up...")
                                waitingForConsent = runBackupNow(
                                    explicitToken = parsed.accessToken,
                                    allowConsentFallback = false
                                )
                            }
                            PendingDriveAction.OpenRestoreSheet -> {
                                setDriveBusy(true, "Loading backups...")
                                waitingForConsent = runOpenRestoreSheet(
                                    explicitToken = parsed.accessToken,
                                    allowConsentFallback = false
                                )
                            }
                            is PendingDriveAction.RestoreSnapshot -> {
                                setDriveBusy(true, "Restoring...")
                                waitingForConsent = runRestoreSnapshot(
                                    snapshot = actionToResume.snapshot,
                                    explicitToken = parsed.accessToken,
                                    allowConsentFallback = false
                                )
                            }
                            PendingDriveAction.ConnectOnly, null -> {
                                if (connectRes is DriveOperationOutcome.Success) {
                                    statusMessageFlow.value = connectRes.message
                                }
                            }
                        }
                    }
                    is DriveAuthOutcome.ResolutionRequired -> {
                        statusMessageFlow.value = "Additional Google Drive consent is required."
                    }
                    is DriveAuthOutcome.Failed -> {
                        statusMessageFlow.value = parsed.message
                    }
                }
            } finally {
                if (!waitingForConsent) {
                    setDriveBusy(false)
                }
            }
        }
    }

    fun backUpToGoogleDriveNow() {
        if (driveTransientFlow.value.isBusy) return
        viewModelScope.launch {
            var waitingForConsent = false
            setDriveBusy(true, "Backing up...")
            try {
                waitingForConsent = runBackupNow(explicitToken = null, allowConsentFallback = true)
            } finally {
                if (!waitingForConsent) {
                    setDriveBusy(false)
                }
            }
        }
    }

    fun openDriveRestoreSheet() {
        if (driveTransientFlow.value.isBusy) return
        viewModelScope.launch {
            var waitingForConsent = false
            setDriveBusy(true, "Loading backups...")
            try {
                waitingForConsent = runOpenRestoreSheet(explicitToken = null, allowConsentFallback = true)
            } finally {
                if (!waitingForConsent) {
                    setDriveBusy(false)
                }
            }
        }
    }

    fun dismissDriveRestoreSheet() {
        driveTransientFlow.value = driveTransientFlow.value.copy(showRestoreSheet = false)
    }

    fun restoreDriveSnapshot(snapshot: DriveFileMetadata) {
        if (driveTransientFlow.value.isBusy) return
        driveTransientFlow.value = driveTransientFlow.value.copy(showRestoreSheet = false)
        viewModelScope.launch {
            var waitingForConsent = false
            setDriveBusy(true, "Restoring...")
            try {
                waitingForConsent = runRestoreSnapshot(
                    snapshot = snapshot,
                    explicitToken = null,
                    allowConsentFallback = true
                )
            } finally {
                if (!waitingForConsent) {
                    setDriveBusy(false)
                }
            }
        }
    }

    fun setAutoBackupOnWifi(enabled: Boolean) {
        if (driveTransientFlow.value.isBusy) return
        viewModelScope.launch {
            driveBackupManager.setAutoBackupOnWifiEnabled(enabled)
        }
    }

    fun disconnectGoogleDrive() {
        if (driveTransientFlow.value.isBusy) return
        viewModelScope.launch {
            setDriveBusy(true, "Disconnecting...")
            try {
                val message = driveBackupManager.disconnect()
                pendingDriveAction = null
                driveTransientFlow.value = DriveTransientState()
                statusMessageFlow.value = message
            } finally {
                setDriveBusy(false)
            }
        }
    }

    /** Returns `true` if interactive consent Activity has been queued (keep `isBusy` until result). */
    private suspend fun runBackupNow(
        explicitToken: String?,
        allowConsentFallback: Boolean
    ): Boolean {
        return when (val outcome = driveBackupManager.backupNow(explicitAccessToken = explicitToken)) {
            is DriveOperationOutcome.Success -> {
                statusMessageFlow.value = outcome.message
                false
            }
            is DriveOperationOutcome.ResolutionRequired -> {
                if (allowConsentFallback) {
                    pendingDriveAction = PendingDriveAction.BackupNow
                    requestInteractiveConsent(outcome.pendingIntent, allowFallback = true)
                } else {
                    pendingDriveAction = null
                    statusMessageFlow.value = "Google Drive session expired. Tap Disconnect and Connect again."
                    false
                }
            }
            is DriveOperationOutcome.TransientFailure -> {
                statusMessageFlow.value = outcome.message
                false
            }
            is DriveOperationOutcome.PermanentFailure -> {
                statusMessageFlow.value = outcome.message
                false
            }
        }
    }

    private suspend fun runOpenRestoreSheet(
        explicitToken: String?,
        allowConsentFallback: Boolean
    ): Boolean {
        return when (val outcome = driveBackupManager.listCloudSnapshots(explicitAccessToken = explicitToken)) {
            is DriveOperationOutcome.Success -> {
                driveTransientFlow.value = driveTransientFlow.value.copy(
                    snapshots = outcome.data,
                    showRestoreSheet = true
                )
                false
            }
            is DriveOperationOutcome.ResolutionRequired -> {
                if (allowConsentFallback) {
                    pendingDriveAction = PendingDriveAction.OpenRestoreSheet
                    requestInteractiveConsent(outcome.pendingIntent, allowFallback = true)
                } else {
                    pendingDriveAction = null
                    statusMessageFlow.value = "Google Drive session expired. Tap Disconnect and Connect again."
                    false
                }
            }
            is DriveOperationOutcome.TransientFailure -> {
                statusMessageFlow.value = outcome.message
                false
            }
            is DriveOperationOutcome.PermanentFailure -> {
                statusMessageFlow.value = outcome.message
                false
            }
        }
    }

    private suspend fun runRestoreSnapshot(
        snapshot: DriveFileMetadata,
        explicitToken: String?,
        allowConsentFallback: Boolean
    ): Boolean {
        return when (val outcome = driveBackupManager.restoreSnapshot(
            fileId = snapshot.id,
            explicitAccessToken = explicitToken,
            snapshotModifiedTime = snapshot.modifiedTime
        )) {
            is DriveOperationOutcome.Success -> {
                statusMessageFlow.value = outcome.message
                false
            }
            is DriveOperationOutcome.ResolutionRequired -> {
                if (allowConsentFallback) {
                    pendingDriveAction = PendingDriveAction.RestoreSnapshot(snapshot)
                    requestInteractiveConsent(outcome.pendingIntent, allowFallback = true)
                } else {
                    pendingDriveAction = null
                    statusMessageFlow.value = "Google Drive session expired. Tap Disconnect and Connect again."
                    false
                }
            }
            is DriveOperationOutcome.TransientFailure -> {
                statusMessageFlow.value = outcome.message
                false
            }
            is DriveOperationOutcome.PermanentFailure -> {
                statusMessageFlow.value = outcome.message
                false
            }
        }
    }

    /**
     * Launches interactive consent if a [PendingIntent] is available; when [pendingIntent] is null
     * and [allowFallback] is true, attempts ONE unpinned `connect()` to obtain a consent UI
     * (never recursing more than once). Returns `true` if consent Activity is launched.
     */
    private suspend fun requestInteractiveConsent(
        pendingIntent: PendingIntent?,
        allowFallback: Boolean
    ): Boolean {
        if (pendingIntent != null) {
            driveTransientFlow.value = driveTransientFlow.value.copy(pendingConsentIntent = pendingIntent)
            return true
        }
        if (!allowFallback) {
            pendingDriveAction = null
            statusMessageFlow.value = "Reconnect Google Drive in Settings to continue."
            return false
        }
        return when (val retry = driveBackupManager.connect()) {
            is DriveOperationOutcome.ResolutionRequired -> {
                if (retry.pendingIntent != null) {
                    driveTransientFlow.value = driveTransientFlow.value.copy(pendingConsentIntent = retry.pendingIntent)
                    true
                } else {
                    pendingDriveAction = null
                    statusMessageFlow.value = "Reconnect Google Drive in Settings to continue."
                    false
                }
            }
            is DriveOperationOutcome.Success -> {
                val action = pendingDriveAction
                pendingDriveAction = null
                when (action) {
                    PendingDriveAction.BackupNow -> runBackupNow(explicitToken = null, allowConsentFallback = false)
                    PendingDriveAction.OpenRestoreSheet -> runOpenRestoreSheet(explicitToken = null, allowConsentFallback = false)
                    is PendingDriveAction.RestoreSnapshot -> runRestoreSnapshot(action.snapshot, explicitToken = null, allowConsentFallback = false)
                    PendingDriveAction.ConnectOnly, null -> {
                        statusMessageFlow.value = retry.message
                        false
                    }
                }
            }
            is DriveOperationOutcome.TransientFailure -> {
                pendingDriveAction = null
                statusMessageFlow.value = retry.message
                false
            }
            is DriveOperationOutcome.PermanentFailure -> {
                pendingDriveAction = null
                statusMessageFlow.value = retry.message
                false
            }
        }
    }

    private fun setDriveBusy(busy: Boolean, label: String = "") {
        driveTransientFlow.value = driveTransientFlow.value.copy(
            isBusy = busy,
            busyLabel = if (busy) label else ""
        )
    }

    fun saveGithubToken(token: String) {
        viewModelScope.launch {
            appUpdater.setGithubToken(token)
            statusMessageFlow.value = if (token.isBlank()) {
                "Cleared GitHub token (public repo mode)."
            } else {
                "Saved GitHub Read-Only PAT locally."
            }
        }
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appUpdater.setAutoCheckUpdatesEnabled(enabled)
            appUpdater.setSilentInstallEnabled(enabled)
            autoUpdateScheduler.applySchedule(autoCheckEnabled = enabled, replaceExisting = true)
        }
    }

    fun setAutoUpdateOnWifi(enabled: Boolean) {
        setAutoCheckUpdatesEnabled(enabled)
    }

    fun setAutoDownloadOnWifi(enabled: Boolean) {
        setAutoCheckUpdatesEnabled(enabled)
    }

    fun setSilentInstallEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appUpdater.setSilentInstallEnabled(enabled)
        }
    }

    fun checkForUpdates() {
        statusMessageFlow.value = null
        viewModelScope.launch {
            appUpdater.checkForUpdates(silent = false)
        }
    }

    fun startOneTapUpdate(release: AppUpdateRelease) {
        statusMessageFlow.value = null
        autoUpdateScheduler.enqueueOneTapInstall(release)
    }

    fun installReadyUpdate(release: AppUpdateRelease, apkFile: File) {
        statusMessageFlow.value = null
        autoUpdateScheduler.enqueueOneTapInstall(release)
    }

    private data class CoreBundle(
        val theme: ThemeSettings,
        val notif: NotificationSettings,
        val meso: MesocycleEntity?,
        val msg: String?
    )

    private data class DriveTransientState(
        val isBusy: Boolean = false,
        val busyLabel: String = "",
        val snapshots: List<DriveFileMetadata> = emptyList(),
        val showRestoreSheet: Boolean = false,
        val pendingConsentIntent: PendingIntent? = null
    )
}
