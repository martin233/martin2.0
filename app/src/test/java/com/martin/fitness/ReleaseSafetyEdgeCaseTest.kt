package com.martin.fitness

import com.martin.fitness.data.backup.BackupManager
import com.martin.fitness.data.backup.MartinBackupSnapshot
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.local.SessionExerciseSwapEntity
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.data.local.SupplementLogEntity
import com.martin.fitness.domain.AnchorProgressionCalculator
import com.martin.fitness.domain.AnchorSetLogPoint
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.ProgressionCalculator
import com.martin.fitness.domain.ProgressionSetSample
import com.martin.fitness.domain.TendonStatus
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemeSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseSafetyEdgeCaseTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `Room v7 JSON backup round-trip preserves swaps, cardio fatigue, and supplement stack logs`() {
        val snapshot = MartinBackupSnapshot(
            schemaVersion = BackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = 1_798_700_000_000L,
            themeSettings = ThemeSettings(
                darkMode = DarkMode.DARK,
                amoledBlack = true,
                keepScreenAwake = true
            ),
            mesocycles = listOf(
                MesocycleEntity(
                    id = 1L,
                    name = "Mesocycle 1",
                    startDateEpochDay = 20_819L,
                    activeWeek = 2,
                    isActive = true
                )
            ),
            exercisePlans = DefaultProgramSeed.exercises.take(2).map { seed ->
                ExercisePlanEntity(
                    id = seed.id,
                    dayOfWeek = seed.dayOfWeek,
                    orderIndex = seed.orderIndex,
                    name = seed.name,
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
            },
            workoutSetLogs = emptyList(),
            cardioPlyoLogs = listOf(
                CardioPlyoLogEntity(
                    id = 10L,
                    mesocycleId = 1L,
                    weekNumber = 2,
                    dayOfWeek = 1,
                    sessionType = CardioSessionType.SPRINTS,
                    isCompleted = true,
                    modality = "Spin / Assault Bike",
                    sprintIntervals = "6×12s",
                    durationMinutes = 15,
                    legFatigue = 3
                ),
                CardioPlyoLogEntity(
                    id = 11L,
                    mesocycleId = 1L,
                    weekNumber = 2,
                    dayOfWeek = 3,
                    sessionType = CardioSessionType.PLYO_PRIMER,
                    isCompleted = true,
                    modality = "Box Jump",
                    dropHeightCm = 0,
                    targetBoxCm = 75,
                    plyoSets = 4,
                    plyoReps = 4,
                    tendonStatus = TendonStatus.FRESH,
                    landingSymmetry = LandingSymmetry.CRISP_BUM,
                    legFatigue = null
                )
            ),
            bodyRecoveryLogs = emptyList(),
            postLegFlushLogs = emptyList(),
            sessionExerciseSwaps = listOf(
                SessionExerciseSwapEntity(
                    id = 20L,
                    mesocycleId = 1L,
                    weekNumber = 1,
                    dayOfWeek = 3,
                    exercisePlanId = 302L,
                    swappedExerciseName = "Smith Machine Squat",
                    notes = "Hack squat taken"
                )
            ),
            supplementItems = listOf(
                SupplementItemEntity(
                    id = 30L,
                    name = "Creatine Monohydrate",
                    dosage = "5 g",
                    slot = "MORNING",
                    schedule = "DAILY",
                    servingsRemaining = 58,
                    lowStockThreshold = 7,
                    isEnabled = true,
                    sortOrder = 1
                ),
                SupplementItemEntity(
                    id = 31L,
                    name = "Magnesium Glycinate",
                    dosage = "400 mg",
                    slot = "NIGHT",
                    schedule = "CUSTOM_DAYS",
                    customDaysCsv = "1,3,5,7",
                    contextTag = "EMPTY_STOMACH",
                    pauseOnDeload = false,
                    servingsRemaining = 14,
                    lowStockThreshold = 5,
                    isEnabled = true,
                    sortOrder = 2
                )
            ),
            supplementLogs = listOf(
                SupplementLogEntity(
                    dateIso = "2027-01-01",
                    supplementId = 30L,
                    takenAtEpochMs = 1_798_700_010_000L
                )
            )
        )

        val raw = json.encodeToString(snapshot)
        val restored = BackupManager.validateBackupJson(raw).getOrThrow()

        assertEquals(BackupManager.CURRENT_SCHEMA_VERSION, restored.schemaVersion)
        assertEquals(snapshot.sessionExerciseSwaps, restored.sessionExerciseSwaps)
        assertEquals(snapshot.cardioPlyoLogs, restored.cardioPlyoLogs)
        assertEquals(3, restored.cardioPlyoLogs[0].legFatigue)
        assertNull(restored.cardioPlyoLogs[1].legFatigue)
        assertEquals(snapshot.supplementItems, restored.supplementItems)
        assertEquals(snapshot.supplementLogs, restored.supplementLogs)

        // Future schemaVersion > CURRENT_SCHEMA_VERSION must be rejected before touching Room
        val futureRaw = json.encodeToString(snapshot.copy(schemaVersion = BackupManager.CURRENT_SCHEMA_VERSION + 2))
        assertTrue(BackupManager.validateBackupJson(futureRaw).isFailure)
    }

    @Test
    fun `W1 vs W2 swap isolation and calibration wave banner visibility behave independently`() {
        // 1. Calibration banner flags: W1 skips sprints & plyos; W2 enables both
        val w1 = TrainingCalculators.weekWaveSpec(1)
        val w2 = TrainingCalculators.weekWaveSpec(2)
        assertTrue(w1.skipSprints)
        assertTrue(w1.skipPlyo)
        assertEquals("Calibration", w1.phaseTitle)
        assertFalse(w2.skipSprints)
        assertFalse(w2.skipPlyo)
        assertEquals("Accumulation I", w2.phaseTitle)

        // 2. Week-scoped swap isolation: a W1 swap on exercise 302L must NOT apply to W2
        val swaps = listOf(
            SessionExerciseSwapEntity(
                id = 1L,
                mesocycleId = 1L,
                weekNumber = 1,
                dayOfWeek = 3,
                exercisePlanId = 302L,
                swappedExerciseName = "Smith Machine Squat"
            )
        )
        val w1Swap = swaps.firstOrNull { it.weekNumber == 1 && it.dayOfWeek == 3 && it.exercisePlanId == 302L }
        val w2Swap = swaps.firstOrNull { it.weekNumber == 2 && it.dayOfWeek == 3 && it.exercisePlanId == 302L }
        assertNotNull(w1Swap)
        assertNull(w2Swap)

        // 3. Progression isolation: swapped W1 session emits NO bump; unswapped W2 session emits bump cleanly
        val swappedW1Bump = ProgressionCalculator.evaluateProgression(
            sets = listOf(
                ProgressionSetSample(setNumber = 1, weightKg = 110.0, reps = 8, rir = 3.0, isCompleted = true, isWarmup = false)
            ),
            isTopSetAnchor = true,
            expectedWorkingSets = 3,
            repSchemeLabel = "1×6–8 Top + 2×9–12 Back-Off (-15%)",
            topSetRepRange = "6–8",
            weekNumber = 1,
            weightStepKg = 2.5,
            isSwappedSession = true
        )
        assertNull("Swapped W1 session must never trigger a progression bump", swappedW1Bump)

        val unswappedW2Bump = ProgressionCalculator.evaluateProgression(
            sets = listOf(
                ProgressionSetSample(setNumber = 1, weightKg = 100.0, reps = 8, rir = 2.0, isCompleted = true, isWarmup = false)
            ),
            isTopSetAnchor = true,
            expectedWorkingSets = 3,
            repSchemeLabel = "1×6–8 Top + 2×9–12 Back-Off (-15%)",
            topSetRepRange = "6–8",
            weekNumber = 2,
            weightStepKg = 2.5,
            isSwappedSession = false
        )
        assertNotNull("Unswapped W2 top set hitting rep ceiling at target RIR should recommend bump", unswappedW2Bump)
        assertEquals(102.5, unswappedW2Bump!!.suggestedNextWeightKg, 0.001)
    }

    @Test
    fun `Plan and Schedule exercise edits preserve 5-Anchor Epley 1RM continuity across weeks`() {
        val originalSeed = DefaultProgramSeed.exercises.first { it.id == 202L } // Wide T-Bar Row
        val editedPlan = ExercisePlanEntity(
            id = originalSeed.id,
            dayOfWeek = originalSeed.dayOfWeek,
            orderIndex = originalSeed.orderIndex,
            name = "Chest-Supported Wide T-Bar Row (Custom)",
            muscleGroup = originalSeed.muscleGroup,
            setsCount = 4,
            repRangeLabel = "1×5–7 Top + 3×8–10 Back-Off (-15%)",
            topSetRepRange = "5–7",
            backOffRepRange = "8–10",
            isTopSetAnchor = true,
            isLengthenedPartialsEligible = false,
            restSeconds = 180,
            setupCue = "Updated cue from Plan & Schedule"
        )

        val logs = listOf(
            // W1 logged before edit
            AnchorSetLogPoint(
                exerciseId = originalSeed.id,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 70.0,
                reps = 7,
                isCompleted = true,
                isWarmup = false
            ),
            // W2 logged after renaming/editing sets in Plan & Schedule (same canonical id = 202L)
            AnchorSetLogPoint(
                exerciseId = editedPlan.id,
                weekNumber = 2,
                setNumber = 1,
                weightKg = 75.0,
                reps = 7,
                isCompleted = true,
                isWarmup = false
            )
        )

        val result = AnchorProgressionCalculator.computeWeeklyProgression(editedPlan.id, logs)
        val w1Epley = TrainingCalculators.calculateEpley1Rm(70.0, 7)
        val w2Epley = TrainingCalculators.calculateEpley1Rm(75.0, 7)

        assertTrue(editedPlan.isTopSetAnchor)
        assertEquals(2, result.weeklyEpley1Rm.size)
        assertEquals(w1Epley, result.baseline1Rm!!, 0.001)
        assertEquals(w2Epley, result.peak1Rm!!, 0.001)
        assertEquals(w2Epley - w1Epley, result.gainKg!!, 0.001)
    }
}
