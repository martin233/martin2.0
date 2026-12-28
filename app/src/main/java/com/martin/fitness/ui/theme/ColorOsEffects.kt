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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Subtle ColorOS Contour Glow gradient rim brush for floating glass accents (Live Alert / sheets).
 */
fun contourGlowBrush(
    isDark: Boolean,
    accentColor: Color = Color.Unspecified,
    intensity: Float = 1f
): Brush {
    val topLeft = when {
        accentColor != Color.Unspecified -> accentColor.copy(alpha = (if (isDark) 0.50f else 0.36f) * intensity)
        isDark -> Color.White.copy(alpha = 0.16f * intensity)
        else -> Color.White.copy(alpha = 0.85f * intensity)
    }
    val mid = when {
        accentColor != Color.Unspecified -> accentColor.copy(alpha = (if (isDark) 0.16f else 0.12f) * intensity)
        isDark -> Color.White.copy(alpha = 0.06f * intensity)
        else -> Color(0xFF94A3B8).copy(alpha = 0.14f * intensity)
    }
    val bottomRight = when {
        isDark -> Color.White.copy(alpha = 0.02f * intensity)
        else -> Color(0xFF64748B).copy(alpha = 0.08f * intensity)
    }
    return Brush.linearGradient(
        colors = listOf(topLeft, mid, bottomRight),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

/**
 * ColorOS Flexible Feedback Physics + Subtle Luminous Touch.
 * Active strictly when UiStyle == COLOR_OS_FLUID.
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
        isDark -> Color.White
        else -> Color(0xFF007AFF)
    }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            launch { glowAlpha.animateTo(if (isDark) 0.16f else 0.11f, tween(90)) }
            launch { glowRadiusFactor.animateTo(0.85f, spring(dampingRatio = 0.72f, stiffness = 420f)) }
        } else if (glowAlpha.value > 0f) {
            launch { glowRadiusFactor.animateTo(1.2f, tween(220)) }
            launch { glowAlpha.animateTo(0f, tween(240)) }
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
            indication = null,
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
                                resolvedGlowColor.copy(alpha = alpha * 0.3f),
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
 * Native OPPO ColorOS soft pill toggle switch (#007AFF active, soft neutral off).
 * Falls back to Material 3 Switch for MATERIAL_YOU and STEALTH_GYM.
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
            Color(0xFF007AFF)
        } else {
            if (isDark) Color(0xFF333741) else Color(0xFFD8DDE6)
        },
        animationSpec = tween(180),
        label = "colorOsSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "colorOsSwitchThumb"
    )

    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .colorOsElasticPress(
                enabled = enabled,
                glowColor = Color.White,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.18f)
                )
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Clean native ColorOS circular check button when COLOR_OS_FLUID is active,
 * or standard Material 3 Checkbox for MATERIAL_YOU / STEALTH_GYM.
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
    val activeColor = Color(0xFF007AFF)
    val bgColor by animateColorAsState(
        targetValue = if (checked) activeColor else Color.Transparent,
        animationSpec = tween(160),
        label = "colorOsCircleCheckBg"
    )
    val ringColor = if (isDark) Color(0xFF474C57) else Color(0xFFCBD1DC)

    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (!checked) Modifier.border(1.5.dp, ringColor, CircleShape)
                else Modifier
            )
            .colorOsElasticPress(
                glowColor = activeColor,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Borderless soft-grey pill numeric input for ColorOS Fluid (14.dp corners, #F2F4F7 light / #252830 dark).
 * Shows a subtle #007AFF focus ring ONLY when actively focused.
 */
@Composable
fun ColorOsBorderlessNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val fill = if (isDark) Color(0xFF252830) else Color(0xFFF2F2F4)
    val focusRing = Color(0xFF007AFF)

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(fill)
            .then(
                if (isFocused) Modifier.border(1.5.dp, focusRing.copy(alpha = 0.85f), shape)
                else Modifier
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            cursorBrush = SolidColor(focusRing),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    if (isFocused != state.isFocused) {
                        isFocused = state.isFocused
                        onFocusChange(state.isFocused)
                    }
                },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

/**
 * Clean circular floating icon button matching native OPPO system apps:
 * Pure white #FFFFFF in light mode (#1C1E22 in dark), soft ambient shadow, zero grey border.
 */
@Composable
fun ColorOsCircularIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceColor = if (isDark) Color(0xFF1C1E22) else Color.White

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (isDark) 8.dp else 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.10f)
            )
            .clip(CircleShape)
            .background(surfaceColor)
            .colorOsElasticPress(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Adaptive Rounded Progress Bar.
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
            .height(8.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animatedProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
