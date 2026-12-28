package com.martin.fitness.data.backup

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
import com.martin.fitness.ui.theme.ThemeSettings
import kotlinx.serialization.Serializable

@Serializable
data class MartinBackupSnapshot(
    val schemaVersion: Int = 5,
    val exportedAtMillis: Long,
    val themeSettings: ThemeSettings,
    val mesocycles: List<MesocycleEntity>,
    val exercisePlans: List<ExercisePlanEntity>,
    val workoutSetLogs: List<WorkoutSetLogEntity>,
    val cardioPlyoLogs: List<CardioPlyoLogEntity>,
    val bodyRecoveryLogs: List<BodyRecoveryLogEntity>,
    val postLegFlushLogs: List<PostLegFlushLogEntity>,
    val sessionExerciseSwaps: List<SessionExerciseSwapEntity> = emptyList(),
    val workoutSessions: List<WorkoutSessionEntity> = emptyList(),
    val bodyweightLogs: List<BodyweightLogEntity> = emptyList(),
    val supplementItems: List<SupplementItemEntity> = emptyList(),
    val supplementLogs: List<SupplementLogEntity> = emptyList()
)
