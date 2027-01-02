package com.martin.fitness.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.martin.fitness.data.local.BodyRecoveryLogEntity
import com.martin.fitness.data.local.BodyweightLogEntity
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.local.PostLegFlushLogEntity
import com.martin.fitness.data.local.SessionExerciseSwapEntity
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.data.local.SupplementLogEntity
import com.martin.fitness.data.local.WorkoutSessionEntity
import com.martin.fitness.data.local.WorkoutSetLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.DefaultSupplementSeed
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.SupplementAdherenceCalculator
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.domain.TendonStatus
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.widget.MartinWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Pure merge helper for transactional set-log upserts.
 *
 * When [isCompleted] is `null` (normal typing, stepper adjustments, or focus-loss flushes),
 * the existing persisted `isCompleted` state (and original `completedAtMillis`) is ALWAYS
 * preserved so a trailing focus-loss flush can never revert a just-checked set back to `false`.
 */
internal object SetLogUpsertPolicy {
    fun merge(
        existing: WorkoutSetLogEntity?,
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        exerciseId: Long,
        setNumber: Int,
        weightKg: Double?,
        reps: Int?,
        rir: Double?,
        isCompleted: Boolean?,
        isWarmup: Boolean,
        nowMillis: Long
    ): WorkoutSetLogEntity {
        val resolvedCompleted = isCompleted ?: (existing?.isCompleted ?: false)
        val resolvedCompletedAt = when {
            !resolvedCompleted -> null
            existing?.isCompleted == true && existing.completedAtMillis != null -> existing.completedAtMillis
            else -> nowMillis
        }
        return (existing ?: WorkoutSetLogEntity(
            mesocycleId = mesocycleId,
            weekNumber = weekNumber,
            dayOfWeek = dayOfWeek,
            exerciseId = exerciseId,
            setNumber = setNumber,
            isWarmup = isWarmup
        )).copy(
            weightKg = weightKg,
            reps = reps,
            rir = rir,
            isCompleted = resolvedCompleted,
            completedAtMillis = resolvedCompletedAt,
            isWarmup = isWarmup
        )
    }
}

data class SetLogBatchUpdate(
    val mesocycleId: Long,
    val weekNumber: Int,
    val dayOfWeek: Int,
    val exerciseId: Long,
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int?,
    val rir: Double?,
    val isCompleted: Boolean
)

data class ActiveWorkoutReminderContext(
    val session: WorkoutSessionEntity,
    val startedAtEpochMs: Long,
    val dayTitle: String,
    val completedWorkingSets: Int,
    val totalWorkingSets: Int
)

data class SupplementSlotReminderSnapshot(
    val untakenDueItems: List<SupplementItemEntity>,
    val isTrainingDay: Boolean,
    val isDeloadWeek: Boolean
)

class FitnessRepository(
    private val context: Context,
    private val database: MartinDatabase
) {
    private val seedMutex = Mutex()
    private val mesocycleDao = database.mesocycleDao()
    private val exercisePlanDao = database.exercisePlanDao()
    private val workoutSetLogDao = database.workoutSetLogDao()
    private val cardioPlyoLogDao = database.cardioPlyoLogDao()
    private val bodyRecoveryLogDao = database.bodyRecoveryLogDao()
    private val postLegFlushLogDao = database.postLegFlushLogDao()
    private val sessionExerciseSwapDao = database.sessionExerciseSwapDao()
    private val workoutSessionDao = database.workoutSessionDao()
    private val bodyweightLogDao = database.bodyweightLogDao()
    private val supplementItemDao = database.supplementItemDao()
    private val supplementLogDao = database.supplementLogDao()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        var didSeed = false
        seedMutex.withLock {
            if (exercisePlanDao.count() == 0) {
                didSeed = true
                exercisePlanDao.insertAll(
                    DefaultProgramSeed.exercises.map { seed ->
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
                            supersetGroup = seed.supersetGroup,
                            supersetLabel = seed.supersetLabel,
                            tempoOrNote = seed.tempoOrNote,
                            setupCue = seed.setupCue,
                            swapAlternativesPipe = seed.swapAlternatives.joinToString("|"),
                            isActive = true,
                            carriageWeightKg = if (
                                seed.name.contains("Smith", ignoreCase = true) ||
                                seed.name.contains("Barbell", ignoreCase = true)
                            ) 20.0 else 0.0
                        )
                    }
                )
            }

            val activeMeso = mesocycleDao.getActiveMesocycle()
            val mesoId = if (activeMeso == null) {
                didSeed = true
                mesocycleDao.insert(
                    MesocycleEntity(
                        name = "Mesocycle 1 — 7-Week Wave",
                        startDateEpochDay = LocalDate.now().toEpochDay(),
                        activeWeek = 1,
                        isActive = true
                    )
                )
            } else {
                activeMeso.id
            }

            seedMesocycleSchedules(mesoId)
        }
        if (didSeed) {
            MartinWidgetUpdater.refresh(context)
        }
    }

    private suspend fun seedMesocycleSchedules(mesocycleId: Long) {
        val cardioRows = buildList {
            for (week in 1..7) {
                DefaultProgramSeed.cardioTemplates.forEach { tmpl ->
                    add(
                        CardioPlyoLogEntity(
                            mesocycleId = mesocycleId,
                            weekNumber = week,
                            dayOfWeek = tmpl.dayOfWeek,
                            sessionType = tmpl.sessionType,
                            isCompleted = false,
                            durationMinutes = tmpl.defaultDurationMin,
                            strictNasal = tmpl.sessionType == CardioSessionType.ZONE2,
                            sprintIntervals = tmpl.defaultIntervals.orEmpty(),
                            modality = tmpl.defaultModality,
                            dropHeightCm = tmpl.defaultDropCm,
                            targetBoxCm = tmpl.defaultBoxCm,
                            plyoSets = if (week == 6 && tmpl.sessionType == CardioSessionType.PLYO_PRIMER) 2 else tmpl.defaultPlyoSets,
                            plyoReps = if (week == 6 && tmpl.sessionType == CardioSessionType.PLYO_PRIMER) 3 else tmpl.defaultPlyoReps,
                            tendonStatus = TendonStatus.FRESH,
                            landingSymmetry = LandingSymmetry.CRISP_BUM
                        )
                    )
                }
            }
        }
        cardioPlyoLogDao.insertAllIgnore(cardioRows)

        val bodyRows = (1..12).map { week ->
            BodyRecoveryLogEntity(
                mesocycleId = mesocycleId,
                weekNumber = week
            )
        }
        bodyRecoveryLogDao.insertAllIgnore(bodyRows)
    }

    fun observeActiveMesocycle(): Flow<MesocycleEntity?> = mesocycleDao.observeActiveMesocycle()

    fun observeAllMesocycles(): Flow<List<MesocycleEntity>> = mesocycleDao.observeAll()

    fun observeAllExercises(): Flow<List<ExercisePlanEntity>> = exercisePlanDao.observeAllActive()

    fun observeExercisesForDay(dayOfWeek: Int): Flow<List<ExercisePlanEntity>> =
        exercisePlanDao.observeByDay(dayOfWeek)

    fun observeTopSetAnchors(): Flow<List<ExercisePlanEntity>> =
        exercisePlanDao.observeTopSetAnchors()

    fun observeSetLogsForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<List<WorkoutSetLogEntity>> =
        workoutSetLogDao.observeForDay(mesocycleId, weekNumber, dayOfWeek)

    fun observeTopSetLogs(mesocycleId: Long): Flow<List<WorkoutSetLogEntity>> =
        workoutSetLogDao.observeTopSetsForMesocycle(mesocycleId)

    fun observeAllLoggedSets(): Flow<List<WorkoutSetLogEntity>> =
        workoutSetLogDao.observeAllLoggedSets()

    fun observeHistoryForExercises(exerciseIds: List<Long>): Flow<List<WorkoutSetLogEntity>> =
        if (exerciseIds.isEmpty()) flowOf(emptyList())
        else workoutSetLogDao.observeHistoryForExercises(exerciseIds)

    fun observeFullHistoryForExercises(exerciseIds: List<Long>): Flow<List<WorkoutSetLogEntity>> =
        if (exerciseIds.isEmpty()) flowOf(emptyList())
        else workoutSetLogDao.observeFullHistoryForExercises(exerciseIds)

    fun observeCompletedSetsForWeek(
        mesocycleId: Long,
        weekNumber: Int
    ): Flow<List<WorkoutSetLogEntity>> =
        workoutSetLogDao.observeCompletedForWeek(mesocycleId, weekNumber)

    fun observeHistoryForExercise(exerciseId: Long): Flow<List<WorkoutSetLogEntity>> =
        workoutSetLogDao.observeHistoryForExercise(exerciseId)

    fun observeCardioForWeek(mesocycleId: Long, weekNumber: Int): Flow<List<CardioPlyoLogEntity>> =
        cardioPlyoLogDao.observeForWeek(mesocycleId, weekNumber)

    fun observeCardioForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<List<CardioPlyoLogEntity>> =
        cardioPlyoLogDao.observeForDay(mesocycleId, weekNumber, dayOfWeek)

    fun observeZone2Logs(mesocycleId: Long): Flow<List<CardioPlyoLogEntity>> =
        cardioPlyoLogDao.observeBySessionType(mesocycleId, CardioSessionType.ZONE2)

    fun observeBodyRecoveryLogs(mesocycleId: Long): Flow<List<BodyRecoveryLogEntity>> =
        bodyRecoveryLogDao.observeForMesocycle(mesocycleId)

    fun observePostLegFlush(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<PostLegFlushLogEntity?> =
        postLegFlushLogDao.observeForDay(mesocycleId, weekNumber, dayOfWeek)

    fun observeSwapsForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<List<SessionExerciseSwapEntity>> =
        sessionExerciseSwapDao.observeForDay(mesocycleId, weekNumber, dayOfWeek)

    fun observeSwapsForMesocycle(mesocycleId: Long): Flow<List<SessionExerciseSwapEntity>> =
        sessionExerciseSwapDao.observeForMesocycle(mesocycleId)

    fun observeSwapsForExercise(exercisePlanId: Long): Flow<List<SessionExerciseSwapEntity>> =
        sessionExerciseSwapDao.observeForExercise(exercisePlanId)

    fun observeAllSwaps(): Flow<List<SessionExerciseSwapEntity>> =
        sessionExerciseSwapDao.observeAll()

    fun observeWorkoutSession(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<WorkoutSessionEntity?> =
        workoutSessionDao.observeForDay(mesocycleId, weekNumber, dayOfWeek)

    fun observeWorkoutSessionsForWeek(
        mesocycleId: Long,
        weekNumber: Int
    ): Flow<List<WorkoutSessionEntity>> =
        workoutSessionDao.observeForWeek(mesocycleId, weekNumber)

    fun observeBodyweightLogs(): Flow<List<BodyweightLogEntity>> =
        bodyweightLogDao.observeAll()

    suspend fun logBodyweight(dateIso: String, weightKg: Double) = withContext(Dispatchers.IO) {
        if (weightKg <= 0.0 || dateIso.isBlank()) return@withContext
        bodyweightLogDao.upsert(
            BodyweightLogEntity(
                dateIso = dateIso,
                weightKg = weightKg,
                recordedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun setActiveWeek(mesocycleId: Long, weekNumber: Int) = withContext(Dispatchers.IO) {
        mesocycleDao.updateActiveWeek(mesocycleId, weekNumber.coerceIn(1, 7))
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun upsertSetLog(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        exerciseId: Long,
        setNumber: Int,
        weightKg: Double?,
        reps: Int?,
        rir: Double?,
        isCompleted: Boolean? = null,
        isWarmup: Boolean = false
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = workoutSetLogDao.findSet(mesocycleId, weekNumber, exerciseId, setNumber)
            val updated = SetLogUpsertPolicy.merge(
                existing = existing,
                mesocycleId = mesocycleId,
                weekNumber = weekNumber,
                dayOfWeek = dayOfWeek,
                exerciseId = exerciseId,
                setNumber = setNumber,
                weightKg = weightKg,
                reps = reps,
                rir = rir,
                isCompleted = isCompleted,
                isWarmup = isWarmup,
                nowMillis = System.currentTimeMillis()
            )
            workoutSetLogDao.upsert(updated)
        }
        if (!isWarmup) {
            MartinWidgetUpdater.refresh(context)
        }
    }

    suspend fun deleteSetLog(
        mesocycleId: Long,
        weekNumber: Int,
        exerciseId: Long,
        setNumber: Int
    ) = withContext(Dispatchers.IO) {
        workoutSetLogDao.deleteSet(mesocycleId, weekNumber, exerciseId, setNumber)
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun upsertSetLogsBatch(updates: List<SetLogBatchUpdate>) = withContext(Dispatchers.IO) {
        if (updates.isEmpty()) return@withContext
        database.withTransaction {
            val now = System.currentTimeMillis()
            updates.forEach { item ->
                val existing = workoutSetLogDao.findSet(
                    item.mesocycleId,
                    item.weekNumber,
                    item.exerciseId,
                    item.setNumber
                )
                val updated = (existing ?: WorkoutSetLogEntity(
                    mesocycleId = item.mesocycleId,
                    weekNumber = item.weekNumber,
                    dayOfWeek = item.dayOfWeek,
                    exerciseId = item.exerciseId,
                    setNumber = item.setNumber
                )).copy(
                    weightKg = item.weightKg,
                    reps = item.reps,
                    rir = item.rir,
                    isCompleted = item.isCompleted,
                    completedAtMillis = if (item.isCompleted) (existing?.completedAtMillis ?: now) else null
                )
                workoutSetLogDao.upsert(updated)
            }
        }
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun swapExerciseWithAlternative(
        exercise: ExercisePlanEntity,
        alternativeName: String
    ) = withContext(Dispatchers.IO) {
        val cleanedAlt = alternativeName.trim()
        if (cleanedAlt.isEmpty() || cleanedAlt.equals(exercise.name, ignoreCase = true)) return@withContext
        val currentAlts = exercise.swapAlternativesPipe
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val updatedAlts = buildList {
            add(exercise.name)
            currentAlts.forEach { alt ->
                if (!alt.equals(cleanedAlt, ignoreCase = true) && !alt.equals(exercise.name, ignoreCase = true)) {
                    add(alt)
                }
            }
        }
        exercisePlanDao.update(
            exercise.copy(
                name = cleanedAlt,
                swapAlternativesPipe = updatedAlts.joinToString("|")
            )
        )
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun updateCardioPlyoLog(entity: CardioPlyoLogEntity) = withContext(Dispatchers.IO) {
        cardioPlyoLogDao.upsert(entity)
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun updateBodyRecoveryLog(entity: BodyRecoveryLogEntity) = withContext(Dispatchers.IO) {
        bodyRecoveryLogDao.upsert(entity)
    }

    suspend fun upsertPostLegFlush(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        treadmillDone: Boolean,
        couchStretchDone: Boolean
    ) = withContext(Dispatchers.IO) {
        postLegFlushLogDao.upsert(
            PostLegFlushLogEntity(
                mesocycleId = mesocycleId,
                weekNumber = weekNumber,
                dayOfWeek = dayOfWeek,
                treadmillDone = treadmillDone,
                couchStretchDone = couchStretchDone
            )
        )
    }

    suspend fun updateExercisePlan(entity: ExercisePlanEntity) = withContext(Dispatchers.IO) {
        exercisePlanDao.update(entity)
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun updateExerciseWeightStep(
        exercise: ExercisePlanEntity,
        stepKg: Double
    ) = withContext(Dispatchers.IO) {
        if (stepKg <= 0.0) return@withContext
        exercisePlanDao.update(exercise.copy(weightStepKg = stepKg))
    }

    suspend fun updateExerciseMachineNote(
        exercise: ExercisePlanEntity,
        note: String
    ) = withContext(Dispatchers.IO) {
        exercisePlanDao.update(exercise.copy(machineNote = note.trim()))
    }

    suspend fun updateExerciseCarriageWeight(
        exercise: ExercisePlanEntity,
        carriageWeightKg: Double
    ) = withContext(Dispatchers.IO) {
        exercisePlanDao.update(exercise.copy(carriageWeightKg = carriageWeightKg.coerceAtLeast(0.0)))
    }

    suspend fun setSessionSwap(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        exercisePlanId: Long,
        swappedExerciseName: String,
        notes: String = ""
    ) = withContext(Dispatchers.IO) {
        val cleaned = swappedExerciseName.trim()
        if (cleaned.isEmpty()) return@withContext
        sessionExerciseSwapDao.upsert(
            SessionExerciseSwapEntity(
                mesocycleId = mesocycleId,
                weekNumber = weekNumber,
                dayOfWeek = dayOfWeek,
                exercisePlanId = exercisePlanId,
                swappedExerciseName = cleaned,
                notes = notes.trim()
            )
        )
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun clearSessionSwap(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        exercisePlanId: Long
    ) = withContext(Dispatchers.IO) {
        sessionExerciseSwapDao.deleteForSession(mesocycleId, weekNumber, dayOfWeek, exercisePlanId)
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun markSessionStartedIfNeeded(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        startedAtEpochMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val existing = workoutSessionDao.findForDay(mesocycleId, weekNumber, dayOfWeek)
        if (existing == null) {
            workoutSessionDao.upsert(
                WorkoutSessionEntity(
                    mesocycleId = mesocycleId,
                    weekNumber = weekNumber,
                    dayOfWeek = dayOfWeek,
                    startedAtEpochMs = startedAtEpochMs
                )
            )
        } else if (existing.startedAtEpochMs == null) {
            workoutSessionDao.upsert(existing.copy(startedAtEpochMs = startedAtEpochMs))
        }
    }

    suspend fun markSessionCompleted(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        totalTonnageKg: Double,
        completedAtEpochMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val existing = workoutSessionDao.findForDay(mesocycleId, weekNumber, dayOfWeek)
        val startedAt = existing?.startedAtEpochMs ?: completedAtEpochMs
        val elapsedSec = ((completedAtEpochMs - startedAt) / 1_000L)
            .toInt()
            .coerceAtLeast(60)
        val finalDuration = existing?.durationSeconds ?: elapsedSec
        workoutSessionDao.upsert(
            (existing ?: WorkoutSessionEntity(
                mesocycleId = mesocycleId,
                weekNumber = weekNumber,
                dayOfWeek = dayOfWeek,
                startedAtEpochMs = startedAt
            )).copy(
                startedAtEpochMs = startedAt,
                completedAtEpochMs = completedAtEpochMs,
                durationSeconds = finalDuration,
                totalTonnageKg = totalTonnageKg
            )
        )
    }

    suspend fun startWorkoutSession(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        nowMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val existing = workoutSessionDao.findForDay(mesocycleId, weekNumber, dayOfWeek)
        if (existing == null || existing.startedAtEpochMs == null || existing.completedAtEpochMs != null) {
            workoutSessionDao.upsert(
                (existing ?: WorkoutSessionEntity(
                    mesocycleId = mesocycleId,
                    weekNumber = weekNumber,
                    dayOfWeek = dayOfWeek
                )).copy(
                    startedAtEpochMs = nowMs,
                    completedAtEpochMs = null,
                    durationSeconds = null
                )
            )
        }
    }

    suspend fun resetWorkoutSessionTimer(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        nowMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val existing = workoutSessionDao.findForDay(mesocycleId, weekNumber, dayOfWeek)
        workoutSessionDao.upsert(
            (existing ?: WorkoutSessionEntity(
                mesocycleId = mesocycleId,
                weekNumber = weekNumber,
                dayOfWeek = dayOfWeek
            )).copy(
                startedAtEpochMs = nowMs,
                completedAtEpochMs = null,
                durationSeconds = null
            )
        )
    }

    suspend fun resumeWorkoutSession(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        nowMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val existing = workoutSessionDao.findForDay(mesocycleId, weekNumber, dayOfWeek) ?: return@withContext
        val previousSeconds = (existing.durationSeconds ?: 0).coerceAtLeast(0)
        workoutSessionDao.upsert(
            existing.copy(
                startedAtEpochMs = nowMs - previousSeconds * 1_000L,
                completedAtEpochMs = null,
                durationSeconds = null
            )
        )
    }

    suspend fun finishWorkoutSession(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        editedDurationMinutes: Int,
        totalTonnageKg: Double,
        nowMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val safeSeconds = editedDurationMinutes.coerceIn(1, 240) * 60
        val existing = workoutSessionDao.findForDay(mesocycleId, weekNumber, dayOfWeek)
        val startedAt = existing?.startedAtEpochMs ?: (nowMs - safeSeconds * 1_000L)
        workoutSessionDao.upsert(
            (existing ?: WorkoutSessionEntity(
                mesocycleId = mesocycleId,
                weekNumber = weekNumber,
                dayOfWeek = dayOfWeek,
                startedAtEpochMs = startedAt
            )).copy(
                startedAtEpochMs = startedAt,
                completedAtEpochMs = nowMs,
                durationSeconds = safeSeconds,
                totalTonnageKg = totalTonnageKg.coerceAtLeast(0.0)
            )
        )
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun cancelAndClearWorkout(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            workoutSetLogDao.deleteForDay(mesocycleId, weekNumber, dayOfWeek)
            workoutSessionDao.deleteForDay(mesocycleId, weekNumber, dayOfWeek)
        }
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun updateSessionDuration(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        durationSeconds: Int
    ) = withContext(Dispatchers.IO) {
        val existing = workoutSessionDao.findForDay(mesocycleId, weekNumber, dayOfWeek) ?: return@withContext
        workoutSessionDao.upsert(
            existing.copy(durationSeconds = durationSeconds.coerceIn(60, 14_400))
        )
    }

    suspend fun findActiveWorkoutReminderContext(): ActiveWorkoutReminderContext? = withContext(Dispatchers.IO) {
        val session = workoutSessionDao.findMostRecentActive() ?: return@withContext null
        val startedAt = session.startedAtEpochMs ?: return@withContext null
        val exercises = exercisePlanDao.getAll().filter { it.isActive && it.dayOfWeek == session.dayOfWeek }
        val totalWorkingSets = exercises.sumOf { ex ->
            TrainingCalculators.effectiveSetsForWeek(ex.setsCount, session.weekNumber)
        }
        val completedWorkingSets = workoutSetLogDao.getAll().count { log ->
            log.mesocycleId == session.mesocycleId &&
                log.weekNumber == session.weekNumber &&
                log.dayOfWeek == session.dayOfWeek &&
                !log.isWarmup &&
                log.isCompleted
        }
        val dayMeta = DefaultProgramSeed.dayMeta(session.dayOfWeek)
        ActiveWorkoutReminderContext(
            session = session,
            startedAtEpochMs = startedAt,
            dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}",
            completedWorkingSets = completedWorkingSets,
            totalWorkingSets = totalWorkingSets
        )
    }

    // --------------------------------------------------------------------------
    // Supplement Stack Manager
    // --------------------------------------------------------------------------

    suspend fun seedSupplementsIfNeeded(alreadySeededFlag: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (alreadySeededFlag) return@withContext false
        seedMutex.withLock {
            if (supplementItemDao.count() == 0) {
                supplementItemDao.insertAll(DefaultSupplementSeed.starterStack())
                MartinWidgetUpdater.refresh(context)
                true
            } else {
                true
            }
        }
    }

    fun observeSupplements(): Flow<List<SupplementItemEntity>> = supplementItemDao.observeAll()

    fun observeSupplementLogs(startDateIso: String, endDateIso: String): Flow<List<SupplementLogEntity>> =
        supplementLogDao.observeForDateRange(startDateIso, endDateIso)

    suspend fun upsertSupplement(item: SupplementItemEntity): Long = withContext(Dispatchers.IO) {
        val id = supplementItemDao.upsert(item)
        MartinWidgetUpdater.refresh(context)
        id
    }

    suspend fun deleteSupplement(supplementId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            supplementLogDao.deleteForSupplement(supplementId)
            supplementItemDao.deleteById(supplementId)
        }
        MartinWidgetUpdater.refresh(context)
    }

    /**
     * Toggles a single supplement log for [dateIso], adjusting `servingsRemaining` safely
     * (-1 clamped >= 0 on check; +1 on uncheck; untouched when null). Returns `true` if now taken.
     */
    suspend fun toggleSupplementTaken(
        dateIso: String,
        supplementId: Long,
        nowMs: Long = System.currentTimeMillis(),
        refreshWidget: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        val nowTaken = database.withTransaction {
            val existingLog = supplementLogDao.find(dateIso, supplementId)
            val item = supplementItemDao.findById(supplementId)
            if (existingLog == null && item == null) {
                return@withTransaction false
            }
            val taken = existingLog == null
            if (taken) {
                supplementLogDao.upsert(
                    SupplementLogEntity(
                        dateIso = dateIso,
                        supplementId = supplementId,
                        takenAtEpochMs = nowMs
                    )
                )
            } else {
                supplementLogDao.delete(dateIso, supplementId)
            }
            if (item != null && item.servingsRemaining != null) {
                val updatedServings = SupplementAdherenceCalculator.adjustServingsOnToggle(
                    currentServings = item.servingsRemaining,
                    nowTaken = taken
                )
                supplementItemDao.upsert(item.copy(servingsRemaining = updatedServings))
            }
            taken
        }
        if (refreshWidget) {
            MartinWidgetUpdater.refresh(context)
        }
        nowTaken
    }

    /**
     * Idempotently marks all [supplementIds] as taken on [dateIso], decrementing `servingsRemaining`
     * only for items that were not already logged on [dateIso].
     */
    suspend fun markSupplementsTaken(
        dateIso: String,
        supplementIds: List<Long>,
        nowMs: Long = System.currentTimeMillis(),
        refreshWidget: Boolean = true
    ) = withContext(Dispatchers.IO) {
        if (supplementIds.isEmpty()) return@withContext
        database.withTransaction {
            supplementIds.distinct().forEach { id ->
                val existing = supplementLogDao.find(dateIso, id)
                if (existing == null) {
                    val item = supplementItemDao.findById(id)
                    if (item != null) {
                        supplementLogDao.upsert(
                            SupplementLogEntity(
                                dateIso = dateIso,
                                supplementId = id,
                                takenAtEpochMs = nowMs
                            )
                        )
                        if (item.servingsRemaining != null) {
                            val updatedServings = SupplementAdherenceCalculator.adjustServingsOnToggle(
                                currentServings = item.servingsRemaining,
                                nowTaken = true
                            )
                            supplementItemDao.upsert(item.copy(servingsRemaining = updatedServings))
                        }
                    }
                }
            }
        }
        if (refreshWidget) {
            MartinWidgetUpdater.refresh(context)
        }
    }

    suspend fun findSupplementSlotReminderSnapshot(
        slot: SupplementSlot,
        date: LocalDate = LocalDate.now()
    ): SupplementSlotReminderSnapshot = withContext(Dispatchers.IO) {
        val allItems = supplementItemDao.getAll()
        val takenIds = supplementLogDao.getForDate(date.toString()).map { it.supplementId }.toSet()
        val activeMeso = mesocycleDao.getActiveMesocycle()
        val activeWeek = activeMeso?.activeWeek ?: 1
        val isDeloadWeek = TrainingCalculators.weekWaveSpec(activeWeek).isDeload
        val trainingDays = exercisePlanDao.getAll()
            .filter { it.isActive }
            .map { it.dayOfWeek }
            .toSet()
        val isTrainingDay = date.dayOfWeek.value in trainingDays
        val untakenDue = SupplementAdherenceCalculator.untakenDueItemsForSlot(
            items = allItems,
            takenIdsForDate = takenIds,
            slot = slot,
            date = date,
            isTrainingDay = isTrainingDay,
            isDeloadWeek = isDeloadWeek
        )
        SupplementSlotReminderSnapshot(
            untakenDueItems = untakenDue,
            isTrainingDay = isTrainingDay,
            isDeloadWeek = isDeloadWeek
        )
    }

    suspend fun startNewMesocycle() = withContext(Dispatchers.IO) {
        database.withTransaction {
            val count = mesocycleDao.count()
            mesocycleDao.deactivateAll()
            val newId = mesocycleDao.insert(
                MesocycleEntity(
                    name = "Mesocycle ${count + 1} — 7-Week Wave",
                    startDateEpochDay = LocalDate.now().toEpochDay(),
                    activeWeek = 1,
                    isActive = true
                )
            )
            seedMesocycleSchedules(newId)
        }
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun resetActiveMesocycle(mesocycleId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            workoutSessionDao.deleteForMesocycle(mesocycleId)
            sessionExerciseSwapDao.deleteForMesocycle(mesocycleId)
            workoutSetLogDao.deleteForMesocycle(mesocycleId)
            cardioPlyoLogDao.deleteForMesocycle(mesocycleId)
            bodyRecoveryLogDao.deleteForMesocycle(mesocycleId)
            postLegFlushLogDao.deleteForMesocycle(mesocycleId)
            mesocycleDao.updateActiveWeek(mesocycleId, 1)
            seedMesocycleSchedules(mesocycleId)
        }
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun resetProgramToDefaultSeed() = withContext(Dispatchers.IO) {
        database.withTransaction {
            exercisePlanDao.deleteAll()
            exercisePlanDao.insertAll(
                DefaultProgramSeed.exercises.map { seed ->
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
                        supersetGroup = seed.supersetGroup,
                        supersetLabel = seed.supersetLabel,
                        tempoOrNote = seed.tempoOrNote,
                        setupCue = seed.setupCue,
                        swapAlternativesPipe = seed.swapAlternatives.joinToString("|"),
                        isActive = true,
                        carriageWeightKg = if (
                            seed.name.contains("Smith", ignoreCase = true) ||
                            seed.name.contains("Barbell", ignoreCase = true)
                        ) 20.0 else 0.0
                    )
                }
            )
        }
        MartinWidgetUpdater.refresh(context)
    }
}
