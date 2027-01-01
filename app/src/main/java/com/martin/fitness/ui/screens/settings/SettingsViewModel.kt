package com.martin.fitness.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.backup.BackupManager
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeSettings: ThemeSettings = ThemeSettings(),
    val notificationSettings: NotificationSettings = NotificationSettings(),
    val mesocycle: MesocycleEntity? = null,
    val statusMessage: String? = null,
    val testPillFeedback: String? = null,
    val githubToken: String = "",
    val autoDownloadOnWifi: Boolean = true,
    val silentInstallEnabled: Boolean = true,
    val downloadState: DownloadState = DownloadState.Idle
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val themePreferences: ThemePreferences,
    private val notificationPreferences: NotificationPreferences,
    private val backupManager: BackupManager,
    private val appUpdater: AppUpdater,
    private val autoUpdateScheduler: AutoUpdateScheduler,
    private val restTimerController: RestTimerController,
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler
) : ViewModel() {

    private val statusMessageFlow = MutableStateFlow<String?>(null)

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
        restTimerController.testPillFeedback
    ) { core, updateSettings, downloadState, testFeedback ->
        SettingsUiState(
            themeSettings = core.theme,
            notificationSettings = core.notif,
            mesocycle = core.meso,
            statusMessage = core.msg,
            testPillFeedback = testFeedback,
            githubToken = updateSettings.githubToken,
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
            repository.startNewMesocycle()
            statusMessageFlow.value = "Started a fresh 7-week mesocycle at Week 1."
        }
    }

    fun resetActiveMesocycle() {
        val meso = uiState.value.mesocycle ?: return
        viewModelScope.launch {
            repository.resetActiveMesocycle(meso.id)
            statusMessageFlow.value = "Reset ${meso.name} logs back to Week 1."
        }
    }

    fun restoreDefaultSeedProgram() {
        viewModelScope.launch {
            repository.resetProgramToDefaultSeed()
            statusMessageFlow.value = "Restored the default 99-set Martin 2.0 split."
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
            val result = backupManager.importFromUri(uri)
            statusMessageFlow.value = result.fold(
                onSuccess = { it },
                onFailure = { "Import failed: ${it.message}" }
            )
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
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

    fun setAutoUpdateOnWifi(enabled: Boolean) {
        viewModelScope.launch {
            appUpdater.setAutoDownloadOnWifi(enabled)
            appUpdater.setSilentInstallEnabled(enabled)
            autoUpdateScheduler.applySchedule(autoDownloadOnWifi = enabled, replaceExisting = true)
        }
    }

    fun setAutoDownloadOnWifi(enabled: Boolean) {
        viewModelScope.launch {
            appUpdater.setAutoDownloadOnWifi(enabled)
            autoUpdateScheduler.applySchedule(autoDownloadOnWifi = enabled, replaceExisting = true)
        }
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

    fun installReadyUpdate(release: AppUpdateRelease, apkFile: File) {
        statusMessageFlow.value = null
        viewModelScope.launch {
            appUpdater.installUpdate(release, apkFile)
        }
    }

    private data class CoreBundle(
        val theme: ThemeSettings,
        val notif: NotificationSettings,
        val meso: MesocycleEntity?,
        val msg: String?
    )
}
