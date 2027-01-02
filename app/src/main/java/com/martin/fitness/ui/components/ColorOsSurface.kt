package com.martin.fitness.ui.components

import androidx.compose.foundation.background
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.TouchMotionDefaults
import dev.irisui.effects.buttonRim
import dev.irisui.effects.irisClickable
import dev.irisui.effects.rememberTouchMotionState
import dev.irisui.effects.touchGlow
import dev.irisui.effects.touchMotion

enum class ColorOsContourStyle {
    NONE,
    PRIMARY_CARD,
    RECESSED_PILL,
    GLASS_SPECULAR,
    COMPLETED_EMERALD,
    ACCENT_PRIMARY,
    SHEET_TOP_EDGE
}

enum class ColorOsMotionMode {
    NONE,
    FLOATING_2D,
    VERTICAL_LIST_SAFE,
    HORIZONTAL_ROW_SAFE
}

private val EmeraldContourColor = Color(0xFF22C55E)

/**
 * 120Hz-safe optical specular contour for `COLOR_OS_FLUID` surfaces.
 * Caches directional [Brush.verticalGradient] per (style, isDark) and reads [activeAlphaBoost]
 * strictly in the draw phase so press/focus rim reactivity causes zero recompositions.
 */
fun Modifier.colorOsContour(
    shape: Shape,
    style: ColorOsContourStyle,
    isDark: Boolean,
    activeAlphaBoost: () -> Float = { 0f },
    accentFocusColor: Color = Color.Unspecified,
    focused: Boolean = false,
    customBorderColor: Color = Color.Unspecified
): Modifier = composed {
    if (style == ColorOsContourStyle.NONE && customBorderColor == Color.Unspecified) return@composed this

    val strokeWidth: Dp = if (customBorderColor != Color.Unspecified) {
        1.dp
    } else when (style) {
        ColorOsContourStyle.NONE -> 0.dp
        ColorOsContourStyle.PRIMARY_CARD -> if (isDark) 0.9.dp else 1.dp
        ColorOsContourStyle.RECESSED_PILL -> 0.65.dp
        ColorOsContourStyle.GLASS_SPECULAR -> 1.dp
        ColorOsContourStyle.COMPLETED_EMERALD -> 0.9.dp
        ColorOsContourStyle.ACCENT_PRIMARY -> 0.75.dp
        ColorOsContourStyle.SHEET_TOP_EDGE -> 0.85.dp
    }

    val baseBrush = remember(style, isDark, customBorderColor) {
        if (customBorderColor != Color.Unspecified) {
            val topAlpha = if (isDark) 0.52f else 0.44f
            val bottomAlpha = if (isDark) 0.18f else 0.16f
            Brush.verticalGradient(
                0.0f to customBorderColor.copy(alpha = (customBorderColor.alpha * topAlpha).coerceIn(0.18f, 0.72f)),
                1.0f to customBorderColor.copy(alpha = (customBorderColor.alpha * bottomAlpha).coerceIn(0.10f, 0.36f))
            )
        } else when (style) {
            ColorOsContourStyle.NONE -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            ColorOsContourStyle.PRIMARY_CARD -> if (isDark) {
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.15f),
                    0.5f to Color.White.copy(alpha = 0.055f),
                    1.0f to Color.White.copy(alpha = 0.02f)
                )
            } else {
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.06f),
                    1.0f to Color.Black.copy(alpha = 0.06f)
                )
            }
            ColorOsContourStyle.RECESSED_PILL -> if (isDark) {
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.11f),
                    1.0f to Color.White.copy(alpha = 0.02f)
                )
            } else {
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.055f),
                    1.0f to Color.Black.copy(alpha = 0.055f)
                )
            }
            ColorOsContourStyle.GLASS_SPECULAR -> if (isDark) {
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.14f),
                    1.0f to Color.White.copy(alpha = 0.04f)
                )
            } else {
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.08f),
                    1.0f to Color.Black.copy(alpha = 0.08f)
                )
            }
            ColorOsContourStyle.COMPLETED_EMERALD -> Brush.verticalGradient(
                0.0f to EmeraldContourColor.copy(alpha = if (isDark) 0.34f else 0.28f),
                1.0f to EmeraldContourColor.copy(alpha = if (isDark) 0.08f else 0.06f)
            )
            ColorOsContourStyle.ACCENT_PRIMARY -> Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.24f),
                0.65f to Color.White.copy(alpha = 0.04f),
                1.0f to Color.Transparent
            )
            ColorOsContourStyle.SHEET_TOP_EDGE -> Brush.verticalGradient(
                0.0f to (if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)),
                0.22f to Color.Transparent,
                1.0f to Color.Transparent
            )
        }
    }

    val pressLiftBrush = remember(isDark) {
        Brush.verticalGradient(
            0.0f to (if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f)),
            1.0f to (if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.03f))
        )
    }

    this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = Stroke(width = strokeWidth.toPx())
        val focusStroke = Stroke(width = 1.5.dp.toPx())
        onDrawWithContent {
            drawContent()
            if (focused && accentFocusColor != Color.Unspecified) {
                drawOutline(
                    outline = outline,
                    color = accentFocusColor.copy(alpha = 0.85f),
                    style = focusStroke
                )
            } else {
                drawOutline(
                    outline = outline,
                    brush = baseBrush,
                    style = stroke
                )
                val boost = activeAlphaBoost().coerceIn(0f, 1f)
                if (boost > 0.01f) {
                    drawOutline(
                        outline = outline,
                        brush = pressLiftBrush,
                        alpha = boost,
                        style = stroke
                    )
                }
            }
        }
    }
}

/**
 * Unified ColorOS 17 interactive surface modifier with strict non-ghosting modifier order:
 * `zIndex` -> `touchMotion` -> `clip` -> `background` -> `touchGlow` -> `colorOsContour` -> `irisClickable`.
 *
 * Falls back cleanly to standard Material `clip` + `background` + `clickable` when not in `COLOR_OS_FLUID`.
 */
fun Modifier.colorOsInteractiveSurface(
    shape: Shape,
    backgroundColor: Color,
    contourStyle: ColorOsContourStyle = ColorOsContourStyle.RECESSED_PILL,
    motionMode: ColorOsMotionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
    haptic: IrisHaptic? = IrisHaptic.Tap,
    withGlow: Boolean = true,
    glowStrength: Float = 0.15f,
    glowRadius: Dp = 84.dp,
    enabled: Boolean = true,
    customBorderColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val isDark = LocalIsDarkTheme.current

    val motionState = rememberTouchMotionState()
    val (dragAxes, claimAxes, cancelOnLeave) = when (motionMode) {
        ColorOsMotionMode.NONE -> Triple(TouchDragAxes.None, TouchDragAxes.None, true)
        ColorOsMotionMode.FLOATING_2D -> Triple(TouchDragAxes.Both, TouchDragAxes.Both, false)
        ColorOsMotionMode.VERTICAL_LIST_SAFE -> Triple(TouchDragAxes.Horizontal, TouchDragAxes.None, true)
        ColorOsMotionMode.HORIZONTAL_ROW_SAFE -> Triple(TouchDragAxes.None, TouchDragAxes.None, true)
    }

    val isAccent = contourStyle == ColorOsContourStyle.ACCENT_PRIMARY
    val highlightColor = if (isAccent) TouchMotionDefaults.AccentHighlight else Color.White
    val highlightAlpha = when {
        withGlow -> if (isAccent) 0.14f else 0.06f
        isAccent -> TouchMotionDefaults.AccentHighlightAlpha
        else -> TouchMotionDefaults.HighlightAlpha
    }

    val isLifted by remember(motionState) {
        derivedStateOf { motionState.highlight > 0.01f }
    }

    this
        .zIndex(if (isLifted) 1f else 0f)
        .then(
            if (motionMode != ColorOsMotionMode.NONE) {
                Modifier.touchMotion(
                    enabled = enabled,
                    shape = shape,
                    dragAxes = dragAxes,
                    claimAxes = claimAxes,
                    cancelOnLeave = cancelOnLeave,
                    highlight = highlightColor,
                    highlightAlpha = highlightAlpha,
                    yieldToConsumers = motionMode != ColorOsMotionMode.FLOATING_2D,
                    state = motionState
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(backgroundColor)
        .then(
            if (isAccent) Modifier.buttonRim(shape = shape, strength = 0.28f)
            else Modifier
        )
        .then(
            if (withGlow && enabled) {
                Modifier.touchGlow(strength = glowStrength, radius = glowRadius, enabled = true)
            } else {
                Modifier
            }
        )
        .then(
            if (isAccent) Modifier
            else Modifier.colorOsContour(
                shape = shape,
                style = contourStyle,
                isDark = isDark,
                activeAlphaBoost = { motionState.highlight },
                customBorderColor = customBorderColor
            )
        )
        .then(
            if (onClick != null) {
                Modifier.irisClickable(
                    onClick = onClick,
                    enabled = enabled,
                    haptic = haptic
                )
            } else {
                Modifier
            }
        )
}

/**
 * Translucent ColorOS 17 Light-Mode frosted white glass vertical gradient (`0.48f -> 0.38f`)
 * for inline glass controls sitting inside a scrolling surface (non-backdrop fallback).
 */
val LightModeFrostedGlassBrush: Brush = Brush.verticalGradient(
    listOf(
        Color.White.copy(alpha = 0.48f),
        Color.White.copy(alpha = 0.38f)
    )
)

/**
 * Reusable 120Hz-safe `1.dp` top-lit Iris Glass specular hairline rim.
 * Defaults to `Color.White.copy(0.14f)` -> `Color.White.copy(0.04f)` in Dark/AMOLED mode
 * and a crisp `Color.Black.copy(0.06f)` hairline in Light mode, cached inside [drawWithCache].
 */
fun Modifier.irisTopLitRim(
    shape: Shape,
    isDark: Boolean,
    strokeWidth: Dp = 1.dp,
    topColor: Color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
    bottomColor: Color = if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.06f)
): Modifier = composed {
    val brush = remember(topColor, bottomColor) {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    }
    this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = Stroke(width = strokeWidth.toPx())
        onDrawWithContent {
            drawContent()
            drawOutline(outline = outline, brush = brush, style = stroke)
        }
    }
}

/**
 * ColorOS 17 double-rim frosted glass capsule finish shared by the top-bar merged status pill
 * and bottom floating rest timer pill (outer specular hairline + inset inner top sheen).
 */
fun Modifier.irisDoubleGlassRim(
    shape: Shape,
    isDark: Boolean
): Modifier = composed {
    val outerBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.20f),
                0.5f to Color.White.copy(alpha = 0.08f),
                1.0f to Color.White.copy(alpha = 0.04f)
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.08f),
                1.0f to Color.Black.copy(alpha = 0.08f)
            )
        }
    }
    val innerBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.14f),
                0.45f to Color.White.copy(alpha = 0.03f),
                1.0f to Color.Transparent
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.85f),
                0.55f to Color.White.copy(alpha = 0.45f),
                1.0f to Color.White.copy(alpha = 0.25f)
            )
        }
    }
    this.drawWithCache {
        val outerStrokePx = 1.dp.toPx()
        val innerStrokePx = 0.8.dp.toPx()
        val insetPx = 1.25.dp.toPx()
        val outerOutline = shape.createOutline(size, layoutDirection, this)
        val innerSize = Size(
            width = (size.width - insetPx * 2f).coerceAtLeast(1f),
            height = (size.height - insetPx * 2f).coerceAtLeast(1f)
        )
        val innerOutline = shape.createOutline(innerSize, layoutDirection, this)
        val outerStroke = Stroke(width = outerStrokePx)
        val innerStroke = Stroke(width = innerStrokePx)
        onDrawWithContent {
            drawContent()
            drawOutline(outline = outerOutline, brush = outerBrush, style = outerStroke)
            translate(left = insetPx, top = insetPx) {
                drawOutline(outline = innerOutline, brush = innerBrush, style = innerStroke)
            }
        }
    }
}
