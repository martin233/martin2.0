package com.martin.fitness

import com.martin.fitness.domain.BodyweightPoint
import com.martin.fitness.domain.RelativeStrengthCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RelativeStrengthCalculatorTest {

    @Test
    fun calculateRatio_computesExactMultiplierAndHandlesZeroOrMissing() {
        // 110 kg 1RM / 83.3 kg BW = 1.3205 -> 1.32
        val ratio = RelativeStrengthCalculator.calculateRatio(110.0, 83.3)
        assertEquals(1.32, ratio!!, 0.001)
        assertEquals("1.32× BW", RelativeStrengthCalculator.formatRatio(ratio))

        // Missing or zero bodyweight / 1RM -> null
        assertNull(RelativeStrengthCalculator.calculateRatio(110.0, null))
        assertNull(RelativeStrengthCalculator.calculateRatio(110.0, 0.0))
        assertNull(RelativeStrengthCalculator.calculateRatio(110.0, -75.0))
        assertNull(RelativeStrengthCalculator.calculateRatio(0.0, 80.0))
    }

    @Test
    fun resolveBodyweightForDate_picksClosestOnOrBeforeLiftDate() {
        val logs = listOf(
            BodyweightPoint("2026-12-01", 84.0),
            BodyweightPoint("2026-12-10", 83.2),
            BodyweightPoint("2026-12-20", 82.5)
        )

        // Exact date match
        assertEquals(83.2, RelativeStrengthCalculator.resolveBodyweightForDate(logs, "2026-12-10")!!, 0.001)
        // Date between 12-10 and 12-20 -> uses 12-10 (83.2)
        assertEquals(83.2, RelativeStrengthCalculator.resolveBodyweightForDate(logs, "2026-12-15")!!, 0.001)
        // Date before earliest log -> falls back to latest valid (82.5)
        assertEquals(82.5, RelativeStrengthCalculator.resolveBodyweightForDate(logs, "2026-11-20")!!, 0.001)
        // Null lift date -> latest valid (82.5)
        assertEquals(82.5, RelativeStrengthCalculator.resolveBodyweightForDate(logs, null)!!, 0.001)
        // Empty logs -> null
        assertNull(RelativeStrengthCalculator.resolveBodyweightForDate(emptyList(), "2026-12-15"))
    }

    @Test
    fun sevenDayDelta_comparesLatestAgainstPriorWeekEntry() {
        val logs = listOf(
            BodyweightPoint("2026-12-01", 84.0),
            BodyweightPoint("2026-12-20", 82.9),
            BodyweightPoint("2026-12-27", 82.5)
        )
        // 82.5 - 82.9 = -0.4 kg
        assertEquals(-0.4, RelativeStrengthCalculator.calculateSevenDayDelta(logs)!!, 0.001)
        assertNull(RelativeStrengthCalculator.calculateSevenDayDelta(listOf(BodyweightPoint("2026-12-27", 82.5))))
    }
}
