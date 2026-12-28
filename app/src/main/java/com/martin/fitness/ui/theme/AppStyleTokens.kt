package com.martin.fitness.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

enum class NavBarStyle {
    FLOATING_PILL,
    MATERIAL_STANDARD,
    STEALTH_COMPACT
}

@Immutable
data class AppStyleTokens(
    val uiStyle: UiStyle,
    val cardCornerRadius: Dp,
    val chipCornerRadius: Dp,
    val inputCornerRadius: Dp,
    val cardBorderWidth: Dp,
    val cardTonalElevation: Dp,
    val navBarStyle: NavBarStyle,
    val cardPadding: Dp,
    val sectionSpacing: Dp,
    val bottomContentPadding: Dp
) {
    val isColorOsFluid: Boolean get() = uiStyle == UiStyle.COLOR_OS_FLUID
}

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

fun appStyleTokensFor(uiStyle: UiStyle): AppStyleTokens = when (uiStyle) {
    UiStyle.COLOR_OS_FLUID -> AppStyleTokens(
        uiStyle = UiStyle.COLOR_OS_FLUID,
        cardCornerRadius = 24.dp,
        chipCornerRadius = 16.dp,
        inputCornerRadius = 14.dp,
        cardBorderWidth = 0.dp,
        cardTonalElevation = 0.dp,
        navBarStyle = NavBarStyle.FLOATING_PILL,
        cardPadding = 18.dp,
        sectionSpacing = 14.dp,
        bottomContentPadding = 112.dp
    )
    UiStyle.MATERIAL_YOU -> AppStyleTokens(
        uiStyle = UiStyle.MATERIAL_YOU,
        cardCornerRadius = 16.dp,
        chipCornerRadius = 12.dp,
        inputCornerRadius = 12.dp,
        cardBorderWidth = 0.dp,
        cardTonalElevation = 3.dp,
        navBarStyle = NavBarStyle.MATERIAL_STANDARD,
        cardPadding = 16.dp,
        sectionSpacing = 12.dp,
        bottomContentPadding = 96.dp
    )
    UiStyle.STEALTH_GYM -> AppStyleTokens(
        uiStyle = UiStyle.STEALTH_GYM,
        cardCornerRadius = 12.dp,
        chipCornerRadius = 8.dp,
        inputCornerRadius = 8.dp,
        cardBorderWidth = 1.dp,
        cardTonalElevation = 0.dp,
        navBarStyle = NavBarStyle.STEALTH_COMPACT,
        cardPadding = 14.dp,
        sectionSpacing = 10.dp,
        bottomContentPadding = 84.dp
    )
}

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
        topSetAmberContainer = Color(0xFFFEF3C7),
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

val LocalAppStyle = staticCompositionLocalOf {
    appStyleTokensFor(UiStyle.COLOR_OS_FLUID)
}

val LocalSemanticColors = staticCompositionLocalOf {
    semanticColorsFor(isDark = true)
}

val LocalIsDarkTheme = staticCompositionLocalOf { true }

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }
