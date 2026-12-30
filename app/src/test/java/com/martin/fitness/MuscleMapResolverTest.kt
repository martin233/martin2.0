package com.martin.fitness

import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.MuscleMapResolver
import com.martin.fitness.domain.MuscleZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleMapResolverTest {

    @Test
    fun resolveZones_mapsEveryMuscleGroupToValidFrontOrBackZone() {
        val allZones = MuscleMapResolver.resolveZones(MuscleGroup.entries)
        assertEquals(MuscleGroup.entries.size, allZones.size)
        allZones.forEach { zone ->
            assertTrue("Zone $zone must map to front or back", zone.isFront || zone.isBack)
        }
    }

    @Test
    fun frontAndBackZones_splitPushPullLegsAccurately() {
        val pullGroups = listOf(
            MuscleGroup.LATS,
            MuscleGroup.UPPER_MID_BACK,
            MuscleGroup.REAR_DELTS,
            MuscleGroup.BICEPS,
            MuscleGroup.FOREARMS
        )
        val front = MuscleMapResolver.frontZones(pullGroups)
        val back = MuscleMapResolver.backZones(pullGroups)

        assertTrue(MuscleZone.BICEPS in front)
        assertTrue(MuscleZone.FOREARMS in front)
        assertTrue(MuscleZone.LATS in back)
        assertTrue(MuscleZone.UPPER_MID_BACK in back)
        assertTrue(MuscleZone.REAR_DELTS in back)
        assertTrue(MuscleZone.FOREARMS in back)
    }

    @Test
    fun resolveZones_handlesEmptyListCleanly() {
        assertTrue(MuscleMapResolver.resolveZones(emptyList()).isEmpty())
        assertTrue(MuscleMapResolver.frontZones(emptyList()).isEmpty())
        assertTrue(MuscleMapResolver.backZones(emptyList()).isEmpty())
    }
}
