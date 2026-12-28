package com.martin.fitness.ui.screens.prs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.local.BodyRecoveryLogEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.VolumeAuditResult
import com.martin.fitness.domain.VolumeSetItem
import com.martin.fitness.domain.WeeklyWeightPoint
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
    val gainPercent: Double?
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
    val anchors: List<AnchorProgressionUi> = emptyList(),
    val volumeAudit: VolumeAuditResult = TrainingCalculators.auditWeeklyVolume(emptyList()),
    val bodyLogs: List<BodyRecoveryWeekUi> = emptyList()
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
                combine(
                    repository.observeAllExercises(),
                    repository.observeTopSetAnchors(),
                    repository.observeTopSetLogs(meso.id),
                    repository.observeBodyRecoveryLogs(meso.id),
                    repository.observeZone2Logs(meso.id)
                ) { allExercises, anchorExercises, topSetLogs, bodyLogs, zone2Logs ->
                    val logsByExercise = topSetLogs.groupBy { it.exerciseId }

                    val anchorUiList = anchorExercises.map { anchor ->
                        val exLogs = logsByExercise[anchor.id].orEmpty()
                        val byWeek = buildMap {
                            for (week in 1..7) {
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
                        val peak = sortedValues.maxOrNull()
                        val gainKg = if (baseline != null && peak != null) peak - baseline else null
                        val gainPct = if (baseline != null && baseline > 0.0 && gainKg != null) {
                            (gainKg / baseline) * 100.0
                        } else {
                            null
                        }

                        AnchorProgressionUi(
                            exerciseId = anchor.id,
                            exerciseName = anchor.name,
                            shortName = abbreviateAnchorName(anchor.name),
                            weeklyEpley1Rm = byWeek,
                            baseline1Rm = baseline,
                            peak1Rm = peak,
                            gainKg = gainKg,
                            gainPercent = gainPct
                        )
                    }

                    val audit = TrainingCalculators.auditWeeklyVolume(
                        allExercises.map { VolumeSetItem(it.muscleGroup, it.setsCount) }
                    )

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
                        anchors = anchorUiList,
                        volumeAudit = audit,
                        bodyLogs = bodyUi
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PrsVolumeUiState()
        )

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
