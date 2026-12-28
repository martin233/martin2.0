package com.martin.fitness

import com.martin.fitness.domain.SessionSetTonnagePoint
import com.martin.fitness.domain.SessionStatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SessionStatsCalculatorTest {

    @Test
    fun workingTonnage_excludesWarmupsAndIncompleteSets() {
        val sets = listOf(
            SessionSetTonnagePoint(weightKg = 50.0, reps = 6, isCompleted = true, isWarmup = true),  // excluded
            SessionSetTonnagePoint(weightKg = 100.0, reps = 6, isCompleted = true, isWarmup = false), // 600
            SessionSetTonnagePoint(weightKg = 85.0, reps = 10, isCompleted = true, isWarmup = false), // 850
            SessionSetTonnagePoint(weightKg = 85.0, reps = 10, isCompleted = false, isWarmup = false) // excluded
        )
        assertEquals(1450.0, SessionStatsCalculator.calculateWorkingTonnageKg(sets), 0.001)
    }

    @Test
    fun tonnageDelta_computesPositiveNegativeAndHandlesNoPriorWeek() {
        // No prior week or 0 prior tonnage -> null
        assertNull(SessionStatsCalculator.calculateTonnageDelta(12000.0, null))
        assertNull(SessionStatsCalculator.calculateTonnageDelta(12000.0, 0.0))

        // Positive delta: 14,420 vs 13,800 -> +620 kg (+4.5%)
        val pos = SessionStatsCalculator.calculateTonnageDelta(14420.0, 13800.0)
        assertNotNull(pos)
        assertEquals(620.0, pos!!.deltaKg, 0.001)
        assertEquals(4.5, pos.deltaPercent, 0.01)
        assertEquals("+620 kg (+4.5%)", pos.formatSummary())

        // Negative delta: 9,000 vs 10,000 -> -1,000 kg (-10.0%)
        val neg = SessionStatsCalculator.calculateTonnageDelta(9000.0, 10000.0)
        assertNotNull(neg)
        assertEquals(-1000.0, neg!!.deltaKg, 0.001)
        assertEquals(-10.0, neg.deltaPercent, 0.01)
    }

    @Test
    fun durationFormatting_rendersCompactMinutesAndHours() {
        assertEquals("1m", SessionStatsCalculator.formatDurationShort(15))
        assertEquals("38m", SessionStatsCalculator.formatDurationShort(38 * 60))
        assertEquals("1h", SessionStatsCalculator.formatDurationShort(60 * 60))
        assertEquals("1h 12m", SessionStatsCalculator.formatDurationShort(72 * 60))
    }
}
