package com.martin.fitness.ui.screens.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.domain.WorkoutSessionPhase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class PlanDayScheduleUi(
    val dayOfWeek: Int,
    val fullDayName: String,
    val splitTitle: String,
    val muscleFocusSummary: String,
    val isRestDay: Boolean,
    val isCalendarToday: Boolean,
    val completedSets: Int,
    val totalSets: Int,
    val sessionPhase: WorkoutSessionPhase,
    val zone2Completed: Boolean
)

data class PlanCuesUiState(
    val mesocycle: MesocycleEntity? = null,
    val activeWeek: Int = 1,
    val weekSchedule: List<PlanDayScheduleUi> = emptyList(),
    val exercises: List<ExercisePlanEntity> = emptyList(),
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlanCuesViewModel @Inject constructor(
    private val repository: FitnessRepository
) : ViewModel() {

    private val statusMessageFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<PlanCuesUiState> = repository.observeActiveMesocycle()
        .flatMapLatest { meso ->
            if (meso == null) {
                flowOf(PlanCuesUiState())
            } else {
                val activeWeek = meso.activeWeek.coerceIn(1, 7)
                combine(
                    repository.observeAllExercises(),
                    repository.observeCompletedSetsForWeek(meso.id, activeWeek),
                    repository.observeWorkoutSessionsForWeek(meso.id, activeWeek),
                    repository.observeCardioForWeek(meso.id, activeWeek),
                    statusMessageFlow
                ) { exercises, completedSets, sessions, cardioLogs, msg ->
                    val todayDow = LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
                    val exercisesByDay = exercises.groupBy { it.dayOfWeek }
                    val completedByDay = completedSets
                        .filter { !it.isWarmup && it.setNumber > 0 }
                        .groupBy { it.dayOfWeek }
                    val sessionByDay = sessions.associateBy { it.dayOfWeek }
                    val zone2ByDay = cardioLogs
                        .filter { it.sessionType == CardioSessionType.ZONE2 }
                        .associateBy { it.dayOfWeek }

                    val schedule = DefaultProgramSeed.daySchedules.map { meta ->
                        val dayExercises = exercisesByDay[meta.dayOfWeek].orEmpty()
                        val totalSets = dayExercises.sumOf { ex ->
                            TrainingCalculators.effectiveSetsForWeek(ex.setsCount, activeWeek)
                        }
                        val doneSets = completedByDay[meta.dayOfWeek].orEmpty().size.coerceAtMost(totalSets)
                        val session = sessionByDay[meta.dayOfWeek]
                        val phase = WorkoutSessionLifecycle.resolvePhase(
                            startedAtEpochMs = session?.startedAtEpochMs,
                            completedAtEpochMs = session?.completedAtEpochMs
                        )
                        val focus = if (dayExercises.isEmpty()) {
                            "Zone 2 Aerobic Recovery"
                        } else {
                            dayExercises
                                .map {
                                    it.muscleGroup.displayName
                                        .replace(Regex("\\s*\\([^)]*\\)"), "")
                                        .trim()
                                }
                                .filter { it.isNotEmpty() }
                                .distinct()
                                .take(4)
                                .joinToString(" · ")
                        }

                        PlanDayScheduleUi(
                            dayOfWeek = meta.dayOfWeek,
                            fullDayName = meta.fullDayName,
                            splitTitle = meta.splitTitle,
                            muscleFocusSummary = focus,
                            isRestDay = dayExercises.isEmpty(),
                            isCalendarToday = meta.dayOfWeek == todayDow,
                            completedSets = doneSets,
                            totalSets = totalSets,
                            sessionPhase = phase,
                            zone2Completed = zone2ByDay[meta.dayOfWeek]?.isCompleted == true
                        )
                    }

                    PlanCuesUiState(
                        mesocycle = meso,
                        activeWeek = activeWeek,
                        weekSchedule = schedule,
                        exercises = exercises,
                        statusMessage = msg
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PlanCuesUiState()
        )

    fun selectWeek(weekNumber: Int) {
        val meso = uiState.value.mesocycle ?: return
        viewModelScope.launch {
            repository.setActiveWeek(meso.id, weekNumber)
        }
    }

    fun updateExercise(updated: ExercisePlanEntity) {
        viewModelScope.launch {
            repository.updateExercisePlan(updated)
            statusMessageFlow.value = "Updated ${updated.name}."
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }
}
