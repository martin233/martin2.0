package dev.irisui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomNavPillMathTest {

    @Test
    fun indexAt_mapsAndClampsCorrectly() {
        // 4 tabs across a 416px pill with 8px inset -> 400px track -> 100px per tab
        assertEquals(0, BottomNavPillMath.indexAt(pointerX = -50f, insetPx = 8f, pillWidthPx = 416f, itemCount = 4))
        assertEquals(0, BottomNavPillMath.indexAt(pointerX = 50f, insetPx = 8f, pillWidthPx = 416f, itemCount = 4))
        assertEquals(1, BottomNavPillMath.indexAt(pointerX = 150f, insetPx = 8f, pillWidthPx = 416f, itemCount = 4))
        assertEquals(2, BottomNavPillMath.indexAt(pointerX = 250f, insetPx = 8f, pillWidthPx = 416f, itemCount = 4))
        assertEquals(3, BottomNavPillMath.indexAt(pointerX = 350f, insetPx = 8f, pillWidthPx = 416f, itemCount = 4))
        assertEquals(3, BottomNavPillMath.indexAt(pointerX = 999f, insetPx = 8f, pillWidthPx = 416f, itemCount = 4))
    }

    @Test
    fun rubberBandOverdrag_isZeroInsideBoundsAndSoftCappedOutside() {
        val maxCap = 12f
        assertEquals(0f, BottomNavPillMath.rubberBandOverdrag(0f, 300f, maxCap), 0.001f)
        assertEquals(0f, BottomNavPillMath.rubberBandOverdrag(150f, 300f, maxCap), 0.001f)
        assertEquals(0f, BottomNavPillMath.rubberBandOverdrag(300f, 300f, maxCap), 0.001f)

        val leftOver = BottomNavPillMath.rubberBandOverdrag(-100f, 300f, maxCap)
        assertTrue("Expected negative overdrag within cap, got $leftOver", leftOver < 0f && leftOver > -maxCap)

        val rightOver = BottomNavPillMath.rubberBandOverdrag(400f, 300f, maxCap)
        assertTrue("Expected positive overdrag within cap, got $rightOver", rightOver > 0f && rightOver < maxCap)

        val extremeRight = BottomNavPillMath.rubberBandOverdrag(5000f, 300f, maxCap)
        assertTrue("Expected extreme overdrag bounded by cap, got $extremeRight", extremeRight <= maxCap)
    }

    @Test
    fun velocityStretch_respectsDeadzoneAndUpperBound() {
        assertEquals(0f, BottomNavPillMath.velocityStretch(0f), 0.0001f)
        assertEquals(0f, BottomNavPillMath.velocityStretch(50f), 0.0001f)

        val mid = BottomNavPillMath.velocityStretch(1200f)
        assertTrue("Expected positive stretch below max, got $mid", mid > 0f && mid < BottomNavPillMath.MAX_STRETCH_X)

        assertEquals(
            BottomNavPillMath.MAX_STRETCH_X,
            BottomNavPillMath.velocityStretch(-5000f),
            0.0001f,
        )
    }

    @Test
    fun catchUpStep_glidesAndSnapsWhenClose() {
        val firstStep = BottomNavPillMath.catchUpStep(currentOffsetPx = 0f, targetOffsetPx = 200f)
        assertEquals(64f, firstStep, 0.01f)

        val closeSnap = BottomNavPillMath.catchUpStep(currentOffsetPx = 198.5f, targetOffsetPx = 200f)
        assertEquals(200f, closeSnap, 0.001f)
    }
}
