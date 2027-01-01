package com.martin.fitness.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.martin.fitness.ui.notifications.LiveNotificationContentCalculator
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.timer.RestTimerState
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.buttonRim
import dev.irisui.effects.glass
import dev.irisui.inputs.IrisProgressBar
import java.util.Locale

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
 * - Consistent `-15s`, `Pause/Play`, `+15s`, and `×` dismiss actions
 * - Done state shows `✓ Rest Done`, `+15s`, and `×`
 * - `IrisProgressBar` is cleanly inset and clipped strictly inside the pill's rounded bottom bounds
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
    val semantics = LocalSemanticColors.current
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val formatted = String.format(Locale.US, "%d:%02d", mins, secs)
    val isDone = timer.finishedAlert || timer.remainingSeconds == 0
    val progressFraction = if (isDone) 1f else timer.progress

    val totalMs = timer.totalDurationMs.takeIf { it > 0L }
        ?: (timer.totalSeconds.coerceAtLeast(1) * 1_000L)
    val remainingMs = timer.remainingMs.takeIf { it > 0L }
        ?: (timer.remainingSeconds.coerceAtLeast(0) * 1_000L)
    val targetPhaseColor = if (isDone) {
        Color(LiveNotificationContentCalculator.COLOR_REST_EMERALD)
    } else {
        Color(
            LiveNotificationContentCalculator.resolveRestPhaseColor(
                remainingMs = remainingMs,
                totalDurationMs = totalMs,
                isPaused = timer.isPaused
            )
        )
    }

    val colors = IrisTheme.colors
    val accent by animateColorAsState(
        targetValue = targetPhaseColor,
        animationSpec = tween(durationMillis = 260),
        label = "restTimerPhaseAccent"
    )
    val capsuleShape = IrisTheme.shapes.pill

    val containerModifier = if (wrapInGlass) {
        modifier
            .fillMaxWidth()
            .glass(capsuleShape, GlassDefaults.bottomBar())
            .clip(capsuleShape)
            .buttonRim(capsuleShape, strength = 0.24f)
    } else {
        modifier
            .fillMaxWidth()
            .clip(capsuleShape)
    }

    Column(
        modifier = containerModifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    IrisIcon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                        contentDescription = "Rest timer",
                        tint = accent,
                        size = 16.dp
                    )
                }
                IrisText(
                    text = if (isDone) "Rest Done" else formatted,
                    style = IrisTheme.typography.title.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = when {
                        isDone -> semantics.optimalGreen
                        timer.isPaused -> colors.content.copy(alpha = 0.72f)
                        else -> colors.content
                    },
                    softWrap = false,
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isDone) {
                    CapsuleTextAction(
                        label = "-15s",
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

        // Inset inside capsule's rounded bottom edge so progress bar never clips/bleeds at corners
        IrisProgressBar(
            progress = progressFraction,
            color = accent,
            trackColor = colors.trackEmpty.copy(alpha = 0.35f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 3.dp)
                .height(3.dp)
                .clip(capsuleShape)
        )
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
            .height(30.dp)
            .colorOsInteractiveSurface(
                shape = shape,
                backgroundColor = colors.content.copy(alpha = 0.08f),
                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.FLOATING_2D,
                haptic = IrisHaptic.Tap,
                withGlow = true,
                glowStrength = 0.18f,
                glowRadius = 60.dp,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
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
    val shape = IrisTheme.shapes.pill
    Box(
        modifier = Modifier
            .size(30.dp)
            .colorOsInteractiveSurface(
                shape = shape,
                backgroundColor = if (filled) accent.copy(alpha = 0.22f) else colors.content.copy(alpha = 0.08f),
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
            size = 16.dp
        )
    }
}
