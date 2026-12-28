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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.timer.RestTimerState
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.glass
import dev.irisui.effects.irisClickable
import dev.irisui.effects.touchGlow
import dev.irisui.effects.touchMotion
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
        FloatingRestTimerCard(
            timer = timer,
            onAdjust = onAdjust,
            onTogglePause = onTogglePause,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun FloatingRestTimerCard(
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

    if (style.isColorOsFluid) {
        val colors = IrisTheme.colors
        val accent = if (timer.finishedAlert) semantics.optimalGreen else colors.accent
        val shape = IrisTheme.shapes.card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glass(shape, GlassDefaults.bottomBar())
                .clip(shape)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(IrisTheme.shapes.pill)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            IrisIcon(
                                imageVector = if (timer.finishedAlert) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                                contentDescription = "Rest timer",
                                tint = accent,
                                size = 19.dp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IrisText(
                                    text = if (timer.finishedAlert) "Rest Complete" else formatted,
                                    style = IrisTheme.typography.title.copy(fontWeight = FontWeight.Bold),
                                    color = colors.content
                                )
                                if (timer.isPaused && !timer.finishedAlert) {
                                    IrisText(
                                        text = "PAUSED",
                                        style = IrisTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent
                                    )
                                }
                            }
                            IrisText(
                                text = timer.exerciseName.ifBlank { "Live Rest Alert" },
                                style = IrisTheme.typography.subtitleSmall,
                                color = colors.contentSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .touchMotion(shape = IrisTheme.shapes.pill, highlightAlpha = 0f)
                            .clip(IrisTheme.shapes.pill)
                            .background(colors.content.copy(alpha = 0.10f))
                            .touchGlow(strength = 0.16f, radius = 60.dp)
                            .irisClickable(onClick = onDismiss, haptic = null),
                        contentAlignment = Alignment.Center
                    ) {
                        IrisIcon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss timer",
                            tint = colors.content,
                            size = 16.dp
                        )
                    }
                }

                IrisProgressBar(
                    progress = if (timer.finishedAlert) 1f else timer.progress,
                    color = accent,
                    trackColor = colors.trackEmpty
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IrisTimerActionPill(
                        label = "-15s",
                        accent = accent,
                        onClick = { onAdjust(-15) },
                        modifier = Modifier.weight(1f)
                    )
                    IrisTimerActionPill(
                        label = if (timer.isPaused) "Resume" else "Pause",
                        accent = accent,
                        filled = true,
                        onClick = onTogglePause,
                        modifier = Modifier.weight(1.2f)
                    )
                    IrisTimerActionPill(
                        label = "+15s",
                        accent = accent,
                        onClick = { onAdjust(15) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        return
    }

    // Material You & Stealth Gym sticky bar
    MartinCard(
        containerColor = if (timer.finishedAlert) {
            semantics.optimalGreenContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        borderColor = if (timer.finishedAlert) semantics.optimalGreen else MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (timer.finishedAlert) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                    contentDescription = "Rest timer",
                    tint = if (timer.finishedAlert) semantics.optimalGreen else MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (timer.finishedAlert) "Rest Complete — Next Set!" else "Rest Timer • $formatted",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timer.exerciseName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss timer", modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { if (timer.finishedAlert) 1f else timer.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { onAdjust(-15) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("-15s")
            }
            FilledTonalButton(
                onClick = onTogglePause,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.weight(1.1f)
            ) {
                Icon(
                    imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (timer.isPaused) "Resume" else "Pause")
            }
            OutlinedButton(
                onClick = { onAdjust(15) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("+15s")
            }
        }
    }
}

@Composable
private fun IrisTimerActionPill(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    val colors = IrisTheme.colors
    val shape = IrisTheme.shapes.pill
    Box(
        modifier = modifier
            .height(34.dp)
            .touchMotion(shape = shape, highlightAlpha = 0f)
            .clip(shape)
            .background(if (filled) accent.copy(alpha = 0.22f) else colors.content.copy(alpha = 0.08f))
            .touchGlow(strength = 0.16f, radius = 80.dp)
            .irisClickable(onClick = onClick, haptic = null),
        contentAlignment = Alignment.Center
    ) {
        IrisText(
            text = label,
            style = IrisTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
            color = if (filled) accent else colors.content
        )
    }
}
