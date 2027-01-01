package com.martin.fitness

import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.SessionExerciseSwapEntity
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.data.local.WorkoutSetLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.SupplementSchedule
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.widget.WidgetSnapshotBuilder
import com.martin.fitness.widget.WidgetTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WidgetSnapshotBuilderTest {

    private fun seededPlans(): List<ExercisePlanEntity> =
        DefaultProgramSeed.exercises.map { seed ->
            ExercisePlanEntity(
                id = seed.id,
                dayOfWeek = seed.dayOfWeek,
                orderIndex = seed.orderIndex,
                name = if (seed.id == 602L) "Smith Machine RDL (Alt: DB RDL)" else seed.name,
                muscleGroup = seed.muscleGroup,
                setsCount = seed.setsCount,
                repRangeLabel = seed.repRangeLabel,
                topSetRepRange = seed.topSetRepRange,
                backOffRepRange = seed.backOffRepRange,
                isTopSetAnchor = seed.isTopSetAnchor,
                isLengthenedPartialsEligible = seed.isLengthenedPartialsEligible,
                restSeconds = seed.restSeconds,
                topSetRestSeconds = seed.topSetRestSeconds,
                setupCue = seed.setupCue
            )
        }

    @Test
    fun `workout snapshot applies active session swaps, sanitizes legacy RDL title, and excludes warm-ups`() {
        // Saturday (dayOfWeek = 6 -> Legs B)
        val saturday = LocalDate.of(2027, 1, 2)
        val plans = seededPlans()
        val swaps = listOf(
            SessionExerciseSwapEntity(
                id = 1L,
                mesocycleId = 1L,
                weekNumber = 2,
                dayOfWeek = 6,
                exercisePlanId = 601L,
                swappedExerciseName = "Seated Leg Curl"
            )
        )
        val logs = listOf(
            // Warm-up on anchor 602L MUST be excluded from working set counts
            WorkoutSetLogEntity(
                id = 1L,
                mesocycleId = 1L,
                weekNumber = 2,
                dayOfWeek = 6,
                exerciseId = 602L,
                setNumber = -1,
                weightKg = 50.0,
                reps = 6,
                isCompleted = true,
                isWarmup = true
            ),
            // 2 completed working sets on anchor 602L
            WorkoutSetLogEntity(
                id = 2L,
                mesocycleId = 1L,
                weekNumber = 2,
                dayOfWeek = 6,
                exerciseId = 602L,
                setNumber = 1,
                weightKg = 100.0,
                reps = 7,
                isCompleted = true,
                isWarmup = false
            ),
            WorkoutSetLogEntity(
                id = 3L,
                mesocycleId = 1L,
                weekNumber = 2,
                dayOfWeek = 6,
                exerciseId = 602L,
                setNumber = 2,
                weightKg = 85.0,
                reps = 10,
                isCompleted = true,
                isWarmup = false
            )
        )

        val snapshot = WidgetSnapshotBuilder.build(
            date = saturday,
            activeWeek = 2,
            allActiveExercises = plans,
            daySetLogs = logs,
            daySwaps = swaps,
            weekCardioLogs = emptyList(),
            allSupplements = emptyList(),
            takenSupplementIdsToday = emptySet(),
            amoledBlack = true
        )

        assertFalse(snapshot.isRestDay)
        assertEquals("Saturday · Legs B", snapshot.dayTitle)
        assertEquals("W2 · 2 RIR", snapshot.weekPill)
        assertEquals(2, snapshot.completedSets)
        assertTrue(snapshot.amoledBlack)

        val swappedRow = snapshot.exercises.first { it.exerciseId == 601L }
        assertEquals("Seated Leg Curl", swappedRow.displayName)
        assertTrue(swappedRow.isSwapped)

        val rdlRow = snapshot.exercises.first { it.exerciseId == 602L }
        assertEquals("Smith Machine RDL", rdlRow.displayName)
        assertTrue(rdlRow.isAnchor)
        assertEquals(2, rdlRow.completedSets)
        assertEquals(3, rdlRow.targetSets)
        assertFalse(rdlRow.isCompleted)
        // Next actionable lift should be the first incomplete exercise (601L)
        assertEquals(601L, snapshot.nextActionableExercise()?.exerciseId)
    }

    @Test
    fun `rest day snapshot surfaces Zone 2 status and hides training-day-only supplements`() {
        // Thursday (dayOfWeek = 4 -> Rest Day 1)
        val thursday = LocalDate.of(2026, 12, 31)
        val cardio = listOf(
            CardioPlyoLogEntity(
                id = 1L,
                mesocycleId = 1L,
                weekNumber = 1,
                dayOfWeek = 4,
                sessionType = CardioSessionType.ZONE2,
                isCompleted = true,
                durationMinutes = 30
            )
        )
        val supplements = listOf(
            SupplementItemEntity(
                id = 1L,
                name = "Creatine Monohydrate",
                dosage = "5 g",
                slot = SupplementSlot.MORNING.key,
                schedule = SupplementSchedule.DAILY.key,
                sortOrder = 1
            ),
            SupplementItemEntity(
                id = 2L,
                name = "Pre-Workout",
                dosage = "1 scoop",
                slot = SupplementSlot.PRE_WORKOUT.key,
                schedule = SupplementSchedule.TRAINING_DAYS.key,
                sortOrder = 1
            ),
            SupplementItemEntity(
                id = 3L,
                name = "Ashwagandha",
                dosage = "1 cap",
                slot = SupplementSlot.NIGHT.key,
                schedule = SupplementSchedule.DAILY.key,
                sortOrder = 1
            )
        )

        val snapshot = WidgetSnapshotBuilder.build(
            date = thursday,
            activeWeek = 1,
            allActiveExercises = seededPlans(),
            daySetLogs = emptyList(),
            daySwaps = emptyList(),
            weekCardioLogs = cardio,
            allSupplements = supplements,
            takenSupplementIdsToday = setOf(1L)
        )

        assertTrue(snapshot.isRestDay)
        assertEquals(0, snapshot.totalSets)
        assertTrue(snapshot.zone2DoneToday)
        assertEquals(30, snapshot.weeklyZone2Minutes)

        // Pre-Workout is TRAINING_DAYS only -> excluded on Rest Day unless already taken.
        // Untaken due items (3L) sort ahead of already-taken items (1L).
        assertEquals(listOf(3L, 1L), snapshot.supplements.map { it.supplementId })
        assertEquals(1, snapshot.takenSuppsCount)
        assertEquals(2, snapshot.totalDueSuppsCount)
        assertEquals("1/2", snapshot.suppsStatusPill)
        assertEquals("W1 · Rest", snapshot.workoutStatusPill)
        assertEquals(3L, snapshot.nextActionableSupplement()?.supplementId)
    }

    @Test
    fun `supplements order by schedule window and midnight rollover invalidates stale date actions`() {
        val friday = LocalDate.of(2027, 1, 1) // Training day (Upper)
        val saturday = LocalDate.of(2027, 1, 2)

        val unorderedSupps = listOf(
            SupplementItemEntity(id = 10L, name = "Magnesium", dosage = "400 mg", slot = SupplementSlot.NIGHT.key, schedule = SupplementSchedule.DAILY.key, sortOrder = 1),
            SupplementItemEntity(id = 11L, name = "Pre-Workout", dosage = "1 scoop", slot = SupplementSlot.PRE_WORKOUT.key, schedule = SupplementSchedule.TRAINING_DAYS.key, sortOrder = 1),
            SupplementItemEntity(id = 12L, name = "Omega-3", dosage = "2 softgels", slot = SupplementSlot.LUNCH.key, schedule = SupplementSchedule.DAILY.key, sortOrder = 1),
            SupplementItemEntity(id = 13L, name = "Creatine", dosage = "5 g", slot = SupplementSlot.MORNING.key, schedule = SupplementSchedule.DAILY.key, sortOrder = 1)
        )

        val friSnap = WidgetSnapshotBuilder.build(
            date = friday,
            activeWeek = 1,
            allActiveExercises = seededPlans(),
            daySetLogs = emptyList(),
            daySwaps = emptyList(),
            weekCardioLogs = emptyList(),
            allSupplements = unorderedSupps,
            takenSupplementIdsToday = setOf(13L, 12L)
        )

        // Untaken first in schedule window order: Pre-Workout (11) -> Night (10),
        // followed by taken in schedule window order: Morning (13) -> Lunch (12).
        assertEquals(listOf(11L, 10L, 13L, 12L), friSnap.supplements.map { it.supplementId })
        assertEquals(2, friSnap.takenSuppsCount)
        assertEquals(4, friSnap.totalDueSuppsCount)
        assertEquals("2027-01-01", friSnap.dateIso)

        // Midnight rollover to Saturday with fresh empty taken set -> pure schedule window order
        val satSnap = WidgetSnapshotBuilder.build(
            date = saturday,
            activeWeek = 1,
            allActiveExercises = seededPlans(),
            daySetLogs = emptyList(),
            daySwaps = emptyList(),
            weekCardioLogs = emptyList(),
            allSupplements = unorderedSupps,
            takenSupplementIdsToday = emptySet()
        )
        assertEquals("2027-01-02", satSnap.dateIso)
        assertEquals("Saturday · Legs B", satSnap.dayTitle)
        assertEquals(0, satSnap.takenSuppsCount)
        assertEquals(listOf(13L, 12L, 11L, 10L), satSnap.supplements.map { it.supplementId })
        assertTrue(WidgetSnapshotBuilder.isStaleDateAction(friSnap.dateIso, satSnap.dateIso))
        assertFalse(WidgetSnapshotBuilder.isStaleDateAction(satSnap.dateIso, satSnap.dateIso))
        assertFalse(WidgetSnapshotBuilder.isStaleDateAction(null, satSnap.dateIso))
        assertFalse(WidgetSnapshotBuilder.isStaleDateAction("  ", satSnap.dateIso))
        assertEquals(WidgetTab.SUPPLEMENTS, WidgetTab.fromKey("SUPPLEMENTS"))
        assertEquals(WidgetTab.WORKOUT, WidgetTab.fromKey("unknown"))
    }

    @Test
    fun `week 7 deload reduces working sets and hides pauseOnDeload supplements`() {
        val monday = LocalDate.of(2027, 1, 4) // Push day
        val supplements = listOf(
            SupplementItemEntity(
                id = 20L,
                name = "Creatine",
                dosage = "5 g",
                slot = SupplementSlot.MORNING.key,
                schedule = SupplementSchedule.DAILY.key,
                pauseOnDeload = false
            ),
            SupplementItemEntity(
                id = 21L,
                name = "Stimulant Pre-Workout",
                dosage = "1 scoop",
                slot = SupplementSlot.PRE_WORKOUT.key,
                schedule = SupplementSchedule.TRAINING_DAYS.key,
                pauseOnDeload = true
            )
        )

        val deloadSnap = WidgetSnapshotBuilder.build(
            date = monday,
            activeWeek = 7,
            allActiveExercises = seededPlans(),
            daySetLogs = emptyList(),
            daySwaps = emptyList(),
            weekCardioLogs = emptyList(),
            allSupplements = supplements,
            takenSupplementIdsToday = emptySet(),
            darkMode = DarkMode.DARK
        )

        // Week 7 Deload cuts set volume in half (ceil/effectiveSetsForWeek)
        val regularSnap = WidgetSnapshotBuilder.build(
            date = monday,
            activeWeek = 1,
            allActiveExercises = seededPlans(),
            daySetLogs = emptyList(),
            daySwaps = emptyList(),
            weekCardioLogs = emptyList(),
            allSupplements = supplements,
            takenSupplementIdsToday = emptySet()
        )
        assertTrue(deloadSnap.totalSets < regularSnap.totalSets)
        assertEquals(DarkMode.DARK, deloadSnap.darkMode)
        // Stimulant Pre-Workout paused on deload
        assertEquals(listOf(20L), deloadSnap.supplements.map { it.supplementId })
        assertEquals(1, deloadSnap.totalDueSuppsCount)
    }

    @Test
    fun `optional taken supplement on rest day renders without inflating required totals`() {
        val thursday = LocalDate.of(2026, 12, 31) // Rest Day
        val supplements = listOf(
            SupplementItemEntity(
                id = 30L,
                name = "Creatine",
                dosage = "5 g",
                slot = SupplementSlot.MORNING.key,
                schedule = SupplementSchedule.DAILY.key
            ),
            SupplementItemEntity(
                id = 31L,
                name = "Pre-Workout",
                dosage = "1 scoop",
                slot = SupplementSlot.PRE_WORKOUT.key,
                schedule = SupplementSchedule.TRAINING_DAYS.key
            ),
            SupplementItemEntity(
                id = 32L,
                name = "Disabled Item",
                dosage = "1 cap",
                slot = SupplementSlot.NIGHT.key,
                schedule = SupplementSchedule.DAILY.key,
                isEnabled = false
            )
        )

        val snap = WidgetSnapshotBuilder.build(
            date = thursday,
            activeWeek = 1,
            allActiveExercises = seededPlans(),
            daySetLogs = emptyList(),
            daySwaps = emptyList(),
            weekCardioLogs = emptyList(),
            allSupplements = supplements,
            takenSupplementIdsToday = setOf(31L)
        )

        // Pre-Workout was taken optionally -> visible, but daily required denominator stays 1 (only Creatine)
        assertEquals(listOf(30L, 31L), snap.supplements.map { it.supplementId })
        assertEquals(0, snap.takenSuppsCount)
        assertEquals(1, snap.totalDueSuppsCount)
        assertEquals(30L, snap.nextActionableSupplement()?.supplementId)
    }

    @Test
    fun `excludes inactive exercises, ignores out-of-range setNumbers, and clears nextActionable when 100 percent done`() {
        val monday = LocalDate.of(2027, 1, 4)
        val plans = listOf(
            ExercisePlanEntity(
                id = 901L,
                dayOfWeek = 1,
                orderIndex = 1,
                name = "Incline Press",
                muscleGroup = MuscleGroup.CHEST,
                setsCount = 2,
                repRangeLabel = "8–10",
                isTopSetAnchor = true,
                restSeconds = 120,
                setupCue = "",
                isActive = true
            ),
            ExercisePlanEntity(
                id = 902L,
                dayOfWeek = 1,
                orderIndex = 2,
                name = "Archived Fly",
                muscleGroup = MuscleGroup.CHEST,
                setsCount = 3,
                repRangeLabel = "12–15",
                restSeconds = 90,
                setupCue = "",
                isActive = false
            )
        )
        val logs = listOf(
            WorkoutSetLogEntity(id = 1L, mesocycleId = 1L, weekNumber = 1, dayOfWeek = 1, exerciseId = 901L, setNumber = 1, isCompleted = true),
            WorkoutSetLogEntity(id = 2L, mesocycleId = 1L, weekNumber = 1, dayOfWeek = 1, exerciseId = 901L, setNumber = 1, isCompleted = true), // duplicate setNumber
            WorkoutSetLogEntity(id = 3L, mesocycleId = 1L, weekNumber = 1, dayOfWeek = 1, exerciseId = 901L, setNumber = 5, isCompleted = true)  // out-of-range (> targetSets=2)
        )

        val partialSnap = WidgetSnapshotBuilder.build(
            date = monday,
            activeWeek = 1,
            allActiveExercises = plans,
            daySetLogs = logs,
            daySwaps = listOf(
                SessionExerciseSwapEntity(
                    id = 1L,
                    mesocycleId = 1L,
                    weekNumber = 1,
                    dayOfWeek = 1,
                    exercisePlanId = 901L,
                    swappedExerciseName = "   " // blank swap must fall back to planned name
                )
            ),
            weekCardioLogs = emptyList(),
            allSupplements = emptyList(),
            takenSupplementIdsToday = emptySet()
        )

        assertEquals(1, partialSnap.exercises.size)
        assertEquals("Incline Press", partialSnap.exercises.first().displayName)
        assertFalse(partialSnap.exercises.first().isSwapped)
        assertEquals(1, partialSnap.completedSets)
        assertEquals(2, partialSnap.totalSets)
        assertFalse(partialSnap.isWorkoutDone)

        val doneSnap = WidgetSnapshotBuilder.build(
            date = monday,
            activeWeek = 1,
            allActiveExercises = plans,
            daySetLogs = logs + WorkoutSetLogEntity(id = 4L, mesocycleId = 1L, weekNumber = 1, dayOfWeek = 1, exerciseId = 901L, setNumber = 2, isCompleted = true),
            daySwaps = emptyList(),
            weekCardioLogs = emptyList(),
            allSupplements = emptyList(),
            takenSupplementIdsToday = emptySet()
        )

        assertTrue(doneSnap.isWorkoutDone)
        assertEquals(2, doneSnap.completedSets)
        assertNull(doneSnap.nextActionableExercise())
    }
}
