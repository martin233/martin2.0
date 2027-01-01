package com.martin.fitness.widget

import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.SessionExerciseSwapEntity
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.data.local.WorkoutSetLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.SupplementAdherenceCalculator
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.theme.DarkMode
import java.time.LocalDate

enum class WidgetTab(val key: String) {
    WORKOUT("WORKOUT"),
    SUPPLEMENTS("SUPPLEMENTS");

    companion object {
        fun fromKey(raw: String?): WidgetTab =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: WORKOUT
    }
}

data class WidgetExerciseRow(
    val exerciseId: Long,
    val orderIndex: Int,
    val displayName: String,
    val isAnchor: Boolean,
    val completedSets: Int,
    val targetSets: Int,
    val isCompleted: Boolean,
    val isSwapped: Boolean
)

data class WidgetSupplementRow(
    val supplementId: Long,
    val name: String,
    val dosage: String,
    val slot: SupplementSlot,
    val slotLabel: String,
    val isTaken: Boolean
)

data class MartinWidgetSnapshot(
    val dateIso: String,
    val activeWeek: Int = 1,
    val dayTitle: String,
    val weekPill: String,
    val isRestDay: Boolean,
    val completedSets: Int,
    val totalSets: Int,
    val zone2DoneToday: Boolean,
    val weeklyZone2Minutes: Int,
    val exercises: List<WidgetExerciseRow>,
    val takenSuppsCount: Int,
    val totalDueSuppsCount: Int,
    val supplements: List<WidgetSupplementRow>,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val amoledBlack: Boolean = false
) {
    val isWorkoutDone: Boolean
        get() = !isRestDay && totalSets > 0 && completedSets >= totalSets

    val isAllSuppsTaken: Boolean
        get() = totalDueSuppsCount > 0 && takenSuppsCount >= totalDueSuppsCount

    val workoutProgress: Float
        get() = if (totalSets > 0) (completedSets.toFloat() / totalSets.toFloat()).coerceIn(0f, 1f) else 0f

    val suppsProgress: Float
        get() = if (totalDueSuppsCount > 0) {
            (takenSuppsCount.toFloat() / totalDueSuppsCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val workoutStatusPill: String
        get() = if (isRestDay) "W$activeWeek · Rest" else "W$activeWeek · $completedSets/$totalSets"

    val suppsStatusPill: String
        get() = if (totalDueSuppsCount > 0) "$takenSuppsCount/$totalDueSuppsCount" else "0/0"

    fun nextActionableExercise(): WidgetExerciseRow? =
        exercises.firstOrNull { !it.isCompleted }

    fun nextActionableSupplement(): WidgetSupplementRow? =
        supplements.firstOrNull { !it.isTaken }
}

/**
 * Pure Kotlin mapper for Martin 2.0's Glance Multi-Widget (`Workout | Supps`).
 * Keeps all swap resolution, warm-up exclusion, name sanitization, supplement filtering/ordering,
 * and midnight rollover logic deterministic and 100% unit-testable.
 */
object WidgetSnapshotBuilder {

    /**
     * Guards against stale widget taps across midnight: if the tapped row was rendered for an
     * earlier [actionDateIso] than [todayDateIso], callers should refresh instead of writing.
     */
    fun isStaleDateAction(actionDateIso: String?, todayDateIso: String): Boolean {
        if (actionDateIso.isNullOrBlank()) return false
        return actionDateIso != todayDateIso
    }

    fun build(
        date: LocalDate,
        activeWeek: Int,
        allActiveExercises: List<ExercisePlanEntity>,
        daySetLogs: List<WorkoutSetLogEntity>,
        daySwaps: List<SessionExerciseSwapEntity>,
        weekCardioLogs: List<CardioPlyoLogEntity>,
        allSupplements: List<SupplementItemEntity>,
        takenSupplementIdsToday: Set<Long>,
        darkMode: DarkMode = DarkMode.SYSTEM,
        amoledBlack: Boolean = false
    ): MartinWidgetSnapshot {
        val safeWeek = activeWeek.coerceIn(1, 7)
        val todayDow = date.dayOfWeek.value.coerceIn(1, 7)
        val dateIso = date.toString()
        val dayMeta = DefaultProgramSeed.dayMeta(todayDow)
        val wave = TrainingCalculators.weekWaveSpec(safeWeek)

        val todayExercises = allActiveExercises
            .filter { it.isActive && it.dayOfWeek == todayDow }
            .sortedBy { it.orderIndex }

        val swapsByExerciseId = daySwaps
            .filter { it.weekNumber == safeWeek && it.dayOfWeek == todayDow }
            .associateBy { it.exercisePlanId }

        val completedWorkingByExercise = daySetLogs
            .filter {
                it.weekNumber == safeWeek &&
                    it.dayOfWeek == todayDow &&
                    !it.isWarmup &&
                    it.setNumber > 0 &&
                    it.isCompleted
            }
            .groupBy { it.exerciseId }

        val exerciseRows = todayExercises.map { ex ->
            val targetSets = TrainingCalculators.effectiveSetsForWeek(ex.setsCount, safeWeek)
            val completedSets = completedWorkingByExercise[ex.id]
                .orEmpty()
                .filter { it.setNumber in 1..targetSets }
                .distinctBy { it.setNumber }
                .size
            val activeSwap = swapsByExerciseId[ex.id]
            val swappedName = activeSwap?.swappedExerciseName?.takeIf { it.isNotBlank() }
            val rawName = swappedName ?: ex.name
            val cleanName = TrainingCalculators.cleanExerciseDisplayName(rawName)
            WidgetExerciseRow(
                exerciseId = ex.id,
                orderIndex = ex.orderIndex,
                displayName = cleanName,
                isAnchor = ex.isTopSetAnchor,
                completedSets = completedSets,
                targetSets = targetSets,
                isCompleted = targetSets > 0 && completedSets >= targetSets,
                isSwapped = swappedName != null
            )
        }

        val totalSets = exerciseRows.sumOf { it.targetSets }
        val completedSets = exerciseRows.sumOf { it.completedSets }.coerceAtMost(totalSets)
        val isRestDay = exerciseRows.isEmpty()

        val zone2WeekLogs = weekCardioLogs.filter {
            it.weekNumber == safeWeek && it.sessionType == CardioSessionType.ZONE2
        }
        val zone2DoneToday = zone2WeekLogs.any { it.dayOfWeek == todayDow && it.isCompleted }
        val weeklyZone2Minutes = zone2WeekLogs
            .filter { it.isCompleted }
            .sumOf { (it.durationMinutes ?: 0).coerceAtLeast(0) }

        val isTrainingDay = !isRestDay
        val isDeloadWeek = wave.isDeload
        val enabledSupps = allSupplements.filter { it.isEnabled }
        val dueSummary = SupplementAdherenceCalculator.computeDailySummary(
            items = enabledSupps,
            takenIdsForDate = takenSupplementIdsToday,
            date = date,
            isTrainingDay = isTrainingDay,
            isDeloadWeek = isDeloadWeek
        )

        // Sort actionable untaken due supplements first (in schedule window order),
        // followed by taken items at the bottom (also in schedule window order).
        val visibleSupps = enabledSupps
            .filter { item ->
                SupplementAdherenceCalculator.isDueOnDate(
                    item = item,
                    date = date,
                    isTrainingDay = isTrainingDay,
                    isDeloadWeek = isDeloadWeek
                ) || item.id in takenSupplementIdsToday
            }
            .sortedWith(
                compareBy<SupplementItemEntity>(
                    { it.id in takenSupplementIdsToday },
                    { SupplementSlot.fromKey(it.slot).sortIndex },
                    { it.sortOrder },
                    { it.id }
                )
            )
            .map { item ->
                val slot = SupplementSlot.fromKey(item.slot)
                WidgetSupplementRow(
                    supplementId = item.id,
                    name = item.name,
                    dosage = item.dosage.trim(),
                    slot = slot,
                    slotLabel = slot.displayName,
                    isTaken = item.id in takenSupplementIdsToday
                )
            }

        return MartinWidgetSnapshot(
            dateIso = dateIso,
            activeWeek = safeWeek,
            dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}",
            weekPill = "W$safeWeek · ${wave.rirTarget}",
            isRestDay = isRestDay,
            completedSets = completedSets,
            totalSets = totalSets,
            zone2DoneToday = zone2DoneToday,
            weeklyZone2Minutes = weeklyZone2Minutes,
            exercises = exerciseRows,
            takenSuppsCount = dueSummary.takenRequiredCount,
            totalDueSuppsCount = dueSummary.totalRequiredCount,
            supplements = visibleSupps,
            darkMode = darkMode,
            amoledBlack = amoledBlack
        )
    }

    fun fallback(
        date: LocalDate = LocalDate.now(),
        darkMode: DarkMode = DarkMode.SYSTEM,
        amoledBlack: Boolean = false
    ): MartinWidgetSnapshot {
        val todayDow = date.dayOfWeek.value.coerceIn(1, 7)
        val dayMeta = DefaultProgramSeed.dayMeta(todayDow)
        val seedExercises = DefaultProgramSeed.exercises
            .filter { it.dayOfWeek == todayDow }
            .sortedBy { it.orderIndex }
            .map { seed ->
                WidgetExerciseRow(
                    exerciseId = seed.id,
                    orderIndex = seed.orderIndex,
                    displayName = TrainingCalculators.cleanExerciseDisplayName(seed.name),
                    isAnchor = seed.isTopSetAnchor,
                    completedSets = 0,
                    targetSets = seed.setsCount,
                    isCompleted = false,
                    isSwapped = false
                )
            }
        return MartinWidgetSnapshot(
            dateIso = date.toString(),
            activeWeek = 1,
            dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}",
            weekPill = "W1 · 3 RIR",
            isRestDay = seedExercises.isEmpty(),
            completedSets = 0,
            totalSets = seedExercises.sumOf { it.targetSets },
            zone2DoneToday = false,
            weeklyZone2Minutes = 0,
            exercises = seedExercises,
            takenSuppsCount = 0,
            totalDueSuppsCount = 0,
            supplements = emptyList(),
            darkMode = darkMode,
            amoledBlack = amoledBlack
        )
    }
}
