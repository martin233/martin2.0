package com.martin.fitness

import com.martin.fitness.domain.Estimated1RmCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Estimated1RmCalculatorTest {

    @Test
    fun calculate_computesEpleyAndHandlesEdgeCases() {
        // 80 * (1 + 5/30) = 93.3333...
        assertEquals(93.3333, Estimated1RmCalculator.calculate(80.0, 5)!!, 0.001)
        // 70 * (1 + 9/30) = 91.0 (whole)
        assertEquals(91.0, Estimated1RmCalculator.calculate(70.0, 9)!!, 0.001)
        // 1RM exact when reps == 1
        assertEquals(120.5, Estimated1RmCalculator.calculate(120.5, 1)!!, 0.001)
        // Blank / zero / negative -> null
        assertNull(Estimated1RmCalculator.calculate(null, 8))
        assertNull(Estimated1RmCalculator.calculate(80.0, null))
        assertNull(Estimated1RmCalculator.calculate(0.0, 8))
        assertNull(Estimated1RmCalculator.calculate(80.0, 0))
        assertNull(Estimated1RmCalculator.calculate(-10.0, 5))
    }

    @Test
    fun format_rendersCleanTabularOutput() {
        assertEquals("93.3", Estimated1RmCalculator.format(80.0, 5))
        assertEquals("91", Estimated1RmCalculator.format(70.0, 9))
        assertEquals("120.5", Estimated1RmCalculator.format(120.5, 1))
        assertEquals("—", Estimated1RmCalculator.format(null, 8))
        assertEquals("—", Estimated1RmCalculator.format(0.0, 8))
        assertEquals("—", Estimated1RmCalculator.format(80.0, 0))
    }
}
