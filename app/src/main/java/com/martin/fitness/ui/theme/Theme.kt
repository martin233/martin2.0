package com.martin.fitness.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.irisui.core.IrisColors
import dev.irisui.core.IrisTypography
import dev.irisui.core.irisDarkColors
import dev.irisui.core.irisLightColors
import dev.irisui.ui.IrisApp

private fun irisColorsFor(isDark: Boolean, amoledBlack: Boolean): IrisColors {
    val base = if (isDark) irisDarkColors() else irisLightColors()
    return if (isDark && amoledBlack) {
        // Pure #000000 canvas while keeping #121214 cards and preserving Iris elevated/field
        // contrast (`surfaceElevated = #2B2B2B`, `field = #1F1F1F`) for segmented tabs & pills.
        base.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF121214)
        )
    } else if (isDark) {
        base.copy(
            background = Color(0xFF0A0B0E),
            surface = Color(0xFF191B1F)
        )
    } else {
        base
    }
}

private val ColorOsDarkScheme = darkColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0A2A52),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = Color(0xFF10B981),
    onSecondary = Color(0xFF032117),
    secondaryContainer = Color(0xFF093A2B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFF0A0B0E),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF0A0B0E),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF191B1F),
    onSurfaceVariant = Color(0xFF8A8A8E),
    surfaceContainerLowest = Color(0xFF07080A),
    surfaceContainerLow = Color(0xFF14161A),
    surfaceContainer = Color(0xFF191B1F),
    surfaceContainerHigh = Color(0xFF252830),
    surfaceContainerHighest = Color(0xFF2F333D),
    outline = Color(0xFF343944),
    outlineVariant = Color(0xFF262A33),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val ColorOsLightScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF004A99),
    secondary = Color(0xFF10B981),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F6F6),
    onBackground = Color(0xFF191919),
    surface = Color(0xFFF6F6F6),
    onSurface = Color(0xFF191919),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF8A8A8E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF2F2F4),
    surfaceContainerHighest = Color(0xFFE8E8EC),
    outline = Color(0xFFD6D6DC),
    outlineVariant = Color(0xFFE9E9EE),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private fun ColorScheme.withAmoledOverride(): ColorScheme = copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceVariant = Color(0xFF121214),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0B0B0D),
    surfaceContainer = Color(0xFF121214),
    surfaceContainerHigh = Color(0xFF1A1A1E),
    surfaceContainerHighest = Color(0xFF222227),
    outlineVariant = Color(0xFF232328)
)

@Composable
fun MartinTheme(
    settings: ThemeSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.darkMode) {
        DarkMode.SYSTEM -> systemDark
        DarkMode.DARK -> true
        DarkMode.LIGHT -> false
    }

    val baseScheme = if (isDark) ColorOsDarkScheme else ColorOsLightScheme
    val colorScheme = if (isDark && settings.amoledBlack) {
        baseScheme.withAmoledOverride()
    } else {
        baseScheme
    }

    val styleTokens = remember { AppStyleTokens() }
    val semanticColors = semanticColorsFor(isDark = isDark)
    val irisColors = irisColorsFor(isDark = isDark, amoledBlack = settings.amoledBlack)
    val oppoTypography = remember { martinTypographyFor(OppoSansFontFamily) }
    val irisTypography = remember { IrisTypography().withFontFamily(OppoSansFontFamily) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalAppStyle provides styleTokens,
        LocalSemanticColors provides semanticColors,
        LocalIsDarkTheme provides isDark
    ) {
        // Wrap MaterialTheme + LocalContentColor OUTSIDE IrisApp so IrisPopupHost / OverlayHostLayer
        // (all IrisBottomSheet & IrisDialog overlays), system text handles, and icons inherit
        // dark/AMOLED colorScheme, OPPO Sans typography, and high-contrast LocalContentColor.
        MaterialTheme(
            colorScheme = colorScheme,
            typography = oppoTypography
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface) {
                IrisApp(
                    darkTheme = isDark,
                    colors = irisColors,
                    typography = irisTypography
                ) {
                    content()
                }
            }
        }
    }
}
