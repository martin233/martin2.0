package com.martin.fitness.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

private val MaterialYouFallbackDarkScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFF7FCFB0),
    onSecondary = Color(0xFF003828),
    secondaryContainer = Color(0xFF00513B),
    onSecondaryContainer = Color(0xFF9BECCB),
    tertiary = Color(0xFFD0BCFF),
    onTertiary = Color(0xFF381E72),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF1D2026),
    onSurfaceVariant = Color(0xFFC4C6D0),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C22),
    surfaceContainer = Color(0xFF1E2128),
    surfaceContainerHigh = Color(0xFF282B32),
    surfaceContainerHighest = Color(0xFF33363E),
    outline = Color(0xFF44474F),
    outlineVariant = Color(0xFF2E3138),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

private val MaterialYouFallbackLightScheme = lightColorScheme(
    primary = Color(0xFF1A5CC8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E3FF),
    onPrimaryContainer = Color(0xFF001B3F),
    secondary = Color(0xFF0D6E52),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFA1F2D3),
    onSecondaryContainer = Color(0xFF002116),
    tertiary = Color(0xFF6750A4),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFEDF0F8),
    onSurfaceVariant = Color(0xFF44474F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F4FA),
    surfaceContainer = Color(0xFFEDEEF4),
    surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFE1E2E8),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6D0),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF)
)

private val StealthGymDarkScheme = darkColorScheme(
    primary = Color(0xFF145346),
    onPrimary = Color(0xFFECFDF5),
    primaryContainer = Color(0xFF113C34),
    onPrimaryContainer = Color(0xFF6EE7B7),
    secondary = Color(0xFF10B981),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF0E3A2F),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0B1120),
    surfaceContainerLow = Color(0xFF162033),
    surfaceContainer = Color(0xFF1E293B),
    surfaceContainerHigh = Color(0xFF263449),
    surfaceContainerHighest = Color(0xFF334155),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF253247),
    error = Color(0xFFEF4444),
    onError = Color(0xFFFFFFFF)
)

private val StealthGymLightScheme = lightColorScheme(
    primary = Color(0xFF145346),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFF5E7),
    onPrimaryContainer = Color(0xFF0B352C),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFF0369A1),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF1F5F9),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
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

    val context = LocalContext.current
    val baseScheme = when (settings.uiStyle) {
        UiStyle.COLOR_OS_FLUID -> if (isDark) ColorOsDarkScheme else ColorOsLightScheme
        UiStyle.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) MaterialYouFallbackDarkScheme else MaterialYouFallbackLightScheme
            }
        }
        UiStyle.STEALTH_GYM -> if (isDark) StealthGymDarkScheme else StealthGymLightScheme
    }

    val colorScheme = if (isDark && settings.amoledBlack) {
        baseScheme.withAmoledOverride()
    } else {
        baseScheme
    }

    val styleTokens = appStyleTokensFor(settings.uiStyle)
    val semanticColors = semanticColorsFor(isDark = isDark)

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
        if (settings.uiStyle == UiStyle.COLOR_OS_FLUID) {
            val irisColors = irisColorsFor(isDark = isDark, amoledBlack = settings.amoledBlack)
            val oppoTypography = remember { martinTypographyFor(OppoSansFontFamily) }
            val irisTypography = remember { IrisTypography().withFontFamily(OppoSansFontFamily) }
            // Wrap MaterialTheme + LocalContentColor OUTSIDE IrisApp so IrisPopupHost / OverlayHostLayer
            // (all IrisBottomSheet & IrisDialog overlays) inherit dark/AMOLED colorScheme, OPPO Sans
            // typography, and high-contrast LocalContentColor instead of M3 light defaults.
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
        } else {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = MartinTypography
            ) {
                CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface) {
                    content()
                }
            }
        }
    }
}
