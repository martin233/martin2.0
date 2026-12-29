package com.martin.fitness.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.martin.fitness.R
import com.martin.fitness.domain.SupplementTopBarDot
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.buttonRim
import dev.irisui.effects.glass
import dev.irisui.effects.irisClickable
import dev.irisui.effects.rememberTouchMotionState
import dev.irisui.effects.touchGlow
import dev.irisui.effects.touchMotion
import dev.irisui.inputs.IrisCheckbox
import dev.irisui.inputs.IrisProgressBar
import dev.irisui.inputs.IrisSwitch
import dev.irisui.navigation.IrisSegmentedTabs
import dev.irisui.popups.IrisBottomSheet
import dev.irisui.popups.IrisDialog

/**
 * Unified press feedback modifier:
 * - COLOR_OS_FLUID: native Iris `touchMotion` (+ optional `touchGlow`, `zIndex` lift & micro-haptics)
 * - MATERIAL_YOU / STEALTH_GYM: standard Compose `clickable`
 */
fun Modifier.adaptivePress(
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    withGlow: Boolean = false,
    motionMode: ColorOsMotionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
    haptic: IrisHaptic? = IrisHaptic.Tap,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val style = LocalAppStyle.current
    if (style.isColorOsFluid) {
        val motionState = rememberTouchMotionState()
        val (dragAxes, claimAxes, cancelOnLeave) = when (motionMode) {
            ColorOsMotionMode.NONE -> Triple(TouchDragAxes.None, TouchDragAxes.None, true)
            ColorOsMotionMode.FLOATING_2D -> Triple(TouchDragAxes.Both, TouchDragAxes.Both, false)
            ColorOsMotionMode.VERTICAL_LIST_SAFE -> Triple(TouchDragAxes.Horizontal, TouchDragAxes.None, true)
            ColorOsMotionMode.HORIZONTAL_ROW_SAFE -> Triple(TouchDragAxes.None, TouchDragAxes.None, true)
        }
        val motion = this
            .zIndex(if (motionState.highlight > 0.01f) 1f else 0f)
            .touchMotion(
                enabled = enabled,
                shape = shape,
                dragAxes = dragAxes,
                claimAxes = claimAxes,
                cancelOnLeave = cancelOnLeave,
                highlightAlpha = if (withGlow) 0.06f else 0.12f,
                yieldToConsumers = motionMode != ColorOsMotionMode.FLOATING_2D,
                state = motionState
            )
            .then(
                if (withGlow) Modifier.touchGlow(strength = 0.14f, radius = 90.dp)
                else Modifier
            )
        if (onClick != null) {
            motion.irisClickable(onClick = onClick, enabled = enabled, haptic = haptic)
        } else {
            motion
        }
    } else {
        if (onClick != null) {
            this.clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
        } else {
            this
        }
    }
}

@Composable
fun AdaptiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    if (LocalAppStyle.current.isColorOsFluid) {
        IrisSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    } else {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    }
}

@Composable
fun AdaptiveCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    if (LocalAppStyle.current.isColorOsFluid) {
        IrisCheckbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    } else {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    }
}

/**
 * Tactile 44.dp borderless Iris squircle set-completion button matching `CompactNumberPillField`
 * height and corner radius, using native Iris `buttonRim` + `touchGlow`, high-contrast
 * `contentSecondary` unchecked tint across Light/Dark/AMOLED, and emerald check-off transition.
 */
@Composable
fun IrisSetCheckButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current
    if (!style.isColorOsFluid) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier
        )
        return
    }

    val colors = IrisTheme.colors
    val shape = IrisTheme.shapes.small
    val bg by animateColorAsState(
        targetValue = if (checked) semantics.optimalGreen else colors.field,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "setCheckBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (checked) Color.White else colors.contentSecondary,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "setCheckTint"
    )

    Box(
        modifier = modifier
            .size(44.dp)
            .touchMotion(
                shape = shape,
                dragAxes = TouchDragAxes.None,
                claimAxes = TouchDragAxes.None,
                highlightAlpha = 0f
            )
            .clip(shape)
            .background(bg)
            .buttonRim(
                shape = shape,
                strength = when {
                    checked -> 0.28f
                    colors.isDark -> 0.14f
                    else -> 0.10f
                }
            )
            .touchGlow(strength = 0.20f, radius = 64.dp)
            .irisClickable(
                onClick = { onCheckedChange(!checked) },
                haptic = IrisHaptic.Selection
            ),
        contentAlignment = Alignment.Center
    ) {
        IrisIcon(
            imageVector = Icons.Rounded.Check,
            contentDescription = if (checked) "Set completed" else "Mark set complete",
            tint = iconTint,
            size = 20.dp
        )
    }
}

@Composable
fun AdaptiveProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = if (LocalAppStyle.current.isColorOsFluid) {
        IrisTheme.colors.trackEmpty
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
) {
    val clamped = progress.coerceIn(0f, 1f)
    if (LocalAppStyle.current.isColorOsFluid) {
        IrisProgressBar(
            progress = clamped,
            modifier = modifier,
            color = color,
            trackColor = trackColor
        )
    } else {
        LinearProgressIndicator(
            progress = { clamped },
            color = color,
            trackColor = trackColor,
            modifier = modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun AdaptiveSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (LocalAppStyle.current.isColorOsFluid) {
        IrisSegmentedTabs(
            options = options,
            selectedIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
            onSelectedChange = onSelectedChange,
            modifier = modifier.fillMaxWidth()
        )
    } else {
        SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = { onSelectedChange(index) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showHandle: Boolean = true,
    fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    if (LocalAppStyle.current.isColorOsFluid) {
        val sheetInk = IrisTheme.colors.content
        // Do NOT attach colorOsContour to IrisBottomSheet's outer modifier: IrisBottomSheet applies
        // statusBarsPadding() + 24.dp top padding + translationY AFTER modifier, so an outer contour
        // floats above the drag handle. IrisBottomSheet already renders ColorOS's native glass rim
        // directly on the inner animated sheet surface.
        IrisBottomSheet(
            visible = visible,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            fullHeight = fullHeight,
            showHandle = showHandle
        ) {
            CompositionLocalProvider(LocalContentColor provides sheetInk) {
                content()
            }
        }
    } else if (visible) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetInk = MaterialTheme.colorScheme.onSurface
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = sheetInk
        ) {
            CompositionLocalProvider(LocalContentColor provides sheetInk) {
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    content = content
                )
            }
        }
    }
}

@Composable
fun AdaptiveDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    dismissText: String? = "Cancel",
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    if (LocalAppStyle.current.isColorOsFluid) {
        IrisDialog(
            visible = visible,
            onDismissRequest = onDismissRequest,
            title = title,
            confirmText = confirmText,
            onConfirm = onConfirm,
            modifier = modifier,
            message = message,
            dismissText = dismissText,
            destructive = destructive,
            confirmEnabled = confirmEnabled,
            content = content
        )
    } else if (visible) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(title) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (message != null) {
                        Text(message)
                    }
                    content?.invoke(this)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirm,
                    enabled = confirmEnabled
                ) {
                    Text(
                        text = confirmText,
                        color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = dismissText?.let { label ->
                {
                    TextButton(onClick = onDismissRequest) {
                        Text(label)
                    }
                }
            }
        )
    }
}

/**
 * Compact borderless pill numeric input (`kg / Reps / RIR`) for fast one-handed gym logging.
 * Uses IrisTheme tokens when COLOR_OS_FLUID is active.
 */
@Composable
fun CompactNumberPillField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val isIris = LocalAppStyle.current.isColorOsFluid
    val isDark = LocalIsDarkTheme.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = if (isIris) IrisTheme.shapes.small else RoundedCornerShape(14.dp)
    val fill = if (isIris) IrisTheme.colors.field else if (isDark) Color(0xFF252830) else Color(0xFFF2F2F4)
    val focusRing = if (isIris) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val textColor = if (isIris) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val hintColor = if (isIris) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val showRing = isFocused || highlighted

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(fill)
            .then(
                if (isIris) {
                    Modifier.colorOsContour(
                        shape = shape,
                        style = ColorOsContourStyle.RECESSED_PILL,
                        isDark = isDark,
                        accentFocusColor = focusRing,
                        focused = showRing
                    )
                } else if (showRing) {
                    Modifier.border(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = focusRing.copy(alpha = if (isFocused) 0.85f else 0.45f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            cursorBrush = SolidColor(focusRing),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                color = textColor,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum"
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
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = hintColor,
                            textAlign = TextAlign.Center,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

/**
 * Borderless soft-filled rounded pill input with a compact label above it,
 * matching `CompactNumberPillField` on `TodayScreen` for cohesive Iris / dark-mode styling.
 */
@Composable
fun LabeledPillField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textAlign: TextAlign = TextAlign.Center
) {
    val isIris = LocalAppStyle.current.isColorOsFluid
    val isDark = LocalIsDarkTheme.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = if (isIris) IrisTheme.shapes.small else RoundedCornerShape(14.dp)
    val fill = if (isIris) IrisTheme.colors.field else if (isDark) Color(0xFF252830) else Color(0xFFF2F2F4)
    val focusRing = if (isIris) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface
    val labelColor = if (isIris) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    val hintColor = if (isIris) IrisTheme.colors.contentTertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            softWrap = false,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 2.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(shape)
                .background(fill)
                .then(
                    if (isIris) {
                        Modifier.colorOsContour(
                            shape = shape,
                            style = ColorOsContourStyle.RECESSED_PILL,
                            isDark = isDark,
                            accentFocusColor = focusRing,
                            focused = isFocused
                        )
                    } else if (isFocused) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = focusRing.copy(alpha = 0.85f),
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 8.dp),
            contentAlignment = if (textAlign == TextAlign.Center) Alignment.Center else Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = keyboardOptions,
                cursorBrush = SolidColor(focusRing),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    color = textColor,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = textAlign,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state -> isFocused = state.isFocused },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (textAlign == TextAlign.Center) Alignment.Center else Alignment.CenterStart
                    ) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = hintColor,
                                textAlign = textAlign,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

/**
 * Unified ColorOS 17 circular glass week-picker button for all 4 tabs' top bar.
 */
@Composable
fun IrisGlassWeekButton(
    activeWeek: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val shape = IrisTheme.shapes.pill
    Box(
        modifier = modifier
            .size(size)
            .touchMotion(shape = shape, highlightAlpha = 0f)
            .glass(shape, GlassDefaults.toolbarButton())
            .clip(shape)
            .touchGlow(strength = 0.135f, radius = 140.dp)
            .irisClickable(onClick = onClick, haptic = null),
        contentAlignment = Alignment.Center
    ) {
        IrisText(
            text = "W$activeWeek",
            style = IrisTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
            color = IrisTheme.colors.content
        )
    }
}

/**
 * Unified ColorOS 17 circular glass Supplements capsule button with a subtle ambient status dot
 * (Blue when supplements are due today, Amber when low stock or overdue, hidden when complete).
 */
@Composable
fun IrisGlassSupplementsButton(
    dotState: SupplementTopBarDot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val shape = IrisTheme.shapes.pill
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .touchMotion(shape = shape, highlightAlpha = 0f)
                .glass(shape, GlassDefaults.toolbarButton())
                .clip(shape)
                .touchGlow(strength = 0.135f, radius = 140.dp)
                .irisClickable(onClick = onClick, haptic = IrisHaptic.Tap),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_pill),
                contentDescription = "Supplements",
                tint = IrisTheme.colors.content,
                modifier = Modifier.size(19.dp)
            )
        }
        if (dotState != SupplementTopBarDot.NONE) {
            val dotColor = if (dotState == SupplementTopBarDot.AMBER_ALERT) {
                Color(0xFFFFB800)
            } else {
                Color(0xFF0A84FF)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

/**
 * Unified ColorOS 17 circular glass Add (`+`) button for `SupplementsScreen` top bar.
 */
@Composable
fun IrisGlassAddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IrisIconButton(
        icon = Icons.Rounded.Add,
        onClick = onClick,
        modifier = modifier,
        contentDescription = "Add supplement",
        style = IconButtonStyle.Glass
    )
}

/**
 * Unified ColorOS 17 circular glass Settings button for all 4 tabs' top bar.
 */
@Composable
fun IrisGlassSettingsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IrisIconButton(
        icon = Icons.Outlined.Settings,
        onClick = onClick,
        modifier = modifier,
        contentDescription = "Settings",
        style = IconButtonStyle.Glass
    )
}
