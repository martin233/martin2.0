package com.martin.fitness.ui.screens.prs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.local.BodyRecoveryLogEntity
import com.martin.fitness.data.local.BodyweightLogEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.BodyweightPoint
import com.martin.fitness.domain.CompletedSetVolumePoint
import com.martin.fitness.domain.RelativeStrengthCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.VolumeAuditResult
import com.martin.fitness.domain.VolumeSetItem
import com.martin.fitness.domain.WeeklyWeightPoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnchorProgressionUi(
    val exerciseId: Long,
    val exerciseName: String,
    val shortName: String,
    val weeklyEpley1Rm: Map<Int, Double>,
    val baseline1Rm: Double?,
    val peak1Rm: Double?,
    val gainKg: Double?,
    val gainPercent: Double?,
    val relativeStrengthRatio: Double? = null
)

data class BodyRecoveryWeekUi(
    val entity: BodyRecoveryLogEntity,
    val weeklyDeltaKg: Double?,
    val totalDeltaKg: Double?,
    val weeklyZone2Minutes: Int
)

data class PrsVolumeUiState(
    val isLoading: Boolean = true,
    val mesocycle: MesocycleEntity? = null,
    val activeWeek: Int = 1,
    val anchors: List<AnchorProgressionUi> = emptyList(),
    val volumeAudit: VolumeAuditResult = TrainingCalculators.auditWeeklyVolume(emptyList()),
    val completedVolumeAudit: VolumeAuditResult = TrainingCalculators.auditWeeklyVolume(emptyList()),
    val bodyLogs: List<BodyRecoveryWeekUi> = emptyList(),
    val bodyweightLogs: List<BodyweightLogEntity> = emptyList(),
    val latestBodyweightKg: Double? = null,
    val bodyweightSevenDayDeltaKg: Double? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PrsVolumeViewModel @Inject constructor(
    private val repository: FitnessRepository
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<PrsVolumeUiState> = repository.observeActiveMesocycle()
        .flatMapLatest { meso ->
            if (meso == null) {
                flowOf(PrsVolumeUiState(isLoading = true))
            } else {
                val activeWeek = meso.activeWeek.coerceIn(1, 7)
                val basePrsFlow = combine(
                    repository.observeAllExercises(),
                    repository.observeTopSetAnchors(),
                    repository.observeTopSetLogs(meso.id),
                    repository.observeBodyRecoveryLogs(meso.id),
                    repository.observeZone2Logs(meso.id)
                ) { allExercises, anchorExercises, topSetLogs, bodyLogs, zone2Logs ->
                    PrsBaseBundle(allExercises, anchorExercises, topSetLogs, bodyLogs, zone2Logs)
                }

                combine(
                    basePrsFlow,
                    repository.observeCompletedSetsForWeek(meso.id, activeWeek),
                    repository.observeSwapsForMesocycle(meso.id),
                    repository.observeBodyweightLogs()
                ) { bundle, completedSets, mesoSwaps, bodyweightLogs ->
                    val allExercises = bundle.allExercises
                    val anchorExercises = bundle.anchorExercises
                    val topSetLogs = bundle.topSetLogs
                    val bodyLogs = bundle.bodyLogs
                    val zone2Logs = bundle.zone2Logs

                    val bwPoints = bodyweightLogs.map { BodyweightPoint(it.dateIso, it.weightKg) }
                    val latestBw = bodyweightLogs.lastOrNull()?.weightKg
                    val bwSevenDayDelta = RelativeStrengthCalculator.calculateSevenDayDelta(bwPoints)
                    val zone = ZoneId.systemDefault()

                    val swappedAnchorWeeks = mesoSwaps
                        .map { it.weekNumber to it.exercisePlanId }
                        .toSet()

                    val logsByExercise = topSetLogs
                        .filter { !it.isWarmup && it.setNumber == 1 }
                        .groupBy { it.exerciseId }

                    val anchorUiList = anchorExercises.map { anchor ->
                        val exLogs = logsByExercise[anchor.id].orEmpty()
                        val byWeek = buildMap {
                            for (week in 1..7) {
                                if ((week to anchor.id) in swappedAnchorWeeks) continue
                                val log = exLogs.firstOrNull { it.weekNumber == week }
                                val w = log?.weightKg
                                val r = log?.reps
                                if (w != null && r != null && w > 0.0 && r > 0) {
                                    put(week, TrainingCalculators.calculateEpley1Rm(w, r))
                                }
                            }
                        }
                        val sortedValues = byWeek.entries.sortedBy { it.key }.map { it.value }
                        val baseline = sortedValues.firstOrNull()
                        val peakEntry = byWeek.maxByOrNull { it.value }
                        val peak = peakEntry?.value
                        val gainKg = if (baseline != null && peak != null) peak - baseline else null
                        val gainPct = if (baseline != null && baseline > 0.0 && gainKg != null) {
                            (gainKg / baseline) * 100.0
                        } else {
                            null
                        }

                        val peakLogDateIso = peakEntry?.key?.let { peakWeek ->
                            exLogs.firstOrNull { it.weekNumber == peakWeek }?.completedAtMillis?.let { millis ->
                                Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()
                            }
                        }
                        val resolvedBw = RelativeStrengthCalculator.resolveBodyweightForDate(bwPoints, peakLogDateIso)
                        val relStrength = peak?.let { RelativeStrengthCalculator.calculateRatio(it, resolvedBw) }

                        AnchorProgressionUi(
                            exerciseId = anchor.id,
                            exerciseName = anchor.name,
                            shortName = abbreviateAnchorName(anchor.name),
                            weeklyEpley1Rm = byWeek,
                            baseline1Rm = baseline,
                            peak1Rm = peak,
                            gainKg = gainKg,
                            gainPercent = gainPct,
                            relativeStrengthRatio = relStrength
                        )
                    }

                    val audit = TrainingCalculators.auditWeeklyVolume(
                        allExercises.map { VolumeSetItem(it.muscleGroup, it.setsCount) }
                    )

                    val exerciseById = allExercises.associateBy { it.id }
                    val completedPoints = completedSets.mapNotNull { log ->
                        exerciseById[log.exerciseId]?.let { ex ->
                            CompletedSetVolumePoint(
                                muscleGroup = ex.muscleGroup,
                                isWarmup = log.isWarmup
                            )
                        }
                    }
                    val completedAudit = TrainingCalculators.auditCompletedWorkingSets(completedPoints)

                    val deltas = TrainingCalculators.calculateSkipProofWeightDeltas(
                        bodyLogs.map { WeeklyWeightPoint(it.weekNumber, it.fastedWeightKg) }
                    ).associateBy { it.weekNumber }

                    val zone2MinutesByWeek = zone2Logs
                        .filter { it.isCompleted || (it.durationMinutes ?: 0) > 0 }
                        .groupBy { it.weekNumber }
                        .mapValues { (_, list) ->
                            list.sumOf { if (it.isCompleted) (it.durationMinutes ?: 0) else 0 }
                        }

                    val bodyUi = bodyLogs.sortedBy { it.weekNumber }.map { log ->
                        val d = deltas[log.weekNumber]
                        BodyRecoveryWeekUi(
                            entity = log,
                            weeklyDeltaKg = d?.weeklyDeltaKg,
                            totalDeltaKg = d?.totalDeltaKg,
                            weeklyZone2Minutes = zone2MinutesByWeek[log.weekNumber] ?: 0
                        )
                    }

                    PrsVolumeUiState(
                        isLoading = false,
                        mesocycle = meso,
                        activeWeek = activeWeek,
                        anchors = anchorUiList,
                        volumeAudit = audit,
                        completedVolumeAudit = completedAudit,
                        bodyLogs = bodyUi,
                        bodyweightLogs = bodyweightLogs,
                        latestBodyweightKg = latestBw,
                        bodyweightSevenDayDeltaKg = bwSevenDayDelta
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PrsVolumeUiState()
        )

    fun logTodayBodyweight(weightKg: Double) {
        if (weightKg <= 0.0) return
        val todayIso = LocalDate.now().toString()
        viewModelScope.launch {
            repository.logBodyweight(todayIso, weightKg)
        }
    }

    fun updateBodyLog(entity: BodyRecoveryLogEntity) {
        viewModelScope.launch {
            repository.updateBodyRecoveryLog(entity)
        }
    }

    private fun abbreviateAnchorName(name: String): String = when {
        name.contains("Incline", ignoreCase = true) -> "Incline Press"
        name.contains("T-Bar", ignoreCase = true) -> "Wide T-Bar Row"
        name.contains("Hack", ignoreCase = true) -> "Hack / Pendulum"
        name.contains("Flat", ignoreCase = true) -> "Flat Press"
        name.contains("RDL", ignoreCase = true) -> "Smith RDL"
        else -> name.take(16)
    }
}

private data class PrsBaseBundle(
    val allExercises: List<com.martin.fitness.data.local.ExercisePlanEntity>,
    val anchorExercises: List<com.martin.fitness.data.local.ExercisePlanEntity>,
    val topSetLogs: List<com.martin.fitness.data.local.WorkoutSetLogEntity>,
    val bodyLogs: List<BodyRecoveryLogEntity>,
    val zone2Logs: List<com.martin.fitness.data.local.CardioPlyoLogEntity>
)
