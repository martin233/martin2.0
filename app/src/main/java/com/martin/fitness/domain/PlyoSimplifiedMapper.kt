package com.martin.fitness.domain

enum class PlyoMode(val label: String) {
    BOX_JUMP("Box Jump"),
    DEPTH_TO_BOX("Depth → Box")
}

enum class PlyoLandingFeel(val label: String) {
    CRISP("Crisp"),
    SLOPPY("Sloppy"),
    STOP_SORE("Stop / Sore")
}

/**
 * Pure Kotlin mapper between the simplified Wednesday Plyo Primer UI controls and the existing
 * Room v6 `CardioPlyoLogEntity` fields (zero schema changes, full backup compatibility).
 */
object PlyoSimplifiedMapper {

    fun resolveMode(modality: String, dropHeightCm: Int?): PlyoMode = when {
        modality == PlyoMode.DEPTH_TO_BOX.label -> PlyoMode.DEPTH_TO_BOX
        modality == PlyoMode.BOX_JUMP.label -> PlyoMode.BOX_JUMP
        (dropHeightCm ?: 0) > 0 -> PlyoMode.DEPTH_TO_BOX
        else -> PlyoMode.BOX_JUMP
    }

    fun dropHeightForMode(mode: PlyoMode, currentDropHeightCm: Int?): Int? = when (mode) {
        PlyoMode.BOX_JUMP -> 0
        PlyoMode.DEPTH_TO_BOX -> currentDropHeightCm?.takeIf { it > 0 }
    }

    fun resolveLandingFeel(
        landingSymmetry: LandingSymmetry,
        tendonStatus: TendonStatus
    ): PlyoLandingFeel = when {
        landingSymmetry == LandingSymmetry.TA_DAM_STOP ||
            tendonStatus == TendonStatus.SORE_STOP -> PlyoLandingFeel.STOP_SORE
        landingSymmetry == LandingSymmetry.SLIGHT_DRIFT ||
            tendonStatus == TendonStatus.MILD_STIFFNESS -> PlyoLandingFeel.SLOPPY
        else -> PlyoLandingFeel.CRISP
    }

    fun toDbFields(feel: PlyoLandingFeel): Pair<LandingSymmetry, TendonStatus> = when (feel) {
        PlyoLandingFeel.CRISP -> LandingSymmetry.CRISP_BUM to TendonStatus.FRESH
        PlyoLandingFeel.SLOPPY -> LandingSymmetry.SLIGHT_DRIFT to TendonStatus.MILD_STIFFNESS
        PlyoLandingFeel.STOP_SORE -> LandingSymmetry.TA_DAM_STOP to TendonStatus.SORE_STOP
    }
}
