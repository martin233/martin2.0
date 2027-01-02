package com.martin.fitness.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.martin.fitness.R
import com.martin.fitness.domain.SupplementTopBarDot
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
 * Native ColorOS 17 / Iris press feedback modifier (`touchMotion` + optional `touchGlow`,
 * `zIndex` lift, and micro-haptics).
 */
fun Modifier.adaptivePress(
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    withGlow: Boolean = false,
    motionMode: ColorOsMotionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
    haptic: IrisHaptic? = IrisHaptic.Tap,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val motionState = rememberTouchMotionState()
    val (dragAxes, claimAxes, cancelOnLeave) = when (motionMode) {
        ColorOsMotionMode.NONE -> Triple(TouchDragAxes.None, TouchDragAxes.None, true)
        ColorOsMotionMode.FLOATING_2D -> Triple(TouchDragAxes.Both, TouchDragAxes.Both, false)
        ColorOsMotionMode.VERTICAL_LIST_SAFE -> Triple(TouchDragAxes.Horizontal, TouchDragAxes.None, true)
        ColorOsMotionMode.HORIZONTAL_ROW_SAFE -> Triple(TouchDragAxes.None, TouchDragAxes.None, true)
    }
    val isLifted by remember(motionState) {
        derivedStateOf { motionState.highlight > 0.01f }
    }
    val motion = this
        .zIndex(if (isLifted) 1f else 0f)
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
}

@Composable
fun AdaptiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IrisSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled
    )
}

@Composable
fun AdaptiveCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IrisCheckbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled
    )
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
    modifier: Modifier = Modifier,
    emphasizedActive: Boolean = false,
    buttonSize: Dp = 44.dp,
    shape: Shape = IrisTheme.shapes.small
) {
    val semantics = LocalSemanticColors.current
    val colors = IrisTheme.colors
    val isDark = colors.isDark
    val activeBlueFill = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF1A8CFF).copy(alpha = if (isDark) 0.36f else 0.24f),
                Color(0xFF1478E8).copy(alpha = if (isDark) 0.22f else 0.16f)
            )
        )
    }
    val bg by animateColorAsState(
        targetValue = when {
            checked -> semantics.optimalGreen
            emphasizedActive -> Color.Transparent
            else -> colors.field
        },
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "setCheckBg"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            checked -> Color.White
            emphasizedActive -> if (isDark) Color.White else Color(0xFF0A6AD8)
            else -> colors.contentSecondary
        },
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "setCheckTint"
    )

    val motion = IrisTheme.motion
    val checkPopScale = remember { Animatable(1f) }
    var prevChecked by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked && !prevChecked) {
            checkPopScale.snapTo(0.76f)
            checkPopScale.animateTo(1f, motion.press)
        }
        prevChecked = checked
    }

    Box(
        modifier = modifier
            .size(buttonSize)
            .touchMotion(
                shape = shape,
                dragAxes = TouchDragAxes.None,
                claimAxes = TouchDragAxes.None,
                highlightAlpha = 0f
            )
            .clip(shape)
            .then(
                if (emphasizedActive && !checked) {
                    Modifier.background(activeBlueFill)
                } else {
                    Modifier.background(bg)
                }
            )
            .then(
                if (emphasizedActive && !checked) {
                    Modifier.irisTopLitRim(
                        shape = shape,
                        isDark = isDark,
                        strokeWidth = 1.dp,
                        topColor = Color(0xFF3DA7FF).copy(alpha = if (isDark) 0.72f else 0.60f),
                        bottomColor = Color(0xFF1A8CFF).copy(alpha = if (isDark) 0.30f else 0.24f)
                    )
                } else {
                    Modifier.buttonRim(
                        shape = shape,
                        strength = when {
                            checked -> 0.28f
                            isDark -> 0.14f
                            else -> 0.10f
                        }
                    )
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
            size = 20.dp,
            modifier = Modifier.graphicsLayer {
                val s = checkPopScale.value
                scaleX = s
                scaleY = s
            }
        )
    }
}

@Composable
fun AdaptiveProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = IrisTheme.colors.trackEmpty
) {
    IrisProgressBar(
        progress = progress.coerceIn(0f, 1f),
        modifier = modifier,
        color = color,
        trackColor = trackColor
    )
}

@Composable
fun AdaptiveSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    IrisSegmentedTabs(
        options = options,
        selectedIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
        onSelectedChange = onSelectedChange,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun AdaptiveBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showHandle: Boolean = true,
    fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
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
}

/**
 * Compact borderless pill numeric input (`kg / Reps / RIR`) for fast one-handed gym logging.
 */
@Composable
fun CompactNumberPillField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    inlineSuffix: String? = null,
    horizontalPadding: Dp = 8.dp,
    placeholderFontSize: TextUnit = 16.sp,
    shape: Shape = IrisTheme.shapes.small,
    fieldHeight: Dp = 44.dp,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val isDark = LocalIsDarkTheme.current
    var isFocused by remember { mutableStateOf(false) }
    val focusRing = IrisTheme.colors.accent
    val textColor = IrisTheme.colors.content.copy(alpha = 0.95f)
    val hintColor = IrisTheme.colors.content.copy(alpha = 0.42f)
    val showRing = isFocused || highlighted
    // Light Mode fix: elevated bright white fill on focused fields so they read as active rather than recessed
    val fill = if (!isDark && showRing) Color.White else IrisTheme.colors.field
    val focusGlowWash = remember(focusRing, isDark) {
        Brush.verticalGradient(
            listOf(
                focusRing.copy(alpha = if (isDark) 0.18f else 0.08f),
                focusRing.copy(alpha = if (isDark) 0.07f else 0.03f)
            )
        )
    }
    val showInlineSuffix = !inlineSuffix.isNullOrEmpty() && showRing && value.isNotEmpty()
    val effectiveTextSize = if (showInlineSuffix && value.length >= 4) 15.sp else 17.sp
    val effectiveHorizontalPadding = if (showInlineSuffix) horizontalPadding.coerceAtMost(3.dp) else horizontalPadding
    val visualTransformation = remember(inlineSuffix, showRing, hintColor) {
        if (!inlineSuffix.isNullOrEmpty() && showRing) {
            InlineUnitSuffixTransformation(
                suffix = "\u2009$inlineSuffix",
                suffixColor = hintColor.copy(alpha = 0.72f)
            )
        } else {
            VisualTransformation.None
        }
    }

    Box(
        modifier = modifier
            .height(fieldHeight)
            .clip(shape)
            .background(fill)
            .then(
                if (showRing) Modifier.background(focusGlowWash) else Modifier
            )
            .colorOsContour(
                shape = shape,
                style = ColorOsContourStyle.RECESSED_PILL,
                isDark = isDark,
                accentFocusColor = focusRing,
                focused = showRing
            )
            .padding(horizontal = effectiveHorizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            cursorBrush = SolidColor(focusRing),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = effectiveTextSize,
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
                                fontSize = placeholderFontSize,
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
 * Pure decorative trailing unit suffix (e.g. `" kg"`) that leaves the underlying numeric text
 * state, cursor movement, backspace, and decimal parsing 100% untouched.
 */
private class InlineUnitSuffixTransformation(
    private val suffix: String,
    private val suffixColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val transformed = buildAnnotatedString {
            append(text)
            pushStyle(
                SpanStyle(
                    color = suffixColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            append(suffix)
            pop()
        }
        val originalLength = text.length
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset.coerceIn(0, originalLength)

            override fun transformedToOriginal(offset: Int): Int =
                offset.coerceIn(0, originalLength)
        }
        return TransformedText(transformed, offsetMapping)
    }
}

/**
 * Borderless soft-filled rounded pill input with a compact label above it,
 * matching `CompactNumberPillField` on `TodayScreen`.
 */
@Composable
fun LabeledPillField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onFocusChange: (Boolean) -> Unit = {},
    textAlign: TextAlign = TextAlign.Center
) {
    val isDark = LocalIsDarkTheme.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = IrisTheme.shapes.small
    val fill = IrisTheme.colors.field
    val focusRing = IrisTheme.colors.accent
    val textColor = IrisTheme.colors.content
    val labelColor = IrisTheme.colors.contentSecondary
    val hintColor = IrisTheme.colors.contentTertiary

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                .colorOsContour(
                    shape = shape,
                    style = ColorOsContourStyle.RECESSED_PILL,
                    isDark = isDark,
                    accentFocusColor = focusRing,
                    focused = isFocused
                )
                .padding(horizontal = 8.dp),
            contentAlignment = if (textAlign == TextAlign.Center) Alignment.Center else Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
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
                    .onFocusChanged { state ->
                        if (isFocused != state.isFocused) {
                            isFocused = state.isFocused
                            onFocusChange(state.isFocused)
                        }
                    },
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
 * Preserves real ColorOS 17 backdrop blur via [glass] in both Light and Dark modes,
 * adding crisp double-rim specular edge physics in Light mode.
 */
@Composable
fun IrisGlassWeekButton(
    activeWeek: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val isDark = IrisTheme.colors.isDark
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .touchMotion(shape = shape, highlightAlpha = 0f)
            .glass(shape, GlassDefaults.toolbarButton())
            .clip(shape)
            .then(if (isDark) Modifier else Modifier.irisDoubleGlassRim(shape, isDark = false))
            .touchGlow(strength = 0.135f, radius = 140.dp)
            .irisClickable(onClick = onClick, haptic = IrisHaptic.Tap),
        contentAlignment = Alignment.Center
    ) {
        IrisText(
            text = "W$activeWeek",
            style = IrisTheme.typography.label.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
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
    val isDark = IrisTheme.colors.isDark
    val shape = CircleShape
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
                .then(if (isDark) Modifier else Modifier.irisDoubleGlassRim(shape, isDark = false))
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
