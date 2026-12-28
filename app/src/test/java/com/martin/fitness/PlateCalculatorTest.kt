package com.martin.fitness

import com.martin.fitness.domain.PlateCalculator
import com.martin.fitness.domain.PlateStackItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorTest {

    @Test
    fun zeroKgCarriage_computesExactPerSidePlates() {
        // 90 kg total on 0 kg carriage -> 45 kg per side -> 1x25 + 1x20
        val result = PlateCalculator.calculatePerSide(targetTotalKg = 90.0, carriageWeightKg = 0.0)
        assertFalse(result.isBelowCarriage)
        assertNull(result.warningMessage)
        assertEquals(45.0, result.perSideTargetKg, 0.001)
        assertEquals(90.0, result.achievableTotalKg, 0.001)
        assertEquals(0.0, result.remainderTotalKg, 0.001)
        assertEquals(
            listOf(
                PlateStackItem(25.0, 1),
                PlateStackItem(20.0, 1)
            ),
            result.platesPerSide
        )
    }

    @Test
    fun smith20KgBar_computesExactPerSidePlatesWithMicroPlates() {
        // 102.5 kg total on 20 kg Smith bar -> 82.5 kg load -> 41.25 kg per side -> 25 + 15 + 1.25
        val result = PlateCalculator.calculatePerSide(targetTotalKg = 102.5, carriageWeightKg = 20.0)
        assertFalse(result.isBelowCarriage)
        assertNull(result.warningMessage)
        assertEquals(41.25, result.perSideTargetKg, 0.001)
        assertEquals(102.5, result.achievableTotalKg, 0.001)
        assertEquals(
            listOf(
                PlateStackItem(25.0, 1),
                PlateStackItem(15.0, 1),
                PlateStackItem(1.25, 1)
            ),
            result.platesPerSide
        )
    }

    @Test
    fun exactCarriageWeight_returnsEmptyPlateStackWithoutWarning() {
        val result = PlateCalculator.calculatePerSide(targetTotalKg = 20.0, carriageWeightKg = 20.0)
        assertFalse(result.isBelowCarriage)
        assertNull(result.warningMessage)
        assertTrue(result.platesPerSide.isEmpty())
        assertEquals(20.0, result.achievableTotalKg, 0.001)
    }

    @Test
    fun unachievableOddWeight_reportsClosestLoadAndRemainderWarning() {
        // 81 kg on 20 kg bar -> 30.5 kg per side -> closest per side is 25 + 5 = 30 kg -> 80 kg total (1 kg remainder)
        val result = PlateCalculator.calculatePerSide(targetTotalKg = 81.0, carriageWeightKg = 20.0)
        assertFalse(result.isBelowCarriage)
        assertEquals(80.0, result.achievableTotalKg, 0.001)
        assertEquals(1.0, result.remainderTotalKg, 0.001)
        assertNotNull(result.warningMessage)
        assertEquals(
            listOf(
                PlateStackItem(25.0, 1),
                PlateStackItem(5.0, 1)
            ),
            result.platesPerSide
        )
    }

    @Test
    fun belowCarriageWeight_flagsWarningAndEmptyPlates() {
        val result = PlateCalculator.calculatePerSide(targetTotalKg = 15.0, carriageWeightKg = 20.0)
        assertTrue(result.isBelowCarriage)
        assertTrue(result.platesPerSide.isEmpty())
        assertEquals(20.0, result.achievableTotalKg, 0.001)
        assertNotNull(result.warningMessage)
    }
}
