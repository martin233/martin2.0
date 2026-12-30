package com.martin.fitness.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AppStyleTokens(
    val cardCornerRadius: Dp = 22.dp,
    val chipCornerRadius: Dp = 16.dp,
    val inputCornerRadius: Dp = 14.dp,
    val cardBorderWidth: Dp = 0.dp,
    val cardTonalElevation: Dp = 0.dp,
    val cardPadding: Dp = 18.dp,
    val sectionSpacing: Dp = 14.dp,
    val bottomContentPadding: Dp = 112.dp
)

@Immutable
data class SemanticColors(
    val topSetAmber: Color = Color(0xFFD97706),
    val plyoViolet: Color = Color(0xFF7C3AED),
    val zone2Cyan: Color = Color(0xFF0E7490),
    val sprintRose: Color = Color(0xFFDC2626),
    val supersetIndigo: Color = Color(0xFF4F46E5),
    val optimalGreen: Color = Color(0xFF15803D),
    val topSetAmberContainer: Color,
    val plyoVioletContainer: Color,
    val zone2CyanContainer: Color,
    val sprintRoseContainer: Color,
    val supersetIndigoContainer: Color,
    val optimalGreenContainer: Color,
    val topSetAmberOnContainer: Color,
    val plyoVioletOnContainer: Color,
    val zone2CyanOnContainer: Color,
    val sprintRoseOnContainer: Color,
    val supersetIndigoOnContainer: Color,
    val optimalGreenOnContainer: Color
)

fun semanticColorsFor(isDark: Boolean): SemanticColors = if (isDark) {
    SemanticColors(
        topSetAmberContainer = Color(0xFF452303),
        plyoVioletContainer = Color(0xFF2B1459),
        zone2CyanContainer = Color(0xFF062C38),
        sprintRoseContainer = Color(0xFF490D0D),
        supersetIndigoContainer = Color(0xFF1D1A57),
        optimalGreenContainer = Color(0xFF0A3319),
        topSetAmberOnContainer = Color(0xFFFCD34D),
        plyoVioletOnContainer = Color(0xFFDDD6FE),
        zone2CyanOnContainer = Color(0xFFA5F3FC),
        sprintRoseOnContainer = Color(0xFFFECACA),
        supersetIndigoOnContainer = Color(0xFFC7D2FE),
        optimalGreenOnContainer = Color(0xFFBBF7D0)
    )
} else {
    SemanticColors(
        topSetAmberContainer = Color(0xFFD97706).copy(alpha = 0.12f),
        plyoVioletContainer = Color(0xFFEDE9FE),
        zone2CyanContainer = Color(0xFFCFFAFE),
        sprintRoseContainer = Color(0xFFFEE2E2),
        supersetIndigoContainer = Color(0xFFE0E7FF),
        optimalGreenContainer = Color(0xFFDCFCE7),
        topSetAmberOnContainer = Color(0xFF92400E),
        plyoVioletOnContainer = Color(0xFF5B21B6),
        zone2CyanOnContainer = Color(0xFF155E75),
        sprintRoseOnContainer = Color(0xFF991B1B),
        supersetIndigoOnContainer = Color(0xFF3730A3),
        optimalGreenOnContainer = Color(0xFF166534)
    )
}

val LocalAppStyle = staticCompositionLocalOf { AppStyleTokens() }

val LocalSemanticColors = staticCompositionLocalOf {
    semanticColorsFor(isDark = true)
}

val LocalIsDarkTheme = staticCompositionLocalOf { true }
