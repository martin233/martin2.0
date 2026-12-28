package com.martin.fitness.ui.screens.plan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.backup.BackupManager
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlanCuesUiState(
    val themeSettings: ThemeSettings = ThemeSettings(),
    val mesocycle: MesocycleEntity? = null,
    val exercises: List<ExercisePlanEntity> = emptyList(),
    val statusMessage: String? = null,
    val githubToken: String = "",
    val downloadState: DownloadState = DownloadState.Idle
)

@HiltViewModel
class PlanCuesViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val themePreferences: ThemePreferences,
    private val backupManager: BackupManager,
    private val appUpdater: AppUpdater
) : ViewModel() {

    private val statusMessageFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val corePlanFlow = combine(
        themePreferences.themeSettingsFlow,
        repository.observeActiveMesocycle(),
        repository.observeAllExercises(),
        statusMessageFlow
    ) { theme, meso, exercises, msg ->
        CorePlanTuple(theme, meso, exercises, msg)
    }

    val uiState: StateFlow<PlanCuesUiState> = combine(
        corePlanFlow,
        appUpdater.settingsFlow,
        appUpdater.downloadState
    ) { core, updateSettings, downloadState ->
        PlanCuesUiState(
            themeSettings = core.theme,
            mesocycle = core.meso,
            exercises = core.exercises,
            statusMessage = core.msg,
            githubToken = updateSettings.githubToken,
            downloadState = downloadState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PlanCuesUiState()
    )

    fun setUiStyle(uiStyle: UiStyle) {
        viewModelScope.launch { themePreferences.setUiStyle(uiStyle) }
    }

    fun setDarkMode(darkMode: DarkMode) {
        viewModelScope.launch { themePreferences.setDarkMode(darkMode) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setAmoledBlack(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setKeepScreenAwake(enabled) }
    }

    fun updateExercise(updated: ExercisePlanEntity) {
        viewModelScope.launch {
            repository.updateExercisePlan(updated)
            statusMessageFlow.value = "Updated ${updated.name}."
        }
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

    fun checkForUpdates() {
        viewModelScope.launch {
            appUpdater.checkForUpdates(silent = false)
        }
    }
}

private data class CorePlanTuple(
    val theme: ThemeSettings,
    val meso: MesocycleEntity?,
    val exercises: List<ExercisePlanEntity>,
    val msg: String?
)
