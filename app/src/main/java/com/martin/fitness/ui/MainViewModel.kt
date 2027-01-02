package com.martin.fitness.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.AutoUpdateScheduler
import com.martin.fitness.data.update.DownloadState
import java.io.File
import com.martin.fitness.domain.SupplementAdherenceCalculator
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.domain.SupplementTopBarDot
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
import com.martin.fitness.ui.supplements.SupplementReminderPreferences
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.theme.ThemeSettings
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
import kotlinx.coroutines.sync.Mutex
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
    private val savedStateHandle: SavedStateHandle,
    private val repository: FitnessRepository,
    private val themePreferences: ThemePreferences,
    private val appUpdater: AppUpdater,
    private val autoUpdateScheduler: AutoUpdateScheduler,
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

    val manualDayOverride: StateFlow<Int?> =
        savedStateHandle.getStateFlow<Int?>(KEY_MANUAL_DAY_OVERRIDE, null)

    private val _pendingFinishReview = MutableStateFlow<PendingFinishReviewRequest?>(null)
    val pendingFinishReview: StateFlow<PendingFinishReviewRequest?> = _pendingFinishReview.asStateFlow()

    private val startWorkoutNotificationMutex = Mutex()

    private val _pendingOpenSupplements = MutableStateFlow(false)
    val pendingOpenSupplements: StateFlow<Boolean> = _pendingOpenSupplements.asStateFlow()

    private val _pendingOpenToday = MutableStateFlow(false)
    val pendingOpenToday: StateFlow<Boolean> = _pendingOpenToday.asStateFlow()

    private val _pendingOpenCardio = MutableStateFlow(false)
    val pendingOpenCardio: StateFlow<Boolean> = _pendingOpenCardio.asStateFlow()

    private val _pendingOpenFocusedWorkout = MutableStateFlow(false)
    val pendingOpenFocusedWorkout: StateFlow<Boolean> = _pendingOpenFocusedWorkout.asStateFlow()

    private val _pendingFocusExerciseId = MutableStateFlow<Long?>(null)
    val pendingFocusExerciseId: StateFlow<Long?> = _pendingFocusExerciseId.asStateFlow()

    fun handleOpenSupplementsIntent() {
        _pendingOpenSupplements.value = true
    }

    fun consumePendingOpenSupplements() {
        _pendingOpenSupplements.value = false
    }

    fun handleOpenTodayIntent() {
        resetDayToToday()
        _pendingOpenToday.value = true
    }

    fun consumePendingOpenToday() {
        _pendingOpenToday.value = false
    }

    fun handleOpenCardioIntent() {
        _pendingOpenCardio.value = true
    }

    fun consumePendingOpenCardio() {
        _pendingOpenCardio.value = false
    }

    fun handleFocusExerciseIntent(exerciseId: Long, targetDayOfWeek: Int? = null) {
        if (targetDayOfWeek != null && targetDayOfWeek in 1..7) {
            selectDayOverride(targetDayOfWeek)
        } else {
            resetDayToToday()
        }
        _pendingOpenToday.value = true
        _pendingFocusExerciseId.value = exerciseId
    }

    fun consumePendingFocusExerciseId() {
        _pendingFocusExerciseId.value = null
    }

    fun consumePendingOpenFocusedWorkout() {
        _pendingOpenFocusedWorkout.value = false
    }

    fun cancelSupplementSlotNotificationAndFollowUp(slotKey: String) {
        val slot = SupplementSlot.fromKey(slotKey)
        supplementAlarmScheduler.cancelSlotNotificationAndFollowUp(slot)
    }

    /**
     * Triggered from the Pre-Workout notification's "Start Workout" action button.
     * - Safeguard 1: Mutex-guarded so lockscreen double-taps never race or start duplicates.
     * - Safeguard 2: Rest days / missing templates navigate cleanly to Today without crashing.
     */
    fun handleStartWorkoutFromNotification() {
        resetDayToToday()
        _pendingOpenToday.value = true
        _pendingOpenFocusedWorkout.value = true
        viewModelScope.launch {
            if (!startWorkoutNotificationMutex.tryLock()) return@launch
            try {
                repository.ensureSeeded()
                val existingActive = repository.findActiveWorkoutReminderContext()
                if (existingActive != null) {
                    // Already active — focus that session cleanly without resetting or duplicating
                    selectDayOverride(existingActive.session.dayOfWeek)
                    val activeMeso = repository.observeActiveMesocycle().firstOrNull()
                    if (activeMeso != null && activeMeso.activeWeek != existingActive.session.weekNumber) {
                        repository.setActiveWeek(activeMeso.id, existingActive.session.weekNumber)
                    }
                    val existingDayExercises = repository.observeExercisesForDay(existingActive.session.dayOfWeek)
                        .firstOrNull()
                        .orEmpty()
                    val firstEx = existingDayExercises.firstOrNull()
                    syncLivePillFromContext(
                        context = existingActive,
                        firstExerciseId = firstEx?.id,
                        firstExerciseName = firstEx?.name?.let(TrainingCalculators::cleanExerciseDisplayName),
                        firstExerciseSetSummary = firstEx?.let { ex ->
                            val sets = TrainingCalculators.effectiveSetsForWeek(
                                ex.setsCount,
                                existingActive.session.weekNumber
                            )
                            if (sets > 0) "Set 1/$sets" else null
                        },
                        firstExerciseDefaultRestSeconds = firstEx?.restSeconds?.takeIf { it > 0 } ?: 90
                    )
                    return@launch
                }

                val meso = repository.observeActiveMesocycle().firstOrNull() ?: return@launch
                val todayDow = LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
                val todayExercises = repository.observeExercisesForDay(todayDow).firstOrNull().orEmpty()
                if (todayExercises.isEmpty()) {
                    // Rest day or empty template — open Today cleanly without starting a bogus lifting session
                    return@launch
                }

                val activeWeek = meso.activeWeek.coerceIn(1, 7)
                repository.startWorkoutSession(
                    mesocycleId = meso.id,
                    weekNumber = activeWeek,
                    dayOfWeek = todayDow
                )
                reminderScheduler.onWorkoutActivityAnchor()

                val startedContext = repository.findActiveWorkoutReminderContext()
                if (startedContext != null) {
                    val firstEx = todayExercises.firstOrNull()
                    syncLivePillFromContext(
                        context = startedContext,
                        firstExerciseId = firstEx?.id,
                        firstExerciseName = firstEx?.name?.let(TrainingCalculators::cleanExerciseDisplayName),
                        firstExerciseSetSummary = firstEx?.let { ex ->
                            val sets = TrainingCalculators.effectiveSetsForWeek(ex.setsCount, activeWeek)
                            if (sets > 0) "Set 1/$sets" else null
                        },
                        firstExerciseDefaultRestSeconds = firstEx?.let {
                            it.topSetRestSeconds ?: it.restSeconds
                        }?.takeIf { it > 0 } ?: 90
                    )
                }
            } finally {
                startWorkoutNotificationMutex.unlock()
            }
        }
    }

    private fun syncLivePillFromContext(
        context: com.martin.fitness.data.repository.ActiveWorkoutReminderContext,
        firstExerciseId: Long? = null,
        firstExerciseName: String? = null,
        firstExerciseSetSummary: String? = null,
        firstExerciseDefaultRestSeconds: Int = 90
    ) {
        restTimerController.syncActiveWorkoutSession(
            state = ActiveWorkoutLiveState(
                isActive = true,
                dayTitle = context.dayTitle,
                weekNumber = context.session.weekNumber,
                dayOfWeek = context.session.dayOfWeek,
                startedAtEpochMs = context.startedAtEpochMs,
                completedWorkingSets = context.completedWorkingSets,
                totalWorkingSets = context.totalWorkingSets,
                nextExerciseId = firstExerciseId,
                nextExerciseName = firstExerciseName,
                nextExerciseSetSummary = firstExerciseSetSummary,
                nextExerciseDefaultRestSeconds = firstExerciseDefaultRestSeconds
            ),
            resetUserDismissal = true
        )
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
        savedStateHandle[KEY_MANUAL_DAY_OVERRIDE] = WorkoutSessionLifecycle.normalizeDayOverride(
            calendarDayOfWeek = todayDow,
            selectedDayOfWeek = dayOfWeek
        )
    }

    fun resetDayToToday() {
        savedStateHandle[KEY_MANUAL_DAY_OVERRIDE] = null
    }

    fun adjustTimer(deltaSeconds: Int) = restTimerController.adjust(deltaSeconds)
    fun toggleTimerPause() = restTimerController.togglePause()
    fun dismissTimer() = restTimerController.dismiss()

    fun startUpdateDownload(release: AppUpdateRelease) {
        autoUpdateScheduler.enqueueOneTapInstall(release)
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

    companion object {
        private const val KEY_MANUAL_DAY_OVERRIDE = "manual_day_override"
    }
}
