package com.martin.fitness.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.timer.RestTimerState
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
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
        FloatingRestTimerCapsule(
            timer = timer,
            onAdjust = onAdjust,
            onTogglePause = onTogglePause,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun FloatingRestTimerCapsule(
    timer: RestTimerState,
    onAdjust: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val formatted = String.format(Locale.US, "%d:%02d", mins, secs)
    val isDone = timer.finishedAlert || timer.remainingSeconds == 0
    val progressFraction = if (isDone) 1f else timer.progress

    if (style.isColorOsFluid) {
        // Sleek single-row frosted Iris capsule with slim progress bar along its bottom edge
        val colors = IrisTheme.colors
        val accent = if (isDone) semantics.optimalGreen else colors.accent
        val capsuleShape = IrisTheme.shapes.pill

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glass(capsuleShape, GlassDefaults.bottomBar())
                .clip(capsuleShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Icon + Countdown / Done
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    IrisIcon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                        contentDescription = "Rest timer",
                        tint = accent,
                        size = 18.dp
                    )
                    IrisText(
                        text = if (isDone) "Rest Done" else formatted,
                        style = IrisTheme.typography.title.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isDone) accent else colors.content,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                // Right: Compact single-row controls (hide -15s & Pause/Play when Done)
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

            // Slim 3.dp Iris progress bar tucked cleanly along the bottom edge
            IrisProgressBar(
                progress = progressFraction,
                color = accent,
                trackColor = colors.trackEmpty.copy(alpha = 0.35f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(3.dp)
            )
        }
        return
    }

    // Compact single-row Material You / Stealth Gym capsule
    MartinCard(
        containerColor = if (isDone) {
            semantics.optimalGreenContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        borderColor = if (isDone) semantics.optimalGreen else MaterialTheme.colorScheme.primary,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                        contentDescription = "Rest timer",
                        tint = if (isDone) semantics.optimalGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isDone) "Rest Done" else formatted,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1,
                        color = if (isDone) semantics.optimalGreenOnContainer else MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isDone) {
                        TextButton(onClick = { onAdjust(-15) }) { Text("-15s") }
                        IconButton(onClick = onTogglePause, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (timer.isPaused) "Resume" else "Pause",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    TextButton(onClick = { onAdjust(15) }) { Text("+15s") }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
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
