package com.martin.fitness.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.martin.fitness.ui.theme.LocalAppStyle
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
    focused: Boolean = false
): Modifier = composed {
    if (!LocalAppStyle.current.isColorOsFluid || style == ColorOsContourStyle.NONE) return@composed this

    val strokeWidth: Dp = when (style) {
        ColorOsContourStyle.NONE -> 0.dp
        ColorOsContourStyle.PRIMARY_CARD -> if (isDark) 0.9.dp else 0.75.dp
        ColorOsContourStyle.RECESSED_PILL -> 0.65.dp
        ColorOsContourStyle.COMPLETED_EMERALD -> 0.9.dp
        ColorOsContourStyle.ACCENT_PRIMARY -> 0.75.dp
        ColorOsContourStyle.SHEET_TOP_EDGE -> 0.85.dp
    }

    val baseBrush = remember(style, isDark) {
        when (style) {
            ColorOsContourStyle.NONE -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            ColorOsContourStyle.PRIMARY_CARD -> if (isDark) {
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.15f),
                    0.5f to Color.White.copy(alpha = 0.055f),
                    1.0f to Color.White.copy(alpha = 0.02f)
                )
            } else {
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.025f),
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
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current

    if (!style.isColorOsFluid) {
        val base = this.clip(shape).background(backgroundColor)
        return@composed if (onClick != null) {
            base.clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                onClick = onClick
            )
        } else {
            base
        }
    }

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

    this
        .zIndex(if (motionState.highlight > 0.01f) 1f else 0f)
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
                activeAlphaBoost = { motionState.highlight }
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
