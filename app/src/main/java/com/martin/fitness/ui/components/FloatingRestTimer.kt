package com.martin.fitness.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.ui.notifications.RestTimerPhase
import com.martin.fitness.ui.notifications.RestTimerPhaseCalculator
import com.martin.fitness.ui.timer.RestTimerState
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.glass
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Isolated leaf collector for the floating rest timer overlay so 1-second timer ticks
 * recompose strictly inside this overlay and never invalidate parent scaffolds or lists.
 */
@Composable
fun FloatingRestTimerOverlay(
    timerStateFlow: StateFlow<RestTimerState>,
    onAdjust: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timer by timerStateFlow.collectAsStateWithLifecycle()
    FloatingRestTimerOverlay(
        timer = timer,
        onAdjust = onAdjust,
        onTogglePause = onTogglePause,
        onDismiss = onDismiss,
        modifier = modifier
    )
}

@Composable
fun FloatingRestTimerOverlay(
    timer: RestTimerState,
    onAdjust: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = timer.isActive,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        IrisRestTimerPill(
            timer = timer,
            onAdjust = onAdjust,
            onTogglePause = onTogglePause,
            onDismiss = onDismiss
        )
    }
}

/**
 * Shared ColorOS 17 frosted-glass rest timer pill used identically across the global tabs
 * and Focused Single-Exercise Mode:
 * - Full-pill translucent ColorOS liquid progress fill drawn strictly in the draw phase over `.glass(...)`
 * - Consistent `−15s`, `Pause/Play`, `+15s`, and `×` dismiss actions
 * - Done state shows `✓ Rest done`, `+15s`, and `×`
 */
@Composable
fun IrisRestTimerPill(
    timer: RestTimerState,
    onAdjust: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    wrapInGlass: Boolean = true
) {
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val formatted = String.format(Locale.US, "%d:%02d", mins, secs)
    val isDone = timer.finishedAlert || timer.remainingSeconds == 0
    val progressFraction = (if (isDone) 1f else timer.progress).coerceIn(0f, 1f)

    val totalMs = timer.totalDurationMs.takeIf { it > 0L }
        ?: (timer.totalSeconds.coerceAtLeast(1) * 1_000L)
    val remainingMs = timer.remainingMs.takeIf { it > 0L }
        ?: (timer.remainingSeconds.coerceAtLeast(0) * 1_000L)
    val phase = if (isDone) {
        RestTimerPhase.GO_TIME
    } else {
        RestTimerPhaseCalculator.resolvePhase(
            remainingMs = remainingMs,
            totalDurationMs = totalMs,
            isPaused = timer.isPaused
        )
    }
    val targetPhaseColor = Color(phase.colorArgb)

    val colors = IrisTheme.colors
    val isDark = colors.isDark
    val emerald = Color(RestTimerPhaseCalculator.COLOR_GO_TIME_EMERALD)
    val accent by animateColorAsState(
        targetValue = targetPhaseColor,
        animationSpec = tween(durationMillis = 260),
        label = "restTimerPhaseAccent"
    )
    val animatedProgressState = animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 260),
        label = "restTimerLiquidProgress"
    )
    val primaryNeutralText = if (isDark) Color.White else Color(0xFF111318)
    val capsuleShape = CircleShape

    // Draw-phase-only full-pill translucent ColorOS liquid fill + crisp leading-edge sheen
    val liquidFillModifier = Modifier.drawBehind {
        val fraction = animatedProgressState.value.coerceIn(0f, 1f)
        val fillWidth = size.width * fraction
        if (fillWidth > 0.5f) {
            val startAlpha = if (isDark) 0.14f else 0.12f
            val endAlpha = if (isDark) 0.24f else 0.20f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        accent.copy(alpha = startAlpha),
                        accent.copy(alpha = endAlpha)
                    ),
                    startX = 0f,
                    endX = fillWidth
                ),
                topLeft = Offset.Zero,
                size = Size(width = fillWidth, height = size.height)
            )
            if (!isDone && fraction in 0.02f..0.98f) {
                val edgeWidth = 1.5.dp.toPx()
                val edgeAlpha = if (isDark) 0.56f else 0.44f
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to accent.copy(alpha = edgeAlpha * 0.35f),
                        0.5f to accent.copy(alpha = edgeAlpha),
                        1.0f to accent.copy(alpha = edgeAlpha * 0.35f)
                    ),
                    topLeft = Offset(x = (fillWidth - edgeWidth * 0.5f).coerceAtLeast(0f), y = 0f),
                    size = Size(width = edgeWidth, height = size.height)
                )
            }
        }
    }

    val doneRimModifier = if (isDone) {
        Modifier.irisTopLitRim(
            shape = capsuleShape,
            isDark = isDark,
            strokeWidth = 1.dp,
            topColor = emerald.copy(alpha = if (isDark) 0.46f else 0.38f),
            bottomColor = emerald.copy(alpha = if (isDark) 0.22f else 0.18f)
        )
    } else {
        Modifier
    }

    val containerModifier = if (wrapInGlass) {
        modifier
            .fillMaxWidth()
            .glass(capsuleShape, GlassDefaults.bottomBar())
            .clip(capsuleShape)
            .then(liquidFillModifier)
            .then(
                if (isDone) doneRimModifier else Modifier.irisDoubleGlassRim(capsuleShape, isDark = isDark)
            )
    } else {
        modifier
            .fillMaxWidth()
            .clip(capsuleShape)
            .then(liquidFillModifier)
            .then(doneRimModifier)
    }

    Row(
        modifier = containerModifier
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isDone) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(emerald),
                    contentAlignment = Alignment.Center
                ) {
                    IrisIcon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Rest done",
                        tint = Color.White,
                        size = 18.dp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (isDark) 0.18f else 0.14f))
                        .irisTopLitRim(
                            shape = CircleShape,
                            isDark = isDark,
                            strokeWidth = 1.dp,
                            topColor = accent.copy(alpha = if (isDark) 0.56f else 0.44f),
                            bottomColor = accent.copy(alpha = if (isDark) 0.18f else 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IrisIcon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Rest timer",
                        tint = accent,
                        size = 16.dp
                    )
                }
            }
            IrisText(
                text = if (isDone) "Rest done" else formatted,
                style = IrisTheme.typography.title.copy(
                    fontSize = if (isDone) 17.sp else 21.sp,
                    fontWeight = if (isDone) FontWeight.SemiBold else FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = when {
                    isDone -> primaryNeutralText
                    timer.isPaused -> primaryNeutralText.copy(alpha = 0.68f)
                    else -> primaryNeutralText
                },
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isDone) {
                CapsuleTextAction(
                    label = "\u221215s",
                    onClick = { onAdjust(-15) }
                )
                CapsuleIconAction(
                    icon = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (timer.isPaused) "Resume timer" else "Pause timer",
                    accent = accent,
                    filled = true,
                    onClick = onTogglePause
                )
            }
            CapsuleTextAction(
                label = "+15s",
                onClick = { onAdjust(15) }
            )
            CapsuleIconAction(
                icon = Icons.Rounded.Close,
                contentDescription = "Dismiss timer",
                accent = colors.content,
                filled = false,
                onClick = onDismiss
            )
        }
    }
}

@Composable
private fun CapsuleTextAction(
    label: String,
    onClick: () -> Unit
) {
    val colors = IrisTheme.colors
    val shape = IrisTheme.shapes.pill
    Box(
        modifier = Modifier
            .height(38.dp)
            .widthIn(min = 44.dp)
            .colorOsInteractiveSurface(
                shape = shape,
                backgroundColor = colors.content.copy(alpha = if (colors.isDark) 0.10f else 0.08f),
                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.FLOATING_2D,
                haptic = IrisHaptic.Tap,
                withGlow = true,
                glowStrength = 0.18f,
                glowRadius = 60.dp,
                onClick = onClick
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        IrisText(
            text = label,
            style = IrisTheme.typography.label.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = colors.content,
            softWrap = false,
            maxLines = 1
        )
    }
}

@Composable
private fun CapsuleIconAction(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    filled: Boolean,
    onClick: () -> Unit
) {
    val colors = IrisTheme.colors
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(38.dp)
            .colorOsInteractiveSurface(
                shape = shape,
                backgroundColor = if (filled) {
                    accent.copy(alpha = if (colors.isDark) 0.24f else 0.18f)
                } else {
                    colors.content.copy(alpha = if (colors.isDark) 0.10f else 0.08f)
                },
                contourStyle = if (filled) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.FLOATING_2D,
                haptic = IrisHaptic.Tap,
                withGlow = true,
                glowStrength = 0.18f,
                glowRadius = 56.dp,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        IrisIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (filled) accent else colors.content,
            size = 17.dp
        )
    }
}
