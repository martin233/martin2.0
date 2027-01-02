package com.martin.fitness.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.martin.fitness.domain.CardioSessionType
import kotlinx.coroutines.flow.Flow

@Dao
interface MesocycleDao {
    @Query("SELECT * FROM mesocycles WHERE isActive = 1 LIMIT 1")
    fun observeActiveMesocycle(): Flow<MesocycleEntity?>

    @Query("SELECT * FROM mesocycles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveMesocycle(): MesocycleEntity?

    @Query("SELECT * FROM mesocycles ORDER BY id ASC")
    fun observeAll(): Flow<List<MesocycleEntity>>

    @Query("SELECT * FROM mesocycles ORDER BY id ASC")
    suspend fun getAll(): List<MesocycleEntity>

    @Query("SELECT COUNT(*) FROM mesocycles")
    suspend fun count(): Int

    @Query("UPDATE mesocycles SET isActive = 0")
    suspend fun deactivateAll()

    @Query("UPDATE mesocycles SET activeWeek = :week WHERE id = :id")
    suspend fun updateActiveWeek(id: Long, week: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MesocycleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MesocycleEntity>)

    @Query("DELETE FROM mesocycles")
    suspend fun deleteAll()
}

@Dao
interface ExercisePlanDao {
    @Query("SELECT * FROM exercise_plans WHERE isActive = 1 ORDER BY dayOfWeek ASC, orderIndex ASC")
    fun observeAllActive(): Flow<List<ExercisePlanEntity>>

    @Query("SELECT * FROM exercise_plans WHERE isActive = 1 AND dayOfWeek = :dayOfWeek ORDER BY orderIndex ASC")
    fun observeByDay(dayOfWeek: Int): Flow<List<ExercisePlanEntity>>

    @Query("SELECT * FROM exercise_plans WHERE isActive = 1 AND isTopSetAnchor = 1 ORDER BY dayOfWeek ASC, orderIndex ASC")
    fun observeTopSetAnchors(): Flow<List<ExercisePlanEntity>>

    @Query("SELECT * FROM exercise_plans WHERE isActive = 1 ORDER BY dayOfWeek ASC, orderIndex ASC")
    suspend fun getAllActive(): List<ExercisePlanEntity>

    @Query("SELECT * FROM exercise_plans ORDER BY dayOfWeek ASC, orderIndex ASC")
    suspend fun getAll(): List<ExercisePlanEntity>

    @Query("SELECT COUNT(*) FROM exercise_plans")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ExercisePlanEntity>)

    @Update
    suspend fun update(entity: ExercisePlanEntity)

    @Query("DELETE FROM exercise_plans")
    suspend fun deleteAll()
}

@Dao
interface WorkoutSetLogDao {
    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek " +
            "ORDER BY exerciseId ASC, setNumber ASC"
    )
    fun observeForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<List<WorkoutSetLogEntity>>

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE mesocycleId = :mesocycleId AND isWarmup = 0 AND setNumber > 0 " +
            "ORDER BY weekNumber ASC, setNumber ASC"
    )
    fun observeTopSetsForMesocycle(mesocycleId: Long): Flow<List<WorkoutSetLogEntity>>

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND exerciseId = :exerciseId AND setNumber = :setNumber " +
            "LIMIT 1"
    )
    suspend fun findSet(
        mesocycleId: Long,
        weekNumber: Int,
        exerciseId: Long,
        setNumber: Int
    ): WorkoutSetLogEntity?

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE weightKg IS NOT NULL AND reps IS NOT NULL AND isWarmup = 0 " +
            "ORDER BY mesocycleId ASC, weekNumber ASC, setNumber ASC"
    )
    fun observeAllLoggedSets(): Flow<List<WorkoutSetLogEntity>>

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE exerciseId IN (:exerciseIds) AND weightKg IS NOT NULL AND reps IS NOT NULL AND isWarmup = 0 " +
            "ORDER BY mesocycleId ASC, weekNumber ASC, setNumber ASC"
    )
    fun observeHistoryForExercises(exerciseIds: List<Long>): Flow<List<WorkoutSetLogEntity>>

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE exerciseId IN (:exerciseIds) AND weightKg IS NOT NULL AND reps IS NOT NULL " +
            "ORDER BY mesocycleId ASC, weekNumber ASC, setNumber ASC"
    )
    fun observeFullHistoryForExercises(exerciseIds: List<Long>): Flow<List<WorkoutSetLogEntity>>

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND isCompleted = 1 AND isWarmup = 0 AND setNumber > 0 AND reps > 0 " +
            "ORDER BY exerciseId ASC, setNumber ASC"
    )
    fun observeCompletedForWeek(
        mesocycleId: Long,
        weekNumber: Int
    ): Flow<List<WorkoutSetLogEntity>>

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE exerciseId = :exerciseId AND weightKg IS NOT NULL AND reps IS NOT NULL AND isWarmup = 0 " +
            "ORDER BY mesocycleId DESC, weekNumber DESC, setNumber ASC"
    )
    fun observeHistoryForExercise(exerciseId: Long): Flow<List<WorkoutSetLogEntity>>

    @Query(
        "DELETE FROM workout_set_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND exerciseId = :exerciseId AND setNumber = :setNumber"
    )
    suspend fun deleteSet(
        mesocycleId: Long,
        weekNumber: Int,
        exerciseId: Long,
        setNumber: Int
    )

    @Query(
        "SELECT * FROM workout_set_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek " +
            "ORDER BY exerciseId ASC, setNumber ASC"
    )
    suspend fun getForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): List<WorkoutSetLogEntity>

    @Query("SELECT * FROM workout_set_logs ORDER BY id ASC")
    suspend fun getAll(): List<WorkoutSetLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorkoutSetLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<WorkoutSetLogEntity>)

    @Query(
        "DELETE FROM workout_set_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek"
    )
    suspend fun deleteForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    )

    @Query("DELETE FROM workout_set_logs WHERE mesocycleId = :mesocycleId")
    suspend fun deleteForMesocycle(mesocycleId: Long)

    @Query("DELETE FROM workout_set_logs")
    suspend fun deleteAll()
}

@Dao
interface CardioPlyoLogDao {
    @Query(
        "SELECT * FROM cardio_plyo_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber " +
            "ORDER BY dayOfWeek ASC"
    )
    fun observeForWeek(mesocycleId: Long, weekNumber: Int): Flow<List<CardioPlyoLogEntity>>

    @Query(
        "SELECT * FROM cardio_plyo_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek " +
            "ORDER BY id ASC"
    )
    fun observeForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<List<CardioPlyoLogEntity>>

    @Query(
        "SELECT * FROM cardio_plyo_logs " +
            "WHERE mesocycleId = :mesocycleId AND sessionType = :sessionType " +
            "ORDER BY weekNumber ASC, dayOfWeek ASC"
    )
    fun observeBySessionType(
        mesocycleId: Long,
        sessionType: CardioSessionType
    ): Flow<List<CardioPlyoLogEntity>>

    @Query(
        "SELECT * FROM cardio_plyo_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber " +
            "ORDER BY dayOfWeek ASC"
    )
    suspend fun getForWeek(mesocycleId: Long, weekNumber: Int): List<CardioPlyoLogEntity>

    @Query("SELECT * FROM cardio_plyo_logs ORDER BY id ASC")
    suspend fun getAll(): List<CardioPlyoLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CardioPlyoLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<CardioPlyoLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<CardioPlyoLogEntity>)

    @Query("DELETE FROM cardio_plyo_logs WHERE mesocycleId = :mesocycleId")
    suspend fun deleteForMesocycle(mesocycleId: Long)

    @Query("DELETE FROM cardio_plyo_logs")
    suspend fun deleteAll()
}

@Dao
interface BodyRecoveryLogDao {
    @Query(
        "SELECT * FROM body_recovery_logs " +
            "WHERE mesocycleId = :mesocycleId " +
            "ORDER BY weekNumber ASC"
    )
    fun observeForMesocycle(mesocycleId: Long): Flow<List<BodyRecoveryLogEntity>>

    @Query("SELECT * FROM body_recovery_logs ORDER BY id ASC")
    suspend fun getAll(): List<BodyRecoveryLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BodyRecoveryLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<BodyRecoveryLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<BodyRecoveryLogEntity>)

    @Query("DELETE FROM body_recovery_logs WHERE mesocycleId = :mesocycleId")
    suspend fun deleteForMesocycle(mesocycleId: Long)

    @Query("DELETE FROM body_recovery_logs")
    suspend fun deleteAll()
}

@Dao
interface PostLegFlushLogDao {
    @Query(
        "SELECT * FROM post_leg_flush_logs " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek " +
            "LIMIT 1"
    )
    fun observeForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<PostLegFlushLogEntity?>

    @Query("SELECT * FROM post_leg_flush_logs ORDER BY id ASC")
    suspend fun getAll(): List<PostLegFlushLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PostLegFlushLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PostLegFlushLogEntity>)

    @Query("DELETE FROM post_leg_flush_logs WHERE mesocycleId = :mesocycleId")
    suspend fun deleteForMesocycle(mesocycleId: Long)

    @Query("DELETE FROM post_leg_flush_logs")
    suspend fun deleteAll()
}

@Dao
interface SessionExerciseSwapDao {
    @Query(
        "SELECT * FROM session_exercise_swaps " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek"
    )
    fun observeForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<List<SessionExerciseSwapEntity>>

    @Query(
        "SELECT * FROM session_exercise_swaps " +
            "WHERE mesocycleId = :mesocycleId"
    )
    fun observeForMesocycle(mesocycleId: Long): Flow<List<SessionExerciseSwapEntity>>

    @Query(
        "SELECT * FROM session_exercise_swaps " +
            "WHERE exercisePlanId = :exercisePlanId"
    )
    fun observeForExercise(exercisePlanId: Long): Flow<List<SessionExerciseSwapEntity>>

    @Query("SELECT * FROM session_exercise_swaps ORDER BY id ASC")
    fun observeAll(): Flow<List<SessionExerciseSwapEntity>>

    @Query(
        "SELECT * FROM session_exercise_swaps " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek"
    )
    suspend fun getForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): List<SessionExerciseSwapEntity>

    @Query("SELECT * FROM session_exercise_swaps ORDER BY id ASC")
    suspend fun getAll(): List<SessionExerciseSwapEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SessionExerciseSwapEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SessionExerciseSwapEntity>)

    @Query(
        "DELETE FROM session_exercise_swaps " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek AND exercisePlanId = :exercisePlanId"
    )
    suspend fun deleteForSession(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        exercisePlanId: Long
    )

    @Query("DELETE FROM session_exercise_swaps WHERE mesocycleId = :mesocycleId")
    suspend fun deleteForMesocycle(mesocycleId: Long)

    @Query("DELETE FROM session_exercise_swaps")
    suspend fun deleteAll()
}

@Dao
interface WorkoutSessionDao {
    @Query(
        "SELECT * FROM workout_sessions " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek " +
            "LIMIT 1"
    )
    fun observeForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<WorkoutSessionEntity?>

    @Query(
        "SELECT * FROM workout_sessions " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek " +
            "LIMIT 1"
    )
    suspend fun findForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): WorkoutSessionEntity?

    @Query(
        "SELECT * FROM workout_sessions " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber"
    )
    fun observeForWeek(
        mesocycleId: Long,
        weekNumber: Int
    ): Flow<List<WorkoutSessionEntity>>

    @Query(
        "SELECT * FROM workout_sessions " +
            "WHERE startedAtEpochMs IS NOT NULL AND completedAtEpochMs IS NULL " +
            "ORDER BY startedAtEpochMs DESC LIMIT 1"
    )
    suspend fun findMostRecentActive(): WorkoutSessionEntity?

    @Query(
        "DELETE FROM workout_sessions " +
            "WHERE mesocycleId = :mesocycleId AND weekNumber = :weekNumber AND dayOfWeek = :dayOfWeek"
    )
    suspend fun deleteForDay(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    )

    @Query("SELECT * FROM workout_sessions ORDER BY id ASC")
    suspend fun getAll(): List<WorkoutSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<WorkoutSessionEntity>)

    @Query("DELETE FROM workout_sessions WHERE mesocycleId = :mesocycleId")
    suspend fun deleteForMesocycle(mesocycleId: Long)

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAll()
}

@Dao
interface BodyweightLogDao {
    @Query("SELECT * FROM bodyweight_logs ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<BodyweightLogEntity>>

    @Query("SELECT * FROM bodyweight_logs ORDER BY dateIso ASC")
    suspend fun getAll(): List<BodyweightLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BodyweightLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<BodyweightLogEntity>)

    @Query("DELETE FROM bodyweight_logs")
    suspend fun deleteAll()
}

@Dao
interface SupplementItemDao {
    @Query("SELECT * FROM supplement_items ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<SupplementItemEntity>>

    @Query("SELECT * FROM supplement_items ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<SupplementItemEntity>

    @Query("SELECT COUNT(*) FROM supplement_items")
    suspend fun count(): Int

    @Query("SELECT * FROM supplement_items WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): SupplementItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SupplementItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SupplementItemEntity>)

    @Query("DELETE FROM supplement_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM supplement_items")
    suspend fun deleteAll()
}

@Dao
interface SupplementLogDao {
    @Query("SELECT * FROM supplement_logs WHERE dateIso >= :startDateIso AND dateIso <= :endDateIso")
    fun observeForDateRange(startDateIso: String, endDateIso: String): Flow<List<SupplementLogEntity>>

    @Query("SELECT * FROM supplement_logs ORDER BY dateIso DESC, supplementId ASC")
    fun observeAll(): Flow<List<SupplementLogEntity>>

    @Query("SELECT * FROM supplement_logs ORDER BY dateIso ASC, supplementId ASC")
    suspend fun getAll(): List<SupplementLogEntity>

    @Query("SELECT * FROM supplement_logs WHERE dateIso = :dateIso")
    suspend fun getForDate(dateIso: String): List<SupplementLogEntity>

    @Query("SELECT * FROM supplement_logs WHERE dateIso = :dateIso AND supplementId = :supplementId LIMIT 1")
    suspend fun find(dateIso: String, supplementId: Long): SupplementLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SupplementLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SupplementLogEntity>)

    @Query("DELETE FROM supplement_logs WHERE dateIso = :dateIso AND supplementId = :supplementId")
    suspend fun delete(dateIso: String, supplementId: Long)

    @Query("DELETE FROM supplement_logs WHERE supplementId = :supplementId")
    suspend fun deleteForSupplement(supplementId: Long)

    @Query("DELETE FROM supplement_logs")
    suspend fun deleteAll()
}
