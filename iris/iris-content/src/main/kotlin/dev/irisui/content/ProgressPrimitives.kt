package dev.irisui.content

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.buttonRim
import dev.irisui.effects.glass
import dev.irisui.effects.touchGlow
import dev.irisui.effects.touchMotion

/**
 * Three-state execution status for non-linear workout flows and multi-step checklists.
 */
enum class IrisProgressState {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED,
}

/**
 * Default emerald token used by Iris completion badges across Light, Dark, and AMOLED themes.
 */
val IrisEmeraldDark = Color(0xFF30D158)
val IrisEmeraldLight = Color(0xFF15803D)

/**
 * Reusable 3-state leading squircle badge:
 * - [IrisProgressState.COMPLETED]: solid emerald fill with crisp white check mark.
 * - [IrisProgressState.IN_PROGRESS]: active Iris accent tint with subtle accent ring and bold ink.
 * - [IrisProgressState.NOT_STARTED]: neutral Iris field fill (or optional custom highlight container).
 */
@Composable
fun IrisProgressStatusBadge(
    state: IrisProgressState,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    completedColor: Color = if (IrisTheme.colors.isDark) IrisEmeraldDark else IrisEmeraldLight,
    notStartedContainerColor: Color = IrisTheme.colors.field,
    notStartedContentColor: Color = IrisTheme.colors.contentSecondary,
    inProgressContainerColor: Color = Color.Unspecified,
    inProgressContentColor: Color = Color.Unspecified,
    inProgressRingColor: Color = Color.Unspecified,
) {
    val colors = IrisTheme.colors
    val motion = IrisTheme.motion
    val shape = RoundedCornerShape(12.dp)
    val resolvedInProgressBg = if (inProgressContainerColor != Color.Unspecified) {
        inProgressContainerColor
    } else {
        colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
    }
    val resolvedInProgressFg = if (inProgressContentColor != Color.Unspecified) {
        inProgressContentColor
    } else {
        colors.accentText
    }
    val resolvedInProgressRing = if (inProgressRingColor != Color.Unspecified) {
        inProgressRingColor
    } else {
        colors.accent
    }
    val targetBg = when (state) {
        IrisProgressState.COMPLETED -> completedColor
        IrisProgressState.IN_PROGRESS -> resolvedInProgressBg
        IrisProgressState.NOT_STARTED -> notStartedContainerColor
    }
    val targetFg = when (state) {
        IrisProgressState.COMPLETED -> Color.White
        IrisProgressState.IN_PROGRESS -> resolvedInProgressFg
        IrisProgressState.NOT_STARTED -> notStartedContentColor
    }
    val bg by animateColorAsState(targetValue = targetBg, animationSpec = motion.fade(), label = "badgeBg")
    val fg by animateColorAsState(targetValue = targetFg, animationSpec = motion.fade(), label = "badgeFg")

    val popScale = remember { Animatable(1f) }
    var prevState by remember { mutableStateOf(state) }
    LaunchedEffect(state) {
        if (state == IrisProgressState.COMPLETED && prevState != IrisProgressState.COMPLETED) {
            popScale.snapTo(0.80f)
            popScale.animateTo(1f, motion.press)
        }
        prevState = state
    }

    val ringModifier = if (state == IrisProgressState.IN_PROGRESS) {
        Modifier.border(
            width = 1.dp,
            color = resolvedInProgressRing.copy(alpha = if (colors.isDark) 0.65f else 0.45f),
            shape = shape,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val s = popScale.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(bg)
            .then(ringModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (state == IrisProgressState.COMPLETED) {
            IrisIcon(
                imageVector = IrisIcons.Check,
                contentDescription = "Completed",
                tint = Color.White,
                size = 19.dp,
            )
        } else {
            IrisText(
                text = label,
                style = IrisTheme.typography.label.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Compact tabular-numeral progress pill (`0/3`, `1/3`, `3/3 ✓`, or tappable `3/8 done`).
 * Adapts container and ink across [IrisProgressState] with Light, Dark, and AMOLED parity.
 */
@Composable
fun IrisProgressCounterPill(
    text: String,
    state: IrisProgressState,
    modifier: Modifier = Modifier,
    showChevron: Boolean = false,
    completedColor: Color = if (IrisTheme.colors.isDark) IrisEmeraldDark else IrisEmeraldLight,
    onClick: (() -> Unit)? = null,
) {
    val colors = IrisTheme.colors
    val motion = IrisTheme.motion
    val haptics = LocalColorOSHaptics.current
    val pillShape = IrisTheme.shapes.pill
    val targetBg = when (state) {
        IrisProgressState.COMPLETED -> completedColor.copy(alpha = if (colors.isDark) 0.20f else 0.12f)
        IrisProgressState.IN_PROGRESS -> colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.13f)
        IrisProgressState.NOT_STARTED -> if (onClick != null) colors.field else Color.Transparent
    }
    val targetFg = when (state) {
        IrisProgressState.COMPLETED -> completedColor
        IrisProgressState.IN_PROGRESS -> colors.accentText
        IrisProgressState.NOT_STARTED -> colors.contentSecondary
    }
    val bg by animateColorAsState(targetValue = targetBg, animationSpec = motion.fade(), label = "counterBg")
    val fg by animateColorAsState(targetValue = targetFg, animationSpec = motion.fade(), label = "counterFg")
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .touchMotion(
                shape = pillShape,
                dragAxes = TouchDragAxes.None,
                claimAxes = TouchDragAxes.None,
                highlightAlpha = 0f,
            )
            .clip(pillShape)
            .background(bg)
            .buttonRim(pillShape, strength = if (state == IrisProgressState.IN_PROGRESS) 0.24f else 0.14f)
            .touchGlow(strength = 0.10f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.perform(IrisHaptic.Selection)
                    onClick()
                },
            )
            .padding(
                start = 11.dp,
                end = if (showChevron) 8.dp else 11.dp,
                top = 6.dp,
                bottom = 6.dp,
            )
    } else {
        val horizontalPad = if (state == IrisProgressState.NOT_STARTED) 0.dp else 8.dp
        val verticalPad = if (state == IrisProgressState.NOT_STARTED) 0.dp else 3.dp
        Modifier
            .clip(pillShape)
            .background(bg)
            .padding(horizontal = horizontalPad, vertical = verticalPad)
    }

    Row(
        modifier = modifier.then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (state == IrisProgressState.IN_PROGRESS && onClick != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
        }
        IrisRollingText(
            text = text,
            style = IrisTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
        )
        if (showChevron) {
            IrisIcon(
                imageVector = IrisIcons.ChevronRight,
                contentDescription = null,
                tint = fg,
                size = 15.dp,
            )
        }
    }
}

/**
 * Dismissible frosted-glass Iris floating action pill ("Next remaining: <Target> →")
 * designed to dock above the bottom bar/rest control without obscuring content.
 */
@Composable
fun IrisFloatingNextPill(
    prefix: String,
    targetLabel: String,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IrisTheme.colors
    val haptics = LocalColorOSHaptics.current
    val pillShape = IrisTheme.shapes.pill
    val primaryInteraction = remember { MutableInteractionSource() }
    val dismissInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .height(44.dp)
            .glass(pillShape, GlassDefaults.bottomBar())
            .clip(pillShape)
            .buttonRim(pillShape, strength = 0.26f)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .touchMotion(
                    shape = pillShape,
                    dragAxes = TouchDragAxes.None,
                    claimAxes = TouchDragAxes.None,
                    highlightAlpha = 0f,
                )
                .clickable(
                    interactionSource = primaryInteraction,
                    indication = null,
                    onClick = {
                        haptics.perform(IrisHaptic.Selection)
                        onClick()
                    },
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
            IrisText(
                text = "$prefix $targetLabel",
                style = IrisTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            IrisIcon(
                imageVector = IrisIcons.ChevronRight,
                contentDescription = "Jump to $targetLabel",
                tint = colors.accentText,
                size = 16.dp,
            )
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(colors.content.copy(alpha = if (colors.isDark) 0.10f else 0.06f))
                .clickable(
                    interactionSource = dismissInteraction,
                    indication = null,
                    onClick = {
                        haptics.perform(IrisHaptic.Tap)
                        onDismiss()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            IrisIcon(
                imageVector = IrisIcons.Close,
                contentDescription = "Dismiss",
                tint = colors.contentSecondary,
                size = 14.dp,
            )
        }
    }
}


/**
 * Compact, crisp metadata tag pill (`Machine`, `Quads`, `Unilateral`, `BW`)
 * styled strictly with Iris semantic tokens across Light, Dark, and AMOLED Pure Black.
 */
@Composable
fun IrisTagPill(
    text: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    val colors = IrisTheme.colors
    val shape = RoundedCornerShape(8.dp)
    val bg = if (emphasized) {
        colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
    } else {
        colors.surfaceVariant.copy(alpha = if (colors.isDark) 0.72f else 0.65f)
    }
    val fg = if (emphasized) colors.accentText else colors.contentSecondary

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        IrisText(
            text = text,
            style = IrisTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
