package com.martin.fitness.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.catalog.ExerciseCatalogRepository
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.local.PostLegFlushLogEntity
import com.martin.fitness.data.local.SessionExerciseSwapEntity
import com.martin.fitness.data.local.WorkoutSessionEntity
import com.martin.fitness.data.local.WorkoutSetLogEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.repository.SetLogBatchUpdate
import com.martin.fitness.domain.CatalogExercise
import com.martin.fitness.domain.DayWarmupProtocol
import com.martin.fitness.domain.DayWarmupProtocols
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.Estimated1RmCalculator
import com.martin.fitness.domain.HistoricalSetPoint
import com.martin.fitness.domain.ProgressionCalculator
import com.martin.fitness.domain.ProgressionRecommendation
import com.martin.fitness.domain.ProgressionSetSample
import com.martin.fitness.domain.SessionSetTonnagePoint
import com.martin.fitness.domain.SessionStatsCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.notifications.ActiveWorkoutLiveState
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

private val LEADING_SET_COUNT_REGEX = Regex("^\\d+\\s*[×xX]\\s*")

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

data class TodayWarmupUiRow(
    val setNumber: Int, // negative: -1 = W1, -2 = W2, ...
    val warmupIndex: Int, // 1, 2, ...
    val weightKg: Double?,
    val reps: Int?,
    val isCompleted: Boolean,
    val ghostWeightKg: Double?,
    val ghostReps: Int
)

data class PriorWarmupSetUi(
    val warmupIndex: Int,
    val weightKg: Double?,
    val reps: Int?
)

data class PriorWorkingSetUi(
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int?,
    val rir: Double?,
    val estimated1RmLabel: String
)

data class PriorExerciseSessionUi(
    val dateLabel: String,
    val splitTitle: String,
    val warmups: List<PriorWarmupSetUi>,
    val workingSets: List<PriorWorkingSetUi>
)

data class TodayExerciseUiItem(
    val exercise: ExercisePlanEntity,
    val displayName: String,
    val activeSwap: SessionExerciseSwapEntity?,
    val effectiveSetCount: Int,
    val completedSetCount: Int,
    val isAllCompleted: Boolean,
    val bestTodaySummary: String?,
    val showLengthenedPartialsBadge: Boolean,
    val suggestedBackOffKg: Double?,
    val hasFillableLastWeekSets: Boolean,
    val hasFillableDeloadSets: Boolean,
    val progressionRecommendation: ProgressionRecommendation? = null,
    val progressionBumpFromPrevWeekKg: Double? = null,
    val lastSessionHistory: PriorExerciseSessionUi? = null,
    val warmupSets: List<TodayWarmupUiRow>,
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
    val workoutSession: WorkoutSessionEntity? = null,
    val previousWeekSessionTonnageKg: Double? = null,
    val warmupProtocol: DayWarmupProtocol? = null,
    val checkedWarmupDrillIds: Set<String> = emptySet()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val restTimerController: RestTimerController,
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler,
    private val supplementAlarmScheduler: SupplementAlarmScheduler,
    private val warmupChecklistPreferences: WarmupChecklistPreferences,
    private val catalogRepository: ExerciseCatalogRepository
) : ViewModel() {

    val catalogExercises: StateFlow<List<CatalogExercise>> = catalogRepository.catalogFlow

    private val selectedDayFlow = MutableStateFlow(LocalDate.now().dayOfWeek.value.coerceIn(1, 7))
    private val selectedHistoryExerciseFlow = MutableStateFlow<ExercisePlanEntity?>(null)
    private val _wrapUpAutoOpenEvent = MutableStateFlow<Long?>(null)
    val wrapUpAutoOpenEvent: StateFlow<Long?> = _wrapUpAutoOpenEvent
    private val setWriteMutex = Mutex()

    init {
        viewModelScope.launch { repository.ensureSeeded() }
        viewModelScope.launch { catalogRepository.ensureLoaded() }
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
                .flatMapLatest { ids -> repository.observeFullHistoryForExercises(ids) }

            val swapsFlow = combine(
                repository.observeSwapsForDay(meso.id, activeWeek, day),
                repository.observeAllSwaps()
            ) { daySwaps, allSwaps -> daySwaps to allSwaps }

            val prevSessionFlow = if (prevWeek >= 1) {
                repository.observeWorkoutSession(meso.id, prevWeek, day)
            } else {
                flowOf(null)
            }
            val sessionsFlow = combine(
                repository.observeWorkoutSession(meso.id, activeWeek, day),
                prevSessionFlow
            ) { currentSession, prevSession -> currentSession to prevSession }

            val warmupCheckedFlow = warmupChecklistPreferences.observeCheckedIds(
                mesocycleId = meso.id,
                weekNumber = activeWeek,
                dayOfWeek = day
            )

            combine(
                baseDayFlow,
                dayHistoryFlow,
                swapsFlow,
                sessionsFlow,
                warmupCheckedFlow
            ) { bundle, allLoggedSets, (daySwaps, allSwaps), (currentSession, prevSession), checkedWarmupIds ->
                val exercises = bundle.exercises
                val currentLogs = bundle.currentLogs
                val prevLogs = bundle.prevLogs
                val cardioEntries = bundle.cardioEntries
                val flush = bundle.flush

                val spec = TrainingCalculators.weekWaveSpec(activeWeek)
                val currentWorkingLogs = currentLogs.filter { !it.isWarmup && it.setNumber > 0 }
                val currentWarmupLogs = currentLogs.filter { it.isWarmup || it.setNumber < 0 }
                val prevWorkingLogs = prevLogs.filter { !it.isWarmup && it.setNumber > 0 }

                val currentByKey = currentWorkingLogs.associateBy { it.exerciseId to it.setNumber }
                val prevByKey = prevWorkingLogs.associateBy { it.exerciseId to it.setNumber }
                val warmupsByExercise = currentWarmupLogs.groupBy { it.exerciseId }
                val daySwapByExercise = daySwaps.associateBy { it.exercisePlanId }
                val allSwappedKeys = allSwaps.map {
                    SwapSessionKey(it.mesocycleId, it.weekNumber, it.dayOfWeek, it.exercisePlanId)
                }.toSet()
                val loggedByExercise = allLoggedSets
                    .filter { !it.isWarmup && it.setNumber > 0 }
                    .groupBy { it.exerciseId }
                val allLoggedWithWarmupsByExercise = allLoggedSets.groupBy { it.exerciseId }

                val prevWeekComputedTonnage = prevSession?.totalTonnageKg?.takeIf { it > 0.0 }
                    ?: SessionStatsCalculator.calculateWorkingTonnageKg(
                        prevWorkingLogs.map { log ->
                            SessionSetTonnagePoint(
                                weightKg = log.weightKg,
                                reps = log.reps,
                                isCompleted = log.isCompleted,
                                isWarmup = log.isWarmup
                            )
                        }
                    ).takeIf { it > 0.0 }

                val uiExercises = exercises.map { exercise ->
                    val activeSwap = daySwapByExercise[exercise.id]
                    val cleanedPlannedName = TrainingCalculators.cleanExerciseDisplayName(exercise.name)
                    val displayName = activeSwap?.swappedExerciseName
                        ?.let { TrainingCalculators.cleanExerciseDisplayName(it) }
                        ?: cleanedPlannedName
                    val isSwappedToday = activeSwap != null
                    val weightStepKg = exercise.weightStepKg.takeIf { it > 0.0 } ?: 2.5

                    val effectiveSets = TrainingCalculators.effectiveSetsForWeek(
                        baseSets = exercise.setsCount,
                        weekNumber = activeWeek
                    )
                    val set1Log = currentByKey[exercise.id to 1]
                    val prevSet1Log = prevByKey[exercise.id to 1]
                    val backOffSuggestion = if (exercise.isTopSetAnchor && set1Log?.weightKg != null && set1Log.weightKg > 0.0) {
                        TrainingCalculators.calculateBackOffWeight(
                            topSetWeightKg = set1Log.weightKg,
                            incrementKg = weightStepKg
                        )
                    } else {
                        null
                    }

                    // Exclude warm-up sets, uncompleted drafts, and any prior session that was swapped
                    val priorSessionHistory = loggedByExercise[exercise.id].orEmpty()
                        .filter { hist ->
                            val isEarlier = hist.mesocycleId < meso.id ||
                                (hist.mesocycleId == meso.id && hist.weekNumber < activeWeek)
                            val wasSwapped = SwapSessionKey(
                                hist.mesocycleId,
                                hist.weekNumber,
                                hist.dayOfWeek,
                                hist.exerciseId
                            ) in allSwappedKeys
                            isEarlier && !wasSwapped && !hist.isWarmup && hist.isCompleted
                        }
                        .mapNotNull { hist ->
                            val w = hist.weightKg
                            val r = hist.reps
                            if (w != null && r != null && w > 0.0 && r > 0) {
                                HistoricalSetPoint(w, r, isWarmup = false)
                            } else {
                                null
                            }
                        }

                    // Smart Double-Progression lookback: most recent completed non-deload prior week
                    val priorWeekProgression: ProgressionRecommendation? = if (!isSwappedToday && !spec.isDeload) {
                        val priorNonDeloadLogs = loggedByExercise[exercise.id].orEmpty()
                            .filter { hist ->
                                hist.mesocycleId == meso.id &&
                                    hist.weekNumber < activeWeek &&
                                    !TrainingCalculators.weekWaveSpec(hist.weekNumber).isDeload &&
                                    !hist.isWarmup &&
                                    hist.isCompleted &&
                                    SwapSessionKey(hist.mesocycleId, hist.weekNumber, hist.dayOfWeek, hist.exerciseId) !in allSwappedKeys
                            }
                        val latestPriorWeek = priorNonDeloadLogs.maxOfOrNull { it.weekNumber }
                        if (latestPriorWeek != null) {
                            val weekLogs = priorNonDeloadLogs.filter { it.weekNumber == latestPriorWeek }
                            ProgressionCalculator.evaluateProgression(
                                sets = weekLogs.map {
                                    ProgressionSetSample(
                                        setNumber = it.setNumber,
                                        weightKg = it.weightKg,
                                        reps = it.reps,
                                        rir = it.rir,
                                        isCompleted = it.isCompleted,
                                        isWarmup = it.isWarmup
                                    )
                                },
                                isTopSetAnchor = exercise.isTopSetAnchor,
                                expectedWorkingSets = TrainingCalculators.effectiveSetsForWeek(
                                    baseSets = exercise.setsCount,
                                    weekNumber = latestPriorWeek
                                ),
                                repSchemeLabel = exercise.repRangeLabel,
                                topSetRepRange = exercise.topSetRepRange,
                                weekNumber = latestPriorWeek,
                                weightStepKg = weightStepKg,
                                isSwappedSession = false
                            )
                        } else {
                            null
                        }
                    } else {
                        null
                    }

                    val warmupTargetWeight = set1Log?.weightKg?.takeIf { it > 0.0 }
                        ?: priorWeekProgression?.suggestedNextWeightKg
                        ?: prevSet1Log?.weightKg?.takeIf { it > 0.0 }
                    val warmupRows = warmupsByExercise[exercise.id].orEmpty()
                        .sortedByDescending { it.setNumber } // -1 (W1), -2 (W2), -3 (W3)...
                        .mapIndexed { idx, wLog ->
                            val warmupIndex = idx + 1
                            val rampFraction = when (warmupIndex) {
                                1 -> 0.50
                                2 -> 0.75
                                else -> 0.85
                            }
                            val defaultReps = when (warmupIndex) {
                                1 -> 6
                                2 -> 3
                                else -> 2
                            }
                            val ghostW = warmupTargetWeight?.let { target ->
                                TrainingCalculators.calculateWarmupWeight(
                                    workingTargetKg = target,
                                    fraction = rampFraction,
                                    stepKg = weightStepKg
                                )
                            }
                            TodayWarmupUiRow(
                                setNumber = wLog.setNumber,
                                warmupIndex = warmupIndex,
                                weightKg = wLog.weightKg,
                                reps = wLog.reps,
                                isCompleted = wLog.isCompleted,
                                ghostWeightKg = ghostW,
                                ghostReps = defaultReps
                            )
                        }

                    val setRows = (1..effectiveSets).map { setNum ->
                        val log = currentByKey[exercise.id to setNum]
                        val prev = if (isSwappedToday) null else prevByKey[exercise.id to setNum]
                        val ghost = if (prev?.weightKg != null && prev.reps != null) {
                            "Last: ${TrainingCalculators.formatWeight(prev.weightKg)}×${prev.reps}"
                        } else if (prev?.weightKg != null) {
                            "Last: ${TrainingCalculators.formatWeight(prev.weightKg)} kg"
                        } else {
                            null
                        }

                        val isTopSet = exercise.isTopSetAnchor && setNum == 1
                        val isBackOff = exercise.isTopSetAnchor && setNum > 1
                        val rawTargetRep = when {
                            isTopSet && !exercise.topSetRepRange.isNullOrBlank() -> exercise.topSetRepRange
                            isBackOff && !exercise.backOffRepRange.isNullOrBlank() -> exercise.backOffRepRange
                            else -> exercise.repRangeLabel
                        }
                        val targetRep = rawTargetRep
                            .replace(LEADING_SET_COUNT_REGEX, "")
                            .substringBefore(" ")
                            .trim()

                        val deloadSuggested = if (spec.isDeload && prev?.weightKg != null && prev.weightKg > 0.0) {
                            TrainingCalculators.calculateBackOffWeight(
                                topSetWeightKg = prev.weightKg,
                                reductionFraction = 0.15,
                                incrementKg = weightStepKg
                            )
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

                        val applyPriorBumpToSet1 = setNum == 1 && log?.isCompleted != true && priorWeekProgression != null
                        val ghostWeightKg = when {
                            applyPriorBumpToSet1 -> priorWeekProgression!!.suggestedNextWeightKg
                            isBackOff && backOffSuggestion != null -> backOffSuggestion
                            deloadSuggested != null -> deloadSuggested
                            cascadedWeightKg != null -> cascadedWeightKg
                            prev?.weightKg != null && prev.weightKg > 0.0 -> prev.weightKg
                            else -> null
                        }
                        val ghostReps = when {
                            applyPriorBumpToSet1 -> priorWeekProgression!!.targetLowerReps
                            cascadedReps != null -> cascadedReps
                            prev?.reps != null && prev.reps > 0 -> prev.reps
                            else -> null
                        }

                        val isPr = if (
                            !isSwappedToday &&
                            log?.isCompleted == true &&
                            !log.isWarmup &&
                            log.weightKg != null &&
                            log.reps != null &&
                            priorSessionHistory.isNotEmpty()
                        ) {
                            val earlierToday = currentWorkingLogs
                                .filter { it.exerciseId == exercise.id && it.setNumber < setNum && it.isCompleted }
                                .mapNotNull { earlier ->
                                    val w = earlier.weightKg
                                    val r = earlier.reps
                                    if (w != null && r != null) HistoricalSetPoint(w, r, isWarmup = false) else null
                                }
                            TrainingCalculators.isNewPr(
                                currentWeight = log.weightKg,
                                currentReps = log.reps,
                                historicalSets = priorSessionHistory + earlierToday,
                                isWarmup = false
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

                    val currentProgressionRec = if (isAllCompleted) {
                        ProgressionCalculator.evaluateProgression(
                            sets = setRows.map { row ->
                                ProgressionSetSample(
                                    setNumber = row.setNumber,
                                    weightKg = row.weightKg,
                                    reps = row.reps,
                                    rir = row.rir,
                                    isCompleted = row.isCompleted,
                                    isWarmup = false
                                )
                            },
                            isTopSetAnchor = exercise.isTopSetAnchor,
                            expectedWorkingSets = effectiveSets,
                            repSchemeLabel = exercise.repRangeLabel,
                            topSetRepRange = exercise.topSetRepRange,
                            weekNumber = activeWeek,
                            weightStepKg = weightStepKg,
                            isSwappedSession = isSwappedToday
                        )
                    } else {
                        null
                    }

                    val hasFillableLastWeek = !isSwappedToday && setRows.any { row ->
                        !row.isCompleted && (row.previousWeekWeightKg != null || row.previousWeekReps != null)
                    }
                    val hasFillableDeload = !isSwappedToday && spec.isDeload && setRows.any { row ->
                        !row.isCompleted && row.suggestedDeloadKg != null
                    }

                    // Most recent prior completed session (warm-ups + working sets) for inline Focused Mode card
                    val lastSessionHistory: PriorExerciseSessionUi? = if (isSwappedToday) {
                        null
                    } else {
                        val earlierLogs = allLoggedWithWarmupsByExercise[exercise.id].orEmpty()
                            .filter { hist ->
                                val isEarlier = hist.mesocycleId < meso.id ||
                                    (hist.mesocycleId == meso.id && hist.weekNumber < activeWeek)
                                val wasSwapped = SwapSessionKey(
                                    hist.mesocycleId,
                                    hist.weekNumber,
                                    hist.dayOfWeek,
                                    hist.exerciseId
                                ) in allSwappedKeys
                                isEarlier && !wasSwapped
                            }
                        val latestKey = earlierLogs
                            .filter { !it.isWarmup && it.setNumber > 0 && it.isCompleted && (it.weightKg != null || it.reps != null) }
                            .groupBy { Triple(it.mesocycleId, it.weekNumber, it.dayOfWeek) }
                            .keys
                            .maxWithOrNull(compareBy<Triple<Long, Int, Int>>({ it.first }, { it.second }, { it.third }))

                        if (latestKey != null) {
                            val sessionLogs = earlierLogs.filter {
                                it.mesocycleId == latestKey.first &&
                                    it.weekNumber == latestKey.second &&
                                    it.dayOfWeek == latestKey.third
                            }
                            val working = sessionLogs
                                .filter { !it.isWarmup && it.setNumber > 0 && (it.weightKg != null || it.reps != null) }
                                .sortedBy { it.setNumber }
                                .map { log ->
                                    PriorWorkingSetUi(
                                        setNumber = log.setNumber,
                                        weightKg = log.weightKg,
                                        reps = log.reps,
                                        rir = log.rir,
                                        estimated1RmLabel = Estimated1RmCalculator.format(log.weightKg, log.reps)
                                    )
                                }
                            if (working.isEmpty()) {
                                null
                            } else {
                                val warmups = sessionLogs
                                    .filter { (it.isWarmup || it.setNumber < 0) && (it.weightKg != null || it.reps != null) }
                                    .sortedByDescending { it.setNumber }
                                    .mapIndexed { idx, wLog ->
                                        PriorWarmupSetUi(
                                            warmupIndex = idx + 1,
                                            weightKg = wLog.weightKg,
                                            reps = wLog.reps
                                        )
                                    }
                                val completedEpoch = sessionLogs.mapNotNull { it.completedAtMillis }.maxOrNull()
                                val dateLabel = if (completedEpoch != null && completedEpoch > 0L) {
                                    val localDate = Instant.ofEpochMilli(completedEpoch)
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                                    formatHistoryDateWithOrdinal(localDate)
                                } else {
                                    "Week ${latestKey.second}"
                                }
                                PriorExerciseSessionUi(
                                    dateLabel = dateLabel,
                                    splitTitle = DefaultProgramSeed.dayMeta(latestKey.third).splitTitle,
                                    warmups = warmups,
                                    workingSets = working
                                )
                            }
                        } else {
                            null
                        }
                    }

                    TodayExerciseUiItem(
                        exercise = exercise,
                        displayName = displayName,
                        activeSwap = activeSwap,
                        effectiveSetCount = effectiveSets,
                        completedSetCount = completedSetCount,
                        isAllCompleted = isAllCompleted,
                        bestTodaySummary = bestTodaySummary,
                        showLengthenedPartialsBadge = spec.partialsActive && exercise.isLengthenedPartialsEligible,
                        suggestedBackOffKg = backOffSuggestion,
                        hasFillableLastWeekSets = hasFillableLastWeek,
                        hasFillableDeloadSets = hasFillableDeload,
                        progressionRecommendation = currentProgressionRec,
                        progressionBumpFromPrevWeekKg = if (set1Log?.isCompleted != true) priorWeekProgression?.bumpKg else null,
                        lastSessionHistory = lastSessionHistory,
                        warmupSets = warmupRows,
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
                    postLegFlush = flush,
                    workoutSession = currentSession,
                    previousWeekSessionTonnageKg = prevWeekComputedTonnage,
                    warmupProtocol = DayWarmupProtocols.forDay(day),
                    checkedWarmupDrillIds = checkedWarmupIds
                )
            }
        }
    }

    val timerState: StateFlow<RestTimerState> = restTimerController.state

    val uiState: StateFlow<TodayUiState> = dayDataFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState()
    )

    init {
        // Sync unified Android 16 / ColorOS Live Pill with active workout state on meaningful transitions only
        viewModelScope.launch {
            dayDataFlow
                .map { state ->
                    val session = state.workoutSession
                    val isLive = session?.startedAtEpochMs != null && session.completedAtEpochMs == null
                    val totalSets = state.exercises.sumOf { it.effectiveSetCount }
                    if (!isLive || totalSets <= 0) {
                        ActiveWorkoutLiveState(
                            isActive = false,
                            dayOfWeek = state.selectedDayOfWeek
                        )
                    } else {
                        val dayMeta = DefaultProgramSeed.dayMeta(state.selectedDayOfWeek)
                        val completedSets = state.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
                        val nextExItem = state.exercises.firstOrNull { !it.isAllCompleted }
                        val nextSetRow = nextExItem?.sets?.firstOrNull { !it.isCompleted }
                        val nextSetSummary = nextExItem?.let { ex ->
                            val nextSetNum = nextSetRow?.setNumber
                            if (nextSetNum != null) "Set $nextSetNum/${ex.effectiveSetCount}" else null
                        }
                        val nextDefaultRest = nextExItem?.let { ex ->
                            if (nextSetRow?.setNumber == 2 && ex.exercise.topSetRestSeconds != null) {
                                ex.exercise.topSetRestSeconds
                            } else {
                                ex.exercise.restSeconds
                            }
                        }?.takeIf { it > 0 } ?: 90
                        ActiveWorkoutLiveState(
                            isActive = true,
                            dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}",
                            weekNumber = state.activeWeek,
                            dayOfWeek = state.selectedDayOfWeek,
                            startedAtEpochMs = session.startedAtEpochMs!!,
                            completedWorkingSets = completedSets,
                            totalWorkingSets = totalSets,
                            nextExerciseId = nextExItem?.exercise?.id,
                            nextExerciseName = nextExItem?.displayName,
                            nextExerciseSetSummary = nextSetSummary,
                            nextExerciseDefaultRestSeconds = nextDefaultRest
                        )
                    }
                }
                .distinctUntilChanged()
                .collect { liveWorkout ->
                    restTimerController.syncActiveWorkoutSession(liveWorkout)
                }
        }
    }

    val historySheetState: StateFlow<ExerciseHistorySheetState?> = selectedHistoryExerciseFlow
        .flatMapLatest { exercise ->
            if (exercise == null) {
                flowOf(null)
            } else {
                combine(
                    repository.observeHistoryForExercise(exercise.id),
                    repository.observeAllMesocycles(),
                    repository.observeSwapsForExercise(exercise.id)
                ) { logs, mesocycles, swaps ->
                    val mesoNames = mesocycles.associateBy { it.id }
                    val swappedKeys = swaps.map {
                        SwapSessionKey(it.mesocycleId, it.weekNumber, it.dayOfWeek, it.exercisePlanId)
                    }.toSet()
                    val validLogs = logs.filter {
                        !it.isWarmup &&
                            it.setNumber > 0 &&
                            it.isCompleted &&
                            (it.weightKg ?: 0.0) > 0.0 &&
                            (it.reps ?: 0) > 0 &&
                            SwapSessionKey(it.mesocycleId, it.weekNumber, it.dayOfWeek, it.exerciseId) !in swappedKeys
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

    fun updateSet(
        exercise: ExercisePlanEntity,
        setNumber: Int,
        weightKg: Double?,
        reps: Int?,
        rir: Double?,
        isCompleted: Boolean? = null,
        startRestTimer: Boolean = false
    ) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val explicitComplete = isCompleted == true
        val wasAlreadyCompleted = state.exercises
            .firstOrNull { it.exercise.id == exercise.id }
            ?.sets
            ?.firstOrNull { it.setNumber == setNumber }
            ?.isCompleted == true
        val wasWorkoutComplete = state.exercises.isNotEmpty() && state.exercises.all { it.isAllCompleted }
        val allOtherSetsCompleted = state.exercises.all { exItem ->
            exItem.sets.all { row ->
                (exItem.exercise.id == exercise.id && row.setNumber == setNumber) || row.isCompleted
            }
        }
        val isNowCompletingWorkout = explicitComplete && !wasWorkoutComplete && allOtherSetsCompleted && state.exercises.isNotEmpty()

        viewModelScope.launch {
            setWriteMutex.withLock {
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
            if (explicitComplete) {
                repository.markSessionStartedIfNeeded(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek
                )
                reminderScheduler.onSetLogged()
            }
            if (isNowCompletingWorkout && state.workoutSession?.completedAtEpochMs == null) {
                // Open SessionWrapUpSheet in pre-commit review mode BEFORE committing completedAtEpochMs
                _wrapUpAutoOpenEvent.value = System.currentTimeMillis()
            }
        }
        // Safeguard 3: editing an already-completed set never re-triggers the rest timer.
        if (startRestTimer && explicitComplete && !wasAlreadyCompleted) {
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
                    val dayMeta = DefaultProgramSeed.dayMeta(state.selectedDayOfWeek)
                    val exUi = state.exercises.firstOrNull { it.exercise.id == exercise.id }
                    val nextRowSameEx = exUi?.sets
                        ?.firstOrNull { !it.isCompleted && it.setNumber != setNumber }
                    val targetExItem = if (nextRowSameEx != null) {
                        exUi
                    } else {
                        state.exercises.firstOrNull { it.exercise.id != exercise.id && !it.isAllCompleted }
                    }
                    val targetRow = nextRowSameEx ?: targetExItem?.sets?.firstOrNull { !it.isCompleted }
                    val targetTotalSets = targetExItem?.effectiveSetCount ?: exUi?.effectiveSetCount ?: exercise.setsCount
                    val nextSetPos = if (targetRow != null && targetTotalSets > 0) {
                        "Set ${targetRow.setNumber}/$targetTotalSets"
                    } else {
                        targetExItem?.displayName ?: "Next Set"
                    }
                    val targetWeight = targetRow?.weightKg?.takeIf { it > 0.0 }
                        ?: targetRow?.ghostWeightKg?.takeIf { it > 0.0 }
                        ?: (if (nextRowSameEx != null) weightKg?.takeIf { it > 0.0 } else null)
                    val repTarget = targetRow?.targetRepRange
                        ?.substringBefore(" ")
                        ?.takeIf { it.isNotBlank() }
                        ?: exercise.repRangeLabel.substringBefore(" ")
                    val nextSetTargetText = buildString {
                        append("Next: ")
                        append(nextSetPos)
                        if (targetWeight != null) {
                            append(" · ")
                            append(TrainingCalculators.formatWeight(targetWeight))
                            append(" kg × ")
                            append(repTarget)
                        } else if (repTarget.isNotBlank()) {
                            append(" · ")
                            append(repTarget)
                            append(" reps")
                        }
                    }
                    restTimerController.start(
                        seconds = restDuration,
                        exerciseName = targetExItem?.displayName
                            ?: exUi?.displayName
                            ?: TrainingCalculators.cleanExerciseDisplayName(exercise.name),
                        exerciseId = targetExItem?.exercise?.id ?: exercise.id,
                        nextSetLabel = nextSetPos,
                        nextSetTargetText = nextSetTargetText,
                        dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}"
                    )
                }
            }
        }
    }

    fun consumeWrapUpAutoOpen() {
        _wrapUpAutoOpenEvent.value = null
    }

    fun startWorkout() {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.startWorkoutSession(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek
            )
            reminderScheduler.onWorkoutActivityAnchor()
        }
    }

    fun resetSessionTimer() {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.resetWorkoutSessionTimer(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek
            )
            reminderScheduler.onWorkoutActivityAnchor()
        }
    }

    fun resumeWorkout() {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.resumeWorkoutSession(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek
            )
            reminderScheduler.onWorkoutActivityAnchor()
        }
    }

    fun finishWorkout(editedDurationMinutes: Int) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val tonnagePoints = state.exercises.flatMap { exItem ->
            exItem.sets.map { row ->
                SessionSetTonnagePoint(
                    weightKg = row.weightKg,
                    reps = row.reps,
                    isCompleted = row.isCompleted,
                    isWarmup = false
                )
            }
        }
        val totalTonnage = SessionStatsCalculator.calculateWorkingTonnageKg(tonnagePoints)
        restTimerController.dismiss()
        restTimerController.clearActiveWorkoutSession()
        viewModelScope.launch {
            reminderScheduler.cancelReminder(clearActivity = true)
            repository.finishWorkoutSession(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                editedDurationMinutes = editedDurationMinutes,
                totalTonnageKg = totalTonnage
            )
            // Smart Post-Workout Supplement Trigger
            supplementAlarmScheduler.triggerPostWorkoutStackIfDue()
        }
    }

    fun cancelAndClearWorkout() {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        restTimerController.dismiss()
        restTimerController.clearActiveWorkoutSession()
        viewModelScope.launch {
            reminderScheduler.cancelReminder(clearActivity = true)
            repository.cancelAndClearWorkout(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek
            )
            warmupChecklistPreferences.clearForSession(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek
            )
        }
    }

    fun toggleWarmupDrill(drillId: String) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            warmupChecklistPreferences.toggleDrill(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                drillId = drillId
            )
        }
    }

    fun updateSessionDurationMinutes(minutes: Int) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.updateSessionDuration(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                durationSeconds = (minutes.coerceIn(1, 240)) * 60
            )
        }
    }

    fun applyBackOffToRemainingSets(item: TodayExerciseUiItem) {
        val backOffKg = item.suggestedBackOffKg ?: return
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val updates = item.sets
            .filter { it.isBackOffSet && !it.isCompleted }
            .map { setRow ->
                SetLogBatchUpdate(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek,
                    exerciseId = item.exercise.id,
                    setNumber = setRow.setNumber,
                    weightKg = backOffKg,
                    reps = setRow.reps,
                    rir = setRow.rir,
                    isCompleted = false
                )
            }
        if (updates.isEmpty()) return
        viewModelScope.launch {
            setWriteMutex.withLock {
                repository.upsertSetLogsBatch(updates)
            }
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

    fun updateWarmupSet(
        exercise: ExercisePlanEntity,
        setNumber: Int,
        weightKg: Double?,
        reps: Int?,
        isCompleted: Boolean? = null
    ) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val explicitComplete = isCompleted == true
        viewModelScope.launch {
            setWriteMutex.withLock {
                repository.upsertSetLog(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek,
                    exerciseId = exercise.id,
                    setNumber = setNumber,
                    weightKg = weightKg,
                    reps = reps,
                    rir = null,
                    isCompleted = isCompleted,
                    isWarmup = true
                )
            }
            if (explicitComplete) {
                repository.markSessionStartedIfNeeded(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek
                )
                reminderScheduler.onSetLogged()
            }
        }
    }

    fun addWarmupSet(item: TodayExerciseUiItem, seedInitialPair: Boolean = false) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        val existingNumbers = item.warmupSets.map { it.setNumber }
        viewModelScope.launch {
            if (seedInitialPair && existingNumbers.isEmpty()) {
                // Seed W1 (-1) and W2 (-2) rows with empty values so ghost ramp-up loads appear immediately
                repository.upsertSetLog(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek,
                    exerciseId = item.exercise.id,
                    setNumber = -1,
                    weightKg = null,
                    reps = null,
                    rir = null,
                    isCompleted = false,
                    isWarmup = true
                )
                repository.upsertSetLog(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek,
                    exerciseId = item.exercise.id,
                    setNumber = -2,
                    weightKg = null,
                    reps = null,
                    rir = null,
                    isCompleted = false,
                    isWarmup = true
                )
            } else {
                val nextNeg = (existingNumbers.minOrNull() ?: 0) - 1
                repository.upsertSetLog(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek,
                    exerciseId = item.exercise.id,
                    setNumber = nextNeg,
                    weightKg = null,
                    reps = null,
                    rir = null,
                    isCompleted = false,
                    isWarmup = true
                )
            }
        }
    }

    fun deleteWarmupSet(exercise: ExercisePlanEntity, setNumber: Int) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.deleteSetLog(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                exerciseId = exercise.id,
                setNumber = setNumber
            )
        }
    }

    fun updateCarriageWeight(exercise: ExercisePlanEntity, carriageWeightKg: Double) {
        viewModelScope.launch {
            repository.updateExerciseCarriageWeight(exercise, carriageWeightKg)
        }
    }

    fun setSessionSwap(exercise: ExercisePlanEntity, swappedName: String, notes: String = "") {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.setSessionSwap(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                exercisePlanId = exercise.id,
                swappedExerciseName = swappedName,
                notes = notes
            )
        }
    }

    fun clearSessionSwap(exercise: ExercisePlanEntity) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            repository.clearSessionSwap(
                mesocycleId = meso.id,
                weekNumber = state.activeWeek,
                dayOfWeek = state.selectedDayOfWeek,
                exercisePlanId = exercise.id
            )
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

    fun startManualRestTimer(item: TodayExerciseUiItem, customSeconds: Int? = null) {
        val state = uiState.value
        val dayMeta = DefaultProgramSeed.dayMeta(state.selectedDayOfWeek)
        val nextRow = item.sets.firstOrNull { !it.isCompleted }
        val duration = (customSeconds ?: if (nextRow?.setNumber == 2 && item.exercise.topSetRestSeconds != null) {
            item.exercise.topSetRestSeconds
        } else {
            item.exercise.restSeconds
        }).coerceAtLeast(15)
        val nextSetPos = if (nextRow != null && item.effectiveSetCount > 0) {
            "Set ${nextRow.setNumber}/${item.effectiveSetCount}"
        } else {
            item.displayName
        }
        val targetWeight = nextRow?.weightKg?.takeIf { it > 0.0 } ?: nextRow?.ghostWeightKg?.takeIf { it > 0.0 }
        val repTarget = nextRow?.targetRepRange?.substringBefore(" ")?.takeIf { it.isNotBlank() }
            ?: item.exercise.repRangeLabel.substringBefore(" ")
        val nextSetTargetText = buildString {
            append("Next: ")
            append(nextSetPos)
            if (targetWeight != null) {
                append(" · ")
                append(TrainingCalculators.formatWeight(targetWeight))
                append(" kg × ")
                append(repTarget)
            } else if (repTarget.isNotBlank()) {
                append(" · ")
                append(repTarget)
                append(" reps")
            }
        }
        val meso = state.mesocycle
        if (meso != null && state.workoutSession?.startedAtEpochMs == null) {
            viewModelScope.launch {
                repository.markSessionStartedIfNeeded(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    dayOfWeek = state.selectedDayOfWeek
                )
            }
        }
        restTimerController.start(
            seconds = duration,
            exerciseId = item.exercise.id,
            exerciseName = item.displayName,
            nextSetLabel = nextSetPos,
            nextSetTargetText = nextSetTargetText,
            dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}"
        )
    }

    fun resetSetsForExercise(item: TodayExerciseUiItem) {
        val state = uiState.value
        val meso = state.mesocycle ?: return
        viewModelScope.launch {
            item.sets.forEach { row ->
                repository.deleteSetLog(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    exerciseId = item.exercise.id,
                    setNumber = row.setNumber
                )
            }
            item.warmupSets.forEach { wRow ->
                repository.deleteSetLog(
                    mesocycleId = meso.id,
                    weekNumber = state.activeWeek,
                    exerciseId = item.exercise.id,
                    setNumber = wRow.setNumber
                )
            }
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

private data class SwapSessionKey(
    val mesocycleId: Long,
    val weekNumber: Int,
    val dayOfWeek: Int,
    val exerciseId: Long
)

private val HistoryMonthDayFormatter = DateTimeFormatter.ofPattern("EEE, MMM", Locale.US)

private fun formatHistoryDateWithOrdinal(date: LocalDate): String {
    val day = date.dayOfMonth
    val suffix = when {
        day in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }
    return "${date.format(HistoryMonthDayFormatter)} $day$suffix"
}
