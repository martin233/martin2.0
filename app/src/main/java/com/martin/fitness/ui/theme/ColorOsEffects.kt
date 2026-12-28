package com.martin.fitness.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * ColorOS 17 Contour Glow gradient rim brush:
 * Brighter specular highlight along the top-left edge, softly fading toward the bottom-right.
 */
fun contourGlowBrush(
    isDark: Boolean,
    accentColor: Color = Color.Unspecified,
    intensity: Float = 1f
): Brush {
    val topLeft = when {
        accentColor != Color.Unspecified -> accentColor.copy(alpha = (if (isDark) 0.58f else 0.45f) * intensity)
        isDark -> Color.White.copy(alpha = 0.24f * intensity)
        else -> Color.White.copy(alpha = 0.92f * intensity)
    }
    val mid = when {
        accentColor != Color.Unspecified -> accentColor.copy(alpha = (if (isDark) 0.20f else 0.16f) * intensity)
        isDark -> Color.White.copy(alpha = 0.08f * intensity)
        else -> Color(0xFF94A3B8).copy(alpha = 0.22f * intensity)
    }
    val bottomRight = when {
        isDark -> Color.White.copy(alpha = 0.03f * intensity)
        else -> Color(0xFF64748B).copy(alpha = 0.14f * intensity)
    }
    return Brush.linearGradient(
        colors = listOf(topLeft, mid, bottomRight),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

/**
 * Applies a subtle ColorOS 17 Contour Glow rim border when UiStyle == COLOR_OS_FLUID.
 */
fun Modifier.contourGlowRim(
    shape: Shape,
    width: Dp = 1.dp,
    accentColor: Color = Color.Unspecified,
    intensity: Float = 1f
): Modifier = composed {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    if (!style.isColorOsFluid) return@composed this
    this.border(
        width = width,
        brush = contourGlowBrush(isDark = isDark, accentColor = accentColor, intensity = intensity),
        shape = shape
    )
}

/**
 * ColorOS 17 Flexible Feedback Physics + Luminous Touch Glow.
 *
 * When UiStyle == COLOR_OS_FLUID:
 * - Compresses smoothly to scale = 0.965f on press and rebounds with elastic spring physics
 *   (Spring.DampingRatioMediumBouncy).
 * - Renders a subtle radial luminous glow burst centered on the exact touch point.
 *
 * No-op when UiStyle is MATERIAL_YOU or STEALTH_GYM so those presets stay completely untouched.
 */
fun Modifier.colorOsElasticPress(
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    glowColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val style = LocalAppStyle.current
    if (!style.isColorOsFluid) {
        return@composed if (onClick != null) {
            this.clickable(
                enabled = enabled,
                interactionSource = interactionSource ?: remember { MutableInteractionSource() },
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
        } else {
            this
        }
    }

    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isPressedFromInteraction by resolvedInteractionSource.collectIsPressedAsState()
    var isPressedPointer by remember { mutableStateOf(false) }
    var touchPoint by remember { mutableStateOf<Offset?>(null) }

    val glowAlpha = remember { Animatable(0f) }
    val glowRadiusFactor = remember { Animatable(0.35f) }

    val isPressed = (isPressedFromInteraction || isPressedPointer) && enabled
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "colorOsElasticScale"
    )

    val isDark = LocalIsDarkTheme.current
    val resolvedGlowColor = when {
        glowColor != Color.Unspecified -> glowColor
        isDark -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary
    }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            launch { glowAlpha.animateTo(if (isDark) 0.28f else 0.18f, tween(90)) }
            launch { glowRadiusFactor.animateTo(0.85f, spring(dampingRatio = 0.7f, stiffness = 420f)) }
        } else if (glowAlpha.value > 0f) {
            launch { glowRadiusFactor.animateTo(1.25f, tween(240)) }
            launch { glowAlpha.animateTo(0f, tween(260)) }
        }
    }

    val touchTracker = Modifier.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            touchPoint = down.position
            isPressedPointer = true
            waitForUpOrCancellation()
            isPressedPointer = false
        }
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = resolvedInteractionSource,
            indication = null, // Replace flat Material ripple with Luminous Touch
            onClick = onClick
        )
    } else {
        Modifier
    }

    this
        .then(touchTracker)
        .then(clickModifier)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            val alpha = glowAlpha.value
            if (alpha > 0.005f) {
                val center = touchPoint ?: Offset(size.width / 2f, size.height / 2f)
                val radius = maxOf(size.width, size.height) * glowRadiusFactor.value
                if (radius > 1f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                resolvedGlowColor.copy(alpha = alpha),
                                resolvedGlowColor.copy(alpha = alpha * 0.35f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                }
            }
        }
}

/**
 * Adaptive Switch: renders an oversized ColorOS 17 pill toggle with elastic luminous press
 * when COLOR_OS_FLUID is active, or the standard Material 3 Switch otherwise.
 */
@Composable
fun ColorOsAdaptiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val style = LocalAppStyle.current
    if (!style.isColorOsFluid) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
        return
    }

    val isDark = LocalIsDarkTheme.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            if (isDark) Color(0xFF2E323B) else Color(0xFFD5DCE6)
        },
        animationSpec = tween(180),
        label = "colorOsSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "colorOsSwitchThumb"
    )

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 0.8.dp,
                brush = contourGlowBrush(isDark = isDark, intensity = if (checked) 1.1f else 0.7f),
                shape = CircleShape
            )
            .colorOsElasticPress(
                enabled = enabled,
                glowColor = if (checked) Color.White else MaterialTheme.colorScheme.primary,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(elevation = 3.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Adaptive Set Completion Check Control:
 * Renders a sleek ColorOS 17 rounded luminous check pill in COLOR_OS_FLUID,
 * or the standard Material 3 Checkbox in MATERIAL_YOU / STEALTH_GYM.
 */
@Composable
fun ColorOsAdaptiveSetCheck(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalAppStyle.current
    if (!style.isColorOsFluid) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier
        )
        return
    }

    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val bgColor by animateColorAsState(
        targetValue = if (checked) semantics.optimalGreen else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(180),
        label = "colorOsCheckBg"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(shape)
            .background(bgColor)
            .border(
                width = 1.dp,
                brush = contourGlowBrush(
                    isDark = isDark,
                    accentColor = if (checked) semantics.optimalGreen else Color.Unspecified
                ),
                shape = shape
            )
            .colorOsElasticPress(
                glowColor = if (checked) Color.White else semantics.optimalGreen,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = if (checked) "Completed" else "Mark complete",
            tint = if (checked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Adaptive Rounded Progress Bar:
 * Renders a thick, smooth capsule bar with a luminous leading highlight in COLOR_OS_FLUID,
 * or standard Material 3 LinearProgressIndicator in MATERIAL_YOU / STEALTH_GYM.
 */
@Composable
fun ColorOsAdaptiveProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    modifier: Modifier = Modifier
) {
    val style = LocalAppStyle.current
    val clamped = progress.coerceIn(0f, 1f)
    if (!style.isColorOsFluid) {
        LinearProgressIndicator(
            progress = { clamped },
            color = color,
            trackColor = trackColor,
            modifier = modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        return
    }

    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
        label = "colorOsProgress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animatedProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(color.copy(alpha = 0.82f), color)
                        )
                    )
            )
        }
    }
}

/**
 * Subtle helper for ColorOS 17 clickable pill surface with elastic press & Contour Glow.
 */
@Composable
fun ColorOsGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    accentGlow: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .border(
                width = 1.dp,
                brush = contourGlowBrush(isDark = isDark),
                shape = CircleShape
            )
            .colorOsElasticPress(
                glowColor = accentGlow,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
