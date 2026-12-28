package com.martin.fitness

import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.PlyoLandingFeel
import com.martin.fitness.domain.PlyoMode
import com.martin.fitness.domain.PlyoSimplifiedMapper
import com.martin.fitness.domain.TendonStatus
import com.martin.fitness.ui.notifications.NotificationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlyoSimplifiedMapperTest {

    @Test
    fun resolveMode_andDropHeightForMode_handleBoxJumpAndDepthToBox() {
        // Explicit Box Jump sets dropCm = 0
        assertEquals(PlyoMode.BOX_JUMP, PlyoSimplifiedMapper.resolveMode("Box Jump", dropHeightCm = 40))
        assertEquals(0, PlyoSimplifiedMapper.dropHeightForMode(PlyoMode.BOX_JUMP, currentDropHeightCm = 40))

        // Explicit Depth -> Box preserves positive dropCm and maps 0 -> null (empty input)
        assertEquals(PlyoMode.DEPTH_TO_BOX, PlyoSimplifiedMapper.resolveMode("Depth → Box", dropHeightCm = 0))
        assertEquals(35, PlyoSimplifiedMapper.dropHeightForMode(PlyoMode.DEPTH_TO_BOX, currentDropHeightCm = 35))
        assertNull(PlyoSimplifiedMapper.dropHeightForMode(PlyoMode.DEPTH_TO_BOX, currentDropHeightCm = 0))

        // Legacy modality strings infer Depth -> Box if dropHeightCm > 0, else Box Jump
        assertEquals(PlyoMode.DEPTH_TO_BOX, PlyoSimplifiedMapper.resolveMode("Depth Jump to Box", dropHeightCm = 30))
        assertEquals(PlyoMode.BOX_JUMP, PlyoSimplifiedMapper.resolveMode("Depth Jump to Box", dropHeightCm = null))
        assertEquals(PlyoMode.BOX_JUMP, PlyoSimplifiedMapper.resolveMode("", dropHeightCm = 0))
    }

    @Test
    fun landingFeel_roundTripsToExistingDbFields() {
        assertEquals(
            LandingSymmetry.CRISP_BUM to TendonStatus.FRESH,
            PlyoSimplifiedMapper.toDbFields(PlyoLandingFeel.CRISP)
        )
        assertEquals(
            LandingSymmetry.SLIGHT_DRIFT to TendonStatus.MILD_STIFFNESS,
            PlyoSimplifiedMapper.toDbFields(PlyoLandingFeel.SLOPPY)
        )
        assertEquals(
            LandingSymmetry.TA_DAM_STOP to TendonStatus.SORE_STOP,
            PlyoSimplifiedMapper.toDbFields(PlyoLandingFeel.STOP_SORE)
        )

        // Resolution escalates to STOP_SORE if either symmetry OR tendon signals stop
        assertEquals(
            PlyoLandingFeel.STOP_SORE,
            PlyoSimplifiedMapper.resolveLandingFeel(LandingSymmetry.TA_DAM_STOP, TendonStatus.FRESH)
        )
        assertEquals(
            PlyoLandingFeel.STOP_SORE,
            PlyoSimplifiedMapper.resolveLandingFeel(LandingSymmetry.CRISP_BUM, TendonStatus.SORE_STOP)
        )
        assertEquals(
            PlyoLandingFeel.SLOPPY,
            PlyoSimplifiedMapper.resolveLandingFeel(LandingSymmetry.CRISP_BUM, TendonStatus.MILD_STIFFNESS)
        )
        assertEquals(
            PlyoLandingFeel.CRISP,
            PlyoSimplifiedMapper.resolveLandingFeel(LandingSymmetry.CRISP_BUM, TendonStatus.FRESH)
        )
    }

    @Test
    fun notificationSettings_defaultsEnableAllLivePillFeatures() {
        val defaults = NotificationSettings()
        assertTrue(defaults.liveWorkoutPillEnabled)
        assertTrue(defaults.liveRestTimerPillEnabled)
        assertTrue(defaults.showLockscreenDetails)
    }
}
