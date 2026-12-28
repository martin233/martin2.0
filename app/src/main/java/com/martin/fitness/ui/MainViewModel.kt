package com.martin.fitness.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import com.martin.fitness.ui.timer.RestTimerController
import com.martin.fitness.ui.timer.RestTimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class PendingFinishReviewRequest(
    val targetWeek: Int,
    val targetDayOfWeek: Int,
    val suggestedDurationMinutes: Int? = null,
    val fromInactivityReminder: Boolean = true
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val themePreferences: ThemePreferences,
    private val appUpdater: AppUpdater,
    private val restTimerController: RestTimerController,
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        // Silent, 12-hour-throttled update check on launch (never blocks offline gym use)
        viewModelScope.launch {
            appUpdater.checkForUpdates(silent = true)
        }
    }

    val downloadState: StateFlow<DownloadState> = appUpdater.downloadState
    val timerState: StateFlow<RestTimerState> = restTimerController.state

    private val _manualDayOverride = MutableStateFlow<Int?>(null)
    val manualDayOverride: StateFlow<Int?> = _manualDayOverride.asStateFlow()

    private val _pendingFinishReview = MutableStateFlow<PendingFinishReviewRequest?>(null)
    val pendingFinishReview: StateFlow<PendingFinishReviewRequest?> = _pendingFinishReview.asStateFlow()

    fun handleReminderFinishIntent(
        weekNumber: Int,
        dayOfWeek: Int,
        suggestedDurationMinutes: Int?,
        fromInactivityReminder: Boolean = true
    ) {
        reminderScheduler.dismissReminderNotification()
        val safeWeek = weekNumber.coerceIn(1, 7)
        val safeDay = dayOfWeek.coerceIn(1, 7)
        val safeSuggested = suggestedDurationMinutes?.coerceIn(1, 240)
        selectDayOverride(safeDay)
        viewModelScope.launch {
            val activeMeso = repository.observeActiveMesocycle().firstOrNull()
            if (activeMeso != null && activeMeso.activeWeek != safeWeek) {
                repository.setActiveWeek(activeMeso.id, safeWeek)
            }
            _pendingFinishReview.value = PendingFinishReviewRequest(
                targetWeek = safeWeek,
                targetDayOfWeek = safeDay,
                suggestedDurationMinutes = safeSuggested,
                fromInactivityReminder = fromInactivityReminder
            )
        }
    }

    fun consumePendingFinishReview() {
        _pendingFinishReview.value = null
    }

    fun selectDayOverride(dayOfWeek: Int) {
        val todayDow = LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
        _manualDayOverride.value = WorkoutSessionLifecycle.normalizeDayOverride(
            calendarDayOfWeek = todayDow,
            selectedDayOfWeek = dayOfWeek
        )
    }

    fun resetDayToToday() {
        _manualDayOverride.value = null
    }

    fun adjustTimer(deltaSeconds: Int) = restTimerController.adjust(deltaSeconds)
    fun toggleTimerPause() = restTimerController.togglePause()
    fun dismissTimer() = restTimerController.dismiss()

    fun startUpdateDownload(release: AppUpdateRelease) {
        viewModelScope.launch {
            appUpdater.downloadUpdate(release)
        }
    }

    fun dismissUpdatePrompt() {
        appUpdater.dismissUpdatePrompt()
    }

    val themeSettings: StateFlow<ThemeSettings> = themePreferences.themeSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ThemeSettings()
        )

    val activeWeek: StateFlow<Int> = repository.observeActiveMesocycle()
        .map { it?.activeWeek ?: 1 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = 1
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

    fun selectActiveWeek(weekNumber: Int) {
        viewModelScope.launch {
            val activeMeso = repository.observeActiveMesocycle().firstOrNull() ?: return@launch
            repository.setActiveWeek(activeMeso.id, weekNumber)
        }
    }
}
