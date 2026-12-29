package com.martin.fitness.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.DownloadState
import java.io.File
import com.martin.fitness.domain.SupplementAdherenceCalculator
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.domain.SupplementTopBarDot
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
import com.martin.fitness.ui.supplements.SupplementReminderPreferences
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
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
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler,
    private val supplementReminderPreferences: SupplementReminderPreferences,
    private val supplementAlarmScheduler: SupplementAlarmScheduler
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val alreadySeeded = supplementReminderPreferences.isInitialSeedCompleted()
            if (repository.seedSupplementsIfNeeded(alreadySeeded)) {
                supplementReminderPreferences.markInitialSeedCompleted()
            }
            supplementAlarmScheduler.rescheduleAllSlots()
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

    private val _pendingOpenSupplements = MutableStateFlow(false)
    val pendingOpenSupplements: StateFlow<Boolean> = _pendingOpenSupplements.asStateFlow()

    fun handleOpenSupplementsIntent() {
        _pendingOpenSupplements.value = true
    }

    fun consumePendingOpenSupplements() {
        _pendingOpenSupplements.value = false
    }

    val supplementTopBarDot: StateFlow<SupplementTopBarDot> = combine(
        repository.observeSupplements(),
        repository.observeSupplementLogs(
            startDateIso = LocalDate.now().minusDays(1).toString(),
            endDateIso = LocalDate.now().plusDays(1).toString()
        ),
        repository.observeActiveMesocycle(),
        repository.observeAllExercises(),
        supplementReminderPreferences.settingsFlow
    ) { items, logs, meso, exercises, reminderSettings ->
        val today = LocalDate.now()
        val todayIso = today.toString()
        val takenToday = logs.filter { it.dateIso == todayIso }.map { it.supplementId }.toSet()
        val activeWeek = meso?.activeWeek ?: 1
        val isDeload = TrainingCalculators.weekWaveSpec(activeWeek).isDeload
        val trainingDays = exercises.filter { it.isActive }.map { it.dayOfWeek }.toSet()
        val isTrainingDay = today.dayOfWeek.value in trainingDays

        val summary = SupplementAdherenceCalculator.computeDailySummary(
            items = items,
            takenIdsForDate = takenToday,
            date = today,
            isTrainingDay = isTrainingDay,
            isDeloadWeek = isDeload
        )
        val nowTime = LocalTime.now()
        val hasOverdue = SupplementSlot.entries.any { slot ->
            val cfg = reminderSettings.configFor(slot)
            val scheduledTime = LocalTime.of(cfg.hour, cfg.minute)
            cfg.enabled && nowTime.isAfter(scheduledTime) &&
                SupplementAdherenceCalculator.shouldPostSlotReminder(
                    items = items,
                    takenIdsForDate = takenToday,
                    slot = slot,
                    date = today,
                    isTrainingDay = isTrainingDay,
                    isDeloadWeek = isDeload
                )
        }
        SupplementAdherenceCalculator.computeTopBarDot(
            summary = summary,
            hasOverdueUntakenSlot = hasOverdue
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SupplementTopBarDot.NONE
    )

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

    fun installUpdate(release: AppUpdateRelease, apkFile: File) {
        viewModelScope.launch {
            appUpdater.installUpdate(release, apkFile)
        }
    }

    fun handleOpenUpdateSheetIntent() {
        val current = appUpdater.downloadState.value
        if (current !is DownloadState.ReadyToInstall && current !is DownloadState.Installing) {
            viewModelScope.launch {
                appUpdater.checkForUpdates(silent = false)
            }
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
