package com.martin.fitness

import com.martin.fitness.data.backup.MartinBackupSnapshot
import com.martin.fitness.data.local.BodyRecoveryLogEntity
import com.martin.fitness.data.local.BodyweightLogEntity
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.local.PostLegFlushLogEntity
import com.martin.fitness.data.local.SessionExerciseSwapEntity
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.data.local.SupplementLogEntity
import com.martin.fitness.data.local.WorkoutSessionEntity
import com.martin.fitness.data.local.WorkoutSetLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.TendonStatus
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemeSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupSerializationTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun backupSnapshot_roundTripsAllEntitiesAndThemeSettings() {
        val original = MartinBackupSnapshot(
            schemaVersion = 5,
            exportedAtMillis = 1_750_000_000_000L,
            themeSettings = ThemeSettings(
                darkMode = DarkMode.DARK,
                amoledBlack = true,
                keepScreenAwake = true
            ),
            mesocycles = listOf(
                MesocycleEntity(
                    id = 1L,
                    name = "Mesocycle 1",
                    startDateEpochDay = 20_450L,
                    activeWeek = 5,
                    isActive = true
                )
            ),
            exercisePlans = listOf(
                ExercisePlanEntity(
                    id = 101L,
                    dayOfWeek = 1,
                    orderIndex = 1,
                    name = "Incline Converging Chest Press 30°",
                    muscleGroup = MuscleGroup.CHEST,
                    setsCount = 3,
                    repRangeLabel = "1×5–7 Top + 2×8–10 Back-Off (-15%)",
                    topSetRepRange = "5–7",
                    backOffRepRange = "8–10",
                    isTopSetAnchor = true,
                    isLengthenedPartialsEligible = false,
                    restSeconds = 150,
                    topSetRestSeconds = 180,
                    setupCue = "Pin scapulae down & back.",
                    weightStepKg = 2.5,
                    machineNote = "Seat #4",
                    carriageWeightKg = 20.0
                )
            ),
            workoutSetLogs = listOf(
                WorkoutSetLogEntity(
                    id = 1L,
                    mesocycleId = 1L,
                    weekNumber = 5,
                    dayOfWeek = 1,
                    exerciseId = 101L,
                    setNumber = -1,
                    weightKg = 52.5,
                    reps = 6,
                    rir = null,
                    isCompleted = true,
                    completedAtMillis = 1_750_000_100_000L,
                    isWarmup = true
                ),
                WorkoutSetLogEntity(
                    id = 2L,
                    mesocycleId = 1L,
                    weekNumber = 5,
                    dayOfWeek = 1,
                    exerciseId = 101L,
                    setNumber = 1,
                    weightKg = 105.0,
                    reps = 6,
                    rir = 1.0,
                    isCompleted = true,
                    completedAtMillis = 1_750_000_123_000L,
                    isWarmup = false
                )
            ),
            cardioPlyoLogs = listOf(
                CardioPlyoLogEntity(
                    id = 1L,
                    mesocycleId = 1L,
                    weekNumber = 5,
                    dayOfWeek = 3,
                    sessionType = CardioSessionType.PLYO_PRIMER,
                    isCompleted = true,
                    dropHeightCm = 30,
                    targetBoxCm = 60,
                    plyoSets = 4,
                    plyoReps = 4,
                    tendonStatus = TendonStatus.FRESH,
                    landingSymmetry = LandingSymmetry.CRISP_BUM
                )
            ),
            bodyRecoveryLogs = listOf(
                BodyRecoveryLogEntity(
                    id = 1L,
                    mesocycleId = 1L,
                    weekNumber = 5,
                    fastedWeightKg = 82.4,
                    waistCm = 79.5,
                    chestCm = 108.0,
                    armCm = 41.5,
                    avgSleepHours = 7.8
                )
            ),
            postLegFlushLogs = listOf(
                PostLegFlushLogEntity(
                    id = 1L,
                    mesocycleId = 1L,
                    weekNumber = 5,
                    dayOfWeek = 3,
                    treadmillDone = true,
                    couchStretchDone = true
                )
            ),
            sessionExerciseSwaps = listOf(
                SessionExerciseSwapEntity(
                    id = 1L,
                    mesocycleId = 1L,
                    weekNumber = 5,
                    dayOfWeek = 1,
                    exercisePlanId = 101L,
                    swappedExerciseName = "Dumbbell Incline Press 30°",
                    notes = "Converging machine busy"
                )
            ),
            workoutSessions = listOf(
                WorkoutSessionEntity(
                    id = 1L,
                    mesocycleId = 1L,
                    weekNumber = 5,
                    dayOfWeek = 1,
                    startedAtEpochMs = 1_750_000_000_000L,
                    completedAtEpochMs = 1_750_003_120_000L,
                    durationSeconds = 3120,
                    totalTonnageKg = 14_420.0
                )
            ),
            bodyweightLogs = listOf(
                BodyweightLogEntity(
                    dateIso = "2026-12-28",
                    weightKg = 82.5,
                    recordedAtEpochMs = 1_750_000_000_000L
                )
            ),
            supplementItems = listOf(
                SupplementItemEntity(
                    id = 1L,
                    name = "Creatine Monohydrate",
                    dosage = "5 g",
                    slot = "MORNING",
                    schedule = "DAILY",
                    contextTag = "WITH_FOOD",
                    pauseOnDeload = false,
                    notes = "Mix in water",
                    servingsRemaining = 42,
                    lowStockThreshold = 7,
                    isEnabled = true,
                    sortOrder = 1
                )
            ),
            supplementLogs = listOf(
                SupplementLogEntity(
                    dateIso = "2026-12-28",
                    supplementId = 1L,
                    takenAtEpochMs = 1_750_000_000_000L
                )
            )
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<MartinBackupSnapshot>(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun legacyV12BackupJson_importsCleanlyWithSafeDefaults() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "exportedAtMillis": 1750000000000,
              "themeSettings": {
                "uiStyle": "STEALTH_GYM",
                "darkMode": "DARK",
                "amoledBlack": true,
                "keepScreenAwake": false
              },
              "mesocycles": [
                {
                  "id": 1,
                  "name": "Mesocycle 1",
                  "startDateEpochDay": 20450,
                  "activeWeek": 3,
                  "isActive": true
                }
              ],
              "exercisePlans": [
                {
                  "id": 101,
                  "dayOfWeek": 1,
                  "orderIndex": 1,
                  "name": "Incline Converging Chest Press 30°",
                  "muscleGroup": "CHEST",
                  "setsCount": 3,
                  "repRangeLabel": "1×5–7 Top + 2×8–10 Back-Off",
                  "restSeconds": 150,
                  "setupCue": "Pin scapulae down & back."
                }
              ],
              "workoutSetLogs": [
                {
                  "id": 1,
                  "mesocycleId": 1,
                  "weekNumber": 3,
                  "dayOfWeek": 1,
                  "exerciseId": 101,
                  "setNumber": 1,
                  "weightKg": 95.0,
                  "reps": 6,
                  "rir": 2.0,
                  "isCompleted": true
                }
              ],
              "cardioPlyoLogs": [],
              "bodyRecoveryLogs": [],
              "postLegFlushLogs": []
            }
        """.trimIndent()

        val decoded = json.decodeFromString<MartinBackupSnapshot>(legacyJson)

        assertEquals(1, decoded.schemaVersion)
        assertEquals(DarkMode.DARK, decoded.themeSettings.darkMode)
        assertEquals(true, decoded.themeSettings.amoledBlack)
        assertEquals(0.0, decoded.exercisePlans.first().carriageWeightKg, 0.001)
        assertEquals(2.5, decoded.exercisePlans.first().weightStepKg, 0.001)
        assertEquals(false, decoded.workoutSetLogs.first().isWarmup)
        assertEquals(emptyList<SessionExerciseSwapEntity>(), decoded.sessionExerciseSwaps)
        assertEquals(emptyList<WorkoutSessionEntity>(), decoded.workoutSessions)
        assertEquals(emptyList<BodyweightLogEntity>(), decoded.bodyweightLogs)
        assertEquals(emptyList<SupplementItemEntity>(), decoded.supplementItems)
        assertEquals(emptyList<SupplementLogEntity>(), decoded.supplementLogs)
    }
}
