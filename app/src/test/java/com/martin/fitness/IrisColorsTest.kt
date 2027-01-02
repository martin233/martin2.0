package com.martin.fitness

import androidx.compose.ui.graphics.Color
import dev.irisui.core.irisDarkColors
import dev.irisui.core.irisLightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class IrisColorsTest {

    @Test
    fun identicalThemeFactoriesProduceStructurallyEqualIrisColors() {
        assertEquals(irisLightColors(), irisLightColors())
        assertEquals(irisLightColors().hashCode(), irisLightColors().hashCode())

        assertEquals(irisDarkColors(), irisDarkColors())
        assertEquals(irisDarkColors().hashCode(), irisDarkColors().hashCode())

        val amoledA = irisDarkColors().copy(
            background = Color(0xFF000000),
            surface = Color(0xFF121214)
        )
        val amoledB = irisDarkColors().copy(
            background = Color(0xFF000000),
            surface = Color(0xFF121214)
        )
        assertEquals(amoledA, amoledB)
        assertEquals(amoledA.hashCode(), amoledB.hashCode())
    }

    @Test
    fun copyWithModifiedFieldProducesInequalIrisColors() {
        val baseDark = irisDarkColors()
        val amoled = baseDark.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF121214)
        )
        assertNotEquals(baseDark, amoled)
        assertNotEquals(irisLightColors(), baseDark)
        assertNotEquals(baseDark, baseDark.copy(accent = Color(0xFF30D158)))
    }
}
