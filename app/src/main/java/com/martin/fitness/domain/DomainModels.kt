package com.martin.fitness.domain

import kotlinx.serialization.Serializable

@Serializable
enum class MuscleGroup(
    val displayName: String,
    val minSets: Int,
    val maxSets: Int
) {
    CHEST("Chest", 10, 16),
    LATS("Back (Lats)", 8, 12),
    UPPER_MID_BACK("Back (Upper/Mid)", 6, 10),
    FRONT_DELTS("Front Delts", 2, 6),
    SIDE_DELTS("Side Delts", 8, 14),
    REAR_DELTS("Rear Delts", 4, 8),
    BICEPS("Biceps", 6, 10),
    TRICEPS("Triceps", 8, 12),
    FOREARMS("Forearms", 2, 6),
    QUADS("Quads", 12, 16),
    HAMSTRINGS("Hamstrings", 8, 12),
    GLUTES("Glutes", 3, 8),
    ADDUCTORS("Adductors", 2, 6),
    CALVES("Calves", 6, 10),
    ABS_CORE("Abs / Core", 6, 10)
}

@Serializable
enum class CardioSessionType(val displayName: String) {
    SPRINTS("Optional Sprints"),
    PLYO_PRIMER("Block A Plyo Primer"),
    ZONE2("Zone 2 Conditioning")
}

@Serializable
enum class LandingSymmetry(val displayName: String, val guidance: String) {
    CRISP_BUM("Crisp BUM", "Symmetric, silent-pop dual-foot landing"),
    SLIGHT_DRIFT("Slight Drift", "Minor asymmetry — cue tall chest & reset"),
    TA_DAM_STOP("ta-dam STOP", "Double-impact landing detected — TERMINATE PLYO BLOCK")
}

@Serializable
enum class TendonStatus(val displayName: String) {
    FRESH("Fresh / Springy"),
    MILD_STIFFNESS("Mild Stiffness"),
    SORE_STOP("Sore — Skip Plyo")
}

enum class VolumeStatus {
    LOW,
    OPTIMAL,
    HIGH
}

enum class PlyoContactStatus {
    SAFE,
    WARNING_AMBER,
    DANGER_RED
}

data class WeekWaveSpec(
    val weekNumber: Int,
    val rirTarget: String,
    val phaseTitle: String,
    val guidance: String,
    val skipSprints: Boolean,
    val skipPlyo: Boolean,
    val optionalReducedPlyo: Boolean,
    val partialsActive: Boolean,
    val isDeload: Boolean,
    val deloadWeightFactor: Double,
    val deloadSetRetention: Double
)

data class VolumeSetItem(
    val muscleGroup: MuscleGroup,
    val setsCount: Int
)

data class MuscleVolumeAuditItem(
    val muscleGroup: MuscleGroup,
    val sets: Int,
    val minSets: Int,
    val maxSets: Int,
    val status: VolumeStatus
)

data class VolumeAuditResult(
    val totalWeeklySets: Int,
    val perMuscle: List<MuscleVolumeAuditItem>
) {
    val allOptimal: Boolean get() = perMuscle.all { it.status == VolumeStatus.OPTIMAL }
}

data class WeeklyWeightPoint(
    val weekNumber: Int,
    val fastedWeightKg: Double?
)

data class WeeklyWeightDelta(
    val weekNumber: Int,
    val fastedWeightKg: Double?,
    val weeklyDeltaKg: Double?,
    val totalDeltaKg: Double?
)

data class PlyoContactEvaluation(
    val totalContacts: Int,
    val status: PlyoContactStatus,
    val warningMessage: String?
)

data class DayScheduleMeta(
    val dayOfWeek: Int,
    val shortLabel: String,
    val fullDayName: String,
    val splitTitle: String,
    val subtitle: String,
    val hasPostLegFlush: Boolean
)

data class HistoricalSetPoint(
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean = false
)

data class CompletedSetVolumePoint(
    val muscleGroup: MuscleGroup,
    val isWarmup: Boolean = false
)
