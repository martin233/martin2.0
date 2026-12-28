package com.martin.fitness.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.io.File

private val COLOR_OS_SYSTEM_FONT_PATHS = listOf(
    "/system/fonts/SysSans-En-Regular.ttf",
    "/system/fonts/OPlusSans3-Regular.ttf",
    "/system/fonts/OPPOSans-Regular.ttf"
)

/**
 * Resolves OPPO Sans 4.0 / ColorOS system font at runtime (with variable-font weight axes
 * across 400/500/600/700 on API 26+), safely falling back to [FontFamily.Default].
 */
@OptIn(ExperimentalTextApi::class)
val OppoSansFontFamily: FontFamily by lazy {
    runCatching {
        val systemFontFile = COLOR_OS_SYSTEM_FONT_PATHS
            .map { File(it) }
            .firstOrNull { it.exists() && it.canRead() }
        if (systemFontFile != null) {
            FontFamily(
                Font(
                    file = systemFontFile,
                    weight = FontWeight.Normal,
                    variationSettings = FontVariation.Settings(FontVariation.weight(400))
                ),
                Font(
                    file = systemFontFile,
                    weight = FontWeight.Medium,
                    variationSettings = FontVariation.Settings(FontVariation.weight(500))
                ),
                Font(
                    file = systemFontFile,
                    weight = FontWeight.SemiBold,
                    variationSettings = FontVariation.Settings(FontVariation.weight(600))
                ),
                Font(
                    file = systemFontFile,
                    weight = FontWeight.Bold,
                    variationSettings = FontVariation.Settings(FontVariation.weight(700))
                )
            )
        } else {
            FontFamily.Default
        }
    }.getOrDefault(FontFamily.Default)
}

/**
 * Gym-readability typography scale with a strict 12.sp minimum floor and tabular numerals (`tnum`)
 * on labels and numeric readouts.
 */
fun martinTypographyFor(fontFamily: FontFamily): Typography = Typography(
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
)

val MartinTypography: Typography = martinTypographyFor(FontFamily.SansSerif)
