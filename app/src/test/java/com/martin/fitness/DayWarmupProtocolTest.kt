package com.martin.fitness

import com.martin.fitness.domain.DayWarmupProtocols
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayWarmupProtocolTest {

    @Test
    fun `all five lifting days have 4 unique non-blank drills`() {
        val liftingDays = listOf(1, 2, 3, 5, 6)
        val allIds = mutableSetOf<String>()

        liftingDays.forEach { day ->
            val protocol = DayWarmupProtocols.forDay(day)
            assertNotNull("Expected warm-up protocol for day $day", protocol)
            protocol!!
            assertTrue(protocol.title.isNotBlank())
            assertTrue(protocol.subtitle.isNotBlank())
            assertEquals(4, protocol.drills.size)
            protocol.drills.forEach { drill ->
                assertTrue(drill.id.isNotBlank())
                assertTrue(drill.name.isNotBlank())
                assertTrue(drill.prescription.isNotBlank())
                assertTrue("Duplicate drill id ${drill.id}", allIds.add(drill.id))
            }
        }
    }

    @Test
    fun `rest days return null`() {
        assertNull(DayWarmupProtocols.forDay(4)) // Thursday
        assertNull(DayWarmupProtocols.forDay(7)) // Sunday
    }
}
