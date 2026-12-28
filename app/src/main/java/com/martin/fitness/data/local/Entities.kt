package com.martin.fitness.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.TendonStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "mesocycles")
data class MesocycleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val startDateEpochDay: Long,
    val activeWeek: Int = 1,
    val isActive: Boolean = true
)

@Serializable
@Entity(
    tableName = "exercise_plans",
    indices = [Index(value = ["dayOfWeek", "orderIndex"])]
)
data class ExercisePlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dayOfWeek: Int,
    val orderIndex: Int,
    val name: String,
    val muscleGroup: MuscleGroup,
    val setsCount: Int,
    val repRangeLabel: String,
    val topSetRepRange: String? = null,
    val backOffRepRange: String? = null,
    val isTopSetAnchor: Boolean = false,
    val isLengthenedPartialsEligible: Boolean = false,
    val restSeconds: Int,
    val topSetRestSeconds: Int? = null,
    val supersetGroup: String? = null,
    val supersetLabel: String? = null,
    val tempoOrNote: String? = null,
    val setupCue: String,
    val swapAlternativesPipe: String = "",
    val isActive: Boolean = true,
    val weightStepKg: Double = 2.5,
    val machineNote: String = "",
    val carriageWeightKg: Double = 0.0
) {
    fun swapAlternativesList(): List<String> =
        swapAlternativesPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
}

@Serializable
@Entity(
    tableName = "workout_set_logs",
    indices = [
        Index(
            value = ["mesocycleId", "weekNumber", "exerciseId", "setNumber"],
            unique = true
        ),
        Index(value = ["mesocycleId", "weekNumber", "dayOfWeek"])
    ]
)
data class WorkoutSetLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mesocycleId: Long,
    val weekNumber: Int,
    val dayOfWeek: Int,
    val exerciseId: Long,
    val setNumber: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val rir: Double? = null,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val isWarmup: Boolean = false
)

@Serializable
@Entity(
    tableName = "cardio_plyo_logs",
    indices = [
        Index(
            value = ["mesocycleId", "weekNumber", "dayOfWeek", "sessionType"],
            unique = true
        )
    ]
)
data class CardioPlyoLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mesocycleId: Long,
    val weekNumber: Int,
    val dayOfWeek: Int,
    val sessionType: CardioSessionType,
    val isCompleted: Boolean = false,
    val durationMinutes: Int? = null,
    val avgHrBpm: Int? = null,
    val wattsOrResistance: String = "",
    val strictNasal: Boolean = true,
    val legFatigue: Int? = null,
    val sprintIntervals: String = "",
    val modality: String = "",
    val dropHeightCm: Int? = null,
    val targetBoxCm: Int? = null,
    val plyoSets: Int? = null,
    val plyoReps: Int? = null,
    val tendonStatus: TendonStatus = TendonStatus.FRESH,
    val landingSymmetry: LandingSymmetry = LandingSymmetry.CRISP_BUM,
    val notes: String = ""
)

@Serializable
@Entity(
    tableName = "body_recovery_logs",
    indices = [
        Index(value = ["mesocycleId", "weekNumber"], unique = true)
    ]
)
data class BodyRecoveryLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mesocycleId: Long,
    val weekNumber: Int,
    val fastedWeightKg: Double? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armCm: Double? = null,
    val avgSleepHours: Double? = null,
    val notes: String = ""
)

@Serializable
@Entity(
    tableName = "post_leg_flush_logs",
    indices = [
        Index(value = ["mesocycleId", "weekNumber", "dayOfWeek"], unique = true)
    ]
)
data class PostLegFlushLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mesocycleId: Long,
    val weekNumber: Int,
    val dayOfWeek: Int,
    val treadmillDone: Boolean = false,
    val couchStretchDone: Boolean = false
)

@Serializable
@Entity(
    tableName = "session_exercise_swaps",
    indices = [
        Index(
            value = ["mesocycleId", "weekNumber", "dayOfWeek", "exercisePlanId"],
            unique = true
        )
    ]
)
data class SessionExerciseSwapEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mesocycleId: Long,
    val weekNumber: Int,
    val dayOfWeek: Int,
    val exercisePlanId: Long,
    val swappedExerciseName: String,
    val notes: String = ""
)

@Serializable
@Entity(
    tableName = "workout_sessions",
    indices = [
        Index(
            value = ["mesocycleId", "weekNumber", "dayOfWeek"],
            unique = true
        )
    ]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mesocycleId: Long,
    val weekNumber: Int,
    val dayOfWeek: Int,
    val startedAtEpochMs: Long? = null,
    val completedAtEpochMs: Long? = null,
    val durationSeconds: Int? = null,
    val totalTonnageKg: Double = 0.0
)

@Serializable
@Entity(tableName = "bodyweight_logs")
data class BodyweightLogEntity(
    @PrimaryKey
    val dateIso: String, // "YYYY-MM-DD"
    val weightKg: Double,
    val recordedAtEpochMs: Long
)

@Serializable
@Entity(tableName = "supplement_items")
data class SupplementItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val dosage: String,
    val slot: String, // MORNING, LUNCH, PRE_WORKOUT, POST_WORKOUT, EVENING, NIGHT
    val schedule: String, // DAILY, TRAINING_DAYS, EVERY_OTHER_DAY, CUSTOM_DAYS
    val customDaysCsv: String = "",
    val contextTag: String = "", // "", WITH_FOOD, EMPTY_STOMACH, HALF_DOSE_LATE
    val pauseOnDeload: Boolean = false,
    val notes: String = "",
    val servingsRemaining: Int? = null,
    val lowStockThreshold: Int = 7,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0
)

@Serializable
@Entity(
    tableName = "supplement_logs",
    primaryKeys = ["dateIso", "supplementId"],
    indices = [
        Index(value = ["supplementId"]),
        Index(value = ["dateIso"])
    ]
)
data class SupplementLogEntity(
    val dateIso: String, // "yyyy-MM-dd"
    val supplementId: Long,
    val takenAtEpochMs: Long
)
