package com.martin.fitness.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.local.PostLegFlushLogEntity
import com.martin.fitness.data.local.WorkoutSetLogEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.repository.SetLogBatchUpdate
import com.martin.fitness.domain.HistoricalSetPoint
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.timer.RestTimerController
import com.martin.fitness.ui.timer.RestTimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodaySetUiRow(
    val setNumber: Int,
    val isTopSet: Boolean,
    val isBackOffSet: Boolean,
    val targetRepRange: String,
    val weightKg: Double?,
    val reps: Int?,
    val rir: Double?,
    val isCompleted: Boolean,
    val isPr: Boolean = false,
    val previousWeekGhost: String?,
    val previousWeekWeightKg: Double?,
    val previousWeekReps: Int?,
    val suggestedBackOffKg: Double?,
    val suggestedDeloadKg: Double?,
    val ghostWeightKg: Double? = null,
    val ghostReps: Int? = null
)

data class TodayExerciseUiItem(
    val exercise: ExercisePlanEntity,
    val effectiveSetCount: Int,
    val completedSetCount: Int,
    val isAllCompleted: Boolean,
    val bestTodaySummary: String?,
    val showLengthenedPartialsBadge: Boolean,
    val suggestedBackOffKg: Double?,
    val hasFillableLastWeekSets: Boolean,
    val hasFillableDeloadSets: Boolean,
    val sets: List<TodaySetUiRow>
)

data class ExerciseHistorySetUi(
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val rir: Double?,
    val estimated1Rm: Double
)

data class ExerciseHistorySessionUi(
    val mesocycleId: Long,
    val mesocycleLabel: String,
    val weekNumber: Int,
    val sets: List<ExerciseHistorySetUi>,
    val peakSession1Rm: Double
)

data class ExerciseHistoryBestUi(
    val weightKg: Double,
    val reps: Int,
    val estimated1Rm: Double,
    val sessionLabel: String
)

data class HistorySparklinePoint(
    val label: String,
    val peak1Rm: Double
)

data class ExerciseHistorySheetState(
    val exercise: ExercisePlanEntity,
    val sessions: List<ExerciseHistorySessionUi>,
    val bestAllTime: ExerciseHistoryBestUi?,
    val sparklinePoints: List<HistorySparklinePoint>
)

data class TodayUiState(
    val isLoading: Boolean = true,
    val mesocycle: MesocycleEntity? = null,
    val selectedDayOfWeek: Int = LocalDate.now().dayOfWeek.value,
    val activeWeek: Int = 1,
    val exercises: List<TodayExerciseUiItem> = emptyList(),
    val cardioEntries: List<CardioPlyoLogEntity> = emptyList(),
    val postLegFlush: PostLegFlushLogEntity? = null,
    val timerState: RestTimerState = RestTimerState()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val restTimerController: RestTimerController
) : ViewModel() {

    private val selectedDayFlow = MutableStateFlow(LocalDate.now().dayOfWeek.value.coerceIn(1, 7))
    private val selectedHistoryExerciseFlow = MutableStateFlow<ExercisePlanEntity?>(null)

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val mesocycleAndDayFlow = combine(
        repository.observeActiveMesocycle(),
        selectedDayFlow
    ) { meso, day -> meso to day }

    private val dayDataFlow = mesocycleAndDayFlow.flatMapLatest { (meso, day) ->
        if (meso == null) {
            flowOf(TodayUiState(isLoading = true, selectedDayOfWeek = day))
        } else {
            val activeWeek = meso.activeWeek.coerceIn(1, 7)
            val prevWeek = (activeWeek - 1).coerceAtLeast(0)
            val prevLogsFlow = if (prevWeek >= 1) {
                repository.observeSetLogsForDay(meso.id, prevWeek, day)
            } else {
                flowOf(emptyList())
            }

            val exercisesForDayFlow = repository.observeExercisesForDay(day)

            val baseDayFlow = combine(
                exercisesForDayFlow,
                repository.observeSetLogsForDay(meso.id, activeWeek, day),
                prevLogsFlow,
                repository.observeCardioForDay(meso.id, activeWeek, day),
                repository.observePostLegFlush(meso.id, activeWeek, day)
            ) { exercises, currentLogs, prevLogs, cardioEntries, flush ->
                DayBundle(exercises, currentLogs, prevLogs, cardioEntries, flush)
            }

            val dayHistoryFlow = exercisesForDayFlow
                .map { list -> list.map { it.id } }
                .distinctUntilChanged()
                .flatMapLatest { ids -> repository.observeHistoryForExercises(ids) }

            combine(baseDayFlow, dayHistoryFlow) { bundle, allLoggedSets ->
                val exercises = bundle.exercises
                val currentLogs = bundle.currentLogs
                val prevLogs = bundle.prevLogs
                val cardioEntries = bundle.cardioEntries
                val flush = bundle.flush

                val spec = TrainingCalculators.weekWaveSpec(activeWeek)
                val currentByKey = currentLogs.associateBy { it.exerciseId to it.setNumber }
                val prevByKey = prevLogs.associateBy { it.exerciseId to it.setNumber }
                val loggedByExercise = allLoggedSets.groupBy { it.exerciseId }

                val uiExercises = exercises.map { exercise ->
                    val effectiveSets = TrainingCalculators.effectiveSetsForWeek(
                        baseSets = exercise.setsCount,
                        weekNumber = activeWeek
                    )
                    val set1Log = currentByKey[exercise.id to 1]
                    val backOffSuggestion = if (exercise.isTopSetAnchor && set1Log?.weightKg != null && set1Log.weightKg > 0.0) {
                        TrainingCalculators.calculateBackOffWeight(set1Log.weightKg)
                    } else {
                        null
                    }

                    val priorSessionHistory = loggedByExercise[exercise.id].orEmpty()
                        .filter { hist ->
                            hist.mesocycleId < meso.id ||
                                (hist.mesocycleId == meso.id && hist.weekNumber < activeWeek)
                        }
                        .mapNotNull { hist ->
                            val w = hist.weightKg
                            val r = hist.reps
                            if (w != null && r != null && w > 0.0 && r > 0) {
                                HistoricalSetPoint(w, r)
                            } else {
                                null
                            }
                        }

                    val setRows = (1..effectiveSets).map { setNum ->
                        val log = currentByKey[exercise.id to setNum]
                        val prev = prevByKey[exercise.id to setNum]
                        val ghost = if (prev?.weightKg != null && prev.reps != null) {
                            "Last: ${TrainingCalculators.formatWeight(prev.weightKg)}×${prev.reps}"
                        } else if (prev?.weightKg != null) {
                            "Last: ${TrainingCalculators.formatWeight(prev.weightKg)} kg"
                        } else {
                            null
                        }

                        val isTopSet = exercise.isTopSetAnchor && setNum == 1
                        val isBackOff = exercise.isTopSetAnchor && setNum > 1
                        val targetRep = when {
                            isTopSet && !exercise.topSetRepRange.isNullOrBlank() -> exercise.topSetRepRange
                            isBackOff && !exercise.backOffRepRange.isNullOrBlank() -> exercise.backOffRepRange
                            else -> exercise.repRangeLabel
                        }

                        val deloadSuggested = if (spec.isDeload && prev?.weightKg != null && prev.weightKg > 0.0) {
                            TrainingCalculators.calculateBackOffWeight(prev.weightKg, reductionFraction = 0.15)
                        } else {
                            null
                        }

                        // Auto-cascade Set 1 weight (and optionally reps) onto uncompleted Sets 2..N of straight-set exercises
                        val isStraightSetCascade = !exercise.isTopSetAnchor && setNum > 1 && log?.isCompleted != true
                        val cascadedWeightKg = if (isStraightSetCascade && set1Log?.weightKg != null && set1Log.weightKg > 0.0) {
                            set1Log.weightKg
                        } else {
                            null
                        }
                        val cascadedReps = if (isStraightSetCascade && set1Log?.reps != null && set1Log.reps > 0) {
                            set1Log.reps
                        } else {
                            null
                        }

                        val ghostWeightKg = when {
                            isBackOff && backOffSuggestion != null -> backOffSuggestion
                            deloadSuggested != null -> deloadSuggested
                            cascadedWeightKg != null -> cascadedWeightKg
                            prev?.weightKg != null && prev.weightKg > 0.0 -> prev.weightKg
                            else -> null
                        }
                        val ghostReps = when {
                            cascadedReps != null -> cascadedReps
                            prev?.reps != null && prev.reps > 0 -> prev.reps
                            else -> null
                        }

                        val isPr = if (
                            log?.isCompleted == true &&
                            log.weightKg != null &&
                            log.reps != null &&
                            priorSessionHistory.isNotEmpty()
                        ) {
                            val earlierToday = currentLogs
                                .filter { it.exerciseId == exercise.id && it.setNumber < setNum && it.isCompleted }
                                .mapNotNull { earlier ->
                                    val w = earlier.weightKg
                                    val r = earlier.reps
                                    if (w != null && r != null) HistoricalSetPoint(w, r) else null
                                }
                            TrainingCalculators.isNewPr(
                                currentWeight = log.weightKg,
                                currentReps = log.reps,
                                historicalSets = priorSessionHistory + earlierToday
                            )
                        } else {
                            false
                        }

                        TodaySetUiRow(
                            setNumber = setNum,
                            isTopSet = isTopSet,
                            isBackOffSet = isBackOff,
                            targetRepRange = targetRep,
                            weightKg = log?.weightKg,
                            reps = log?.reps,
                            rir = log?.rir,
                            isCompleted = log?.isCompleted ?: false,
                            isPr = isPr,
                            previousWeekGhost = ghost,
                            previousWeekWeightKg = prev?.weightKg,
                            previousWeekReps = prev?.reps,
                            suggestedBackOffKg = if (isBackOff) backOffSuggestion else null,
                            suggestedDeloadKg = deloadSuggested,
                            ghostWeightKg = ghostWeightKg,
                            ghostReps = ghostReps
                        )
                    }

                    val completedSetCount = setRows.count { it.isCompleted }
                    val isAllCompleted = effectiveSets > 0 && completedSetCount >= effectiveSets
                    val bestTodaySet = setRows
                        .filter { it.isCompleted && (it.weightKg ?: 0.0) > 0.0 && (it.reps ?: 0) > 0 }
                        .maxByOrNull { row ->
                            TrainingCalculators.calculateEpley1Rm(row.weightKg ?: 0.0, row.reps ?: 0)
                        }
                    val bestTodaySummary = bestTodaySet?.let { best ->
                        "${TrainingCalculators.formatWeight(best.weightKg!!)}×${best.reps}"
                    }

                    val hasFillableLastWeek = setRows.any { row ->
                        !row.isCompleted && (row.previousWeekWeightKg != null || row.previousWeekReps != null)
                    }
                    val hasFillableDeload = spec.isDeload && setRows.any { row ->
                        !row.isCompleted && row.suggestedDeloadKg != null
                    }

                    TodayExerciseUiItem(
                        exercise = exercise,
                        effectiveSetCount = effectiveSets,
                        completedSetCount = completedSetCount,
                        isAllCompleted = isAllCompleted,
                        bestTodaySummary = bestTodaySummary,
                        showLengthenedPartialsBadge = spec.partialsActive && exercise.isLengthenedPartialsEligible,
                        suggestedBackOffKg = backOffSuggestion,
                        hasFillableLastWeekSets = hasFillableLastWeek,
                        hasFillableDeloadSets = hasFillableDeload,
                        sets = setRows
                    )
                }

                TodayUiState(
                    isLoading = false,
                    mesocycle = meso,
                    selectedDayOfWeek = day,
                    activeWeek = activeWeek,
                    exercises = uiExercises,
                    cardioEntries = cardioEntries,
                    postLegFlush = flush
                )
            }
        }
    }

    val uiState: StateFlow<TodayUiState> = combine(
        dayDataFlow,
        restTimerController.state
    ) { state, timer ->
        state.copy(timerState = timer)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState()
    )

    val historySheetState: StateFlow<ExerciseHistorySheetState?> = selectedHistoryExerciseFlow
        .flatMapLatest { exercise ->
            if (exercise == null) {
                flowOf(null)
            } else {
                combine(
                    repository.observeHistoryForExercise(exercise.id),
                    repository.observeAllMesocycles()
                ) { logs, mesocycles ->
                    val mesoNames = mesocycles.associateBy { it.id }
                    val validLogs = logs.filter {
                        (it.weightKg ?: 0.0) > 0.0 && (it.reps ?: 0) > 0
                    }

                    val grouped = validLogs
                        .groupBy { it.mesocycleId to it.weekNumber }
                        .entries
                        .sortedWith(
                            compareByDescending<Map.Entry<Pair<Long, Int>, List<WorkoutSetLogEntity>>> { it.key.first }
                                .thenByDescending { it.key.second }
                        )
                        .map { (key, sessionLogs) ->
                            val (mesoId, weekNum) = key
                            val mesoLabel = mesoNames[mesoId]?.name?.substringBefore(" —") ?: "Meso $mesoId"
                            val uiSets = sessionLogs.sortedBy { it.setNumber }.map { setLog ->
                                val w = setLog.weightKg ?: 0.0
                                val r = setLog.reps ?: 0
                                ExerciseHistorySetUi(
                                    setNumber = setLog.setNumber,
                                    weightKg = w,
                                    reps = r,
                                    rir = setLog.rir,
                                    estimated1Rm = TrainingCalculators.calculateEpley1Rm(w, r)
                                )
                            }
                            ExerciseHistorySessionUi(
                                mesocycleId = mesoId,
                                mesocycleLabel = mesoLabel,
                                weekNumber = weekNum,
                                sets = uiSets,
                                peakSession1Rm = uiSets.maxOfOrNull { it.estimated1Rm } ?: 0.0
                            )
                        }

                    val bestAllTime = grouped
                        .flatMap { session ->
                            session.sets.map { set ->
                                ExerciseHistoryBestUi(
                                    weightKg = set.weightKg,
                                    reps = set.reps,
                                    estimated1Rm = set.estimated1Rm,
                                    sessionLabel = "${session.mesocycleLabel} • W${session.weekNumber}"
                                )
                            }
                        }
                        .maxByOrNull { it.estimated1Rm }

                    val sparkline = grouped
                        .asReversed()
                        .map { session ->
                            HistorySparklinePoint(
                                label = "M${session.mesocycleId}W${session.weekNumber}",
                                peak1Rm = session.peakSession1Rm
                            )
                        }

                    ExerciseHistorySheetState(
                        exercise = exercise,
                        sessions = grouped,
                        bestAllTime = bestAllTime,
                        sparklinePoints = sparkline
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    fun openExerciseHistory(exercise: ExercisePlanEntity) {
        selectedHistoryExerciseFlow.value = exercise
    }

    fun closeExerciseHistory() {
        selectedHistoryExerciseFlow.value = null
    }

    fun selectDay(dayOfWeek: Int) {
        selectedDayFlow.value = dayOfWeek.coerceIn(1, 7)
    }

    fun selectWeek(weekNumber: Int) {
        val meso = uiState.value.mesocycle ?: return
        viewModelScope.launch {
            repository.setActiveWeek(meso.id, weekNumber)
        }
    }

    fun updateSet(
        exercise: ExercisePlanEntity,
        setNumber: Int,
        weightKg: Double?,
        reps: Int?,
        rir: Double?,
        isCompleted: Boolean,
        startRestTimer: Boolean = false
    ) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.upsertSetLog(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                exerciseId = exercise.id,
                setNumber = setNumber,
                weightKg = weightKg,
                reps = reps,
                rir = rir,
                isCompleted = isCompleted
            )
        }
        if (startRestTimer && isCompleted) {
            val allOtherSetsCompleted = state.exercises.all { exItem ->
                exItem.sets.all { row ->
                    (exItem.exercise.id == exercise.id && row.setNumber == setNumber) || row.isCompleted
                }
            }
            if (allOtherSetsCompleted && state.exercises.isNotEmpty()) {
                // Entire workout is complete — dismiss any running rest timer instead of starting a new one
                restTimerController.dismiss()
            } else {
                val restDuration = if (setNumber == 1 && exercise.topSetRestSeconds != null) {
                    exercise.topSetRestSeconds
                } else {
                    exercise.restSeconds
                }
                if (restDuration > 0) {
                    restTimerController.start(restDuration, exercise.name)
                }
            }
        }
    }

    fun applyBackOffToRemainingSets(item: TodayExerciseUiItem) {
        val backOffKg = item.suggestedBackOffKg ?: return
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val updates = item.sets.filter { it.isBackOffSet }.map { setRow ->
            SetLogBatchUpdate(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                exerciseId = item.exercise.id,
                setNumber = setRow.setNumber,
                weightKg = backOffKg,
                reps = setRow.reps,
                rir = setRow.rir,
                isCompleted = setRow.isCompleted
            )
        }
        viewModelScope.launch {
            repository.upsertSetLogsBatch(updates)
        }
    }

    fun fillExerciseFromLastWeek(item: TodayExerciseUiItem) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val updates = item.sets
            .filter { !it.isCompleted && (it.previousWeekWeightKg != null || it.previousWeekReps != null) }
            .map { setRow ->
                SetLogBatchUpdate(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek,
                    exerciseId = item.exercise.id,
                    setNumber = setRow.setNumber,
                    weightKg = setRow.previousWeekWeightKg ?: setRow.weightKg,
                    reps = setRow.previousWeekReps ?: setRow.reps,
                    rir = setRow.rir,
                    isCompleted = false
                )
            }
        viewModelScope.launch {
            repository.upsertSetLogsBatch(updates)
        }
    }

    fun fillExerciseForDeload(item: TodayExerciseUiItem) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val updates = item.sets
            .filter { !it.isCompleted && it.suggestedDeloadKg != null }
            .map { setRow ->
                SetLogBatchUpdate(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek,
                    exerciseId = item.exercise.id,
                    setNumber = setRow.setNumber,
                    weightKg = setRow.suggestedDeloadKg,
                    reps = setRow.previousWeekReps ?: setRow.reps,
                    rir = setRow.rir,
                    isCompleted = false
                )
            }
        viewModelScope.launch {
            repository.upsertSetLogsBatch(updates)
        }
    }

    fun swapExercise(exercise: ExercisePlanEntity, alternativeName: String) {
        viewModelScope.launch {
            repository.swapExerciseWithAlternative(exercise, alternativeName)
        }
    }

    fun updateWeightStep(exercise: ExercisePlanEntity, stepKg: Double) {
        viewModelScope.launch {
            repository.updateExerciseWeightStep(exercise, stepKg)
        }
    }

    fun updateMachineNote(exercise: ExercisePlanEntity, note: String) {
        viewModelScope.launch {
            repository.updateExerciseMachineNote(exercise, note)
        }
    }

    fun updateCardioLog(entity: CardioPlyoLogEntity) {
        viewModelScope.launch {
            repository.updateCardioPlyoLog(entity)
        }
    }

    fun updatePostLegFlush(treadmillDone: Boolean, couchStretchDone: Boolean) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.upsertPostLegFlush(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                treadmillDone = treadmillDone,
                couchStretchDone = couchStretchDone
            )
        }
    }

    fun adjustTimer(deltaSeconds: Int) = restTimerController.adjust(deltaSeconds)
    fun toggleTimerPause() = restTimerController.togglePause()
    fun dismissTimer() = restTimerController.dismiss()
}

private data class DayBundle(
    val exercises: List<ExercisePlanEntity>,
    val currentLogs: List<WorkoutSetLogEntity>,
    val prevLogs: List<WorkoutSetLogEntity>,
    val cardioEntries: List<CardioPlyoLogEntity>,
    val flush: PostLegFlushLogEntity?
)
