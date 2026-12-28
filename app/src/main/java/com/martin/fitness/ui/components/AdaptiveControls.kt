package com.martin.fitness.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.glass
import dev.irisui.effects.irisClickable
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
 * - COLOR_OS_FLUID: native Iris `touchMotion` (+ optional `touchGlow`)
 * - MATERIAL_YOU / STEALTH_GYM: standard Compose `clickable`
 */
fun Modifier.adaptivePress(
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    withGlow: Boolean = false,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val style = LocalAppStyle.current
    if (style.isColorOsFluid) {
        val motion = this
            .touchMotion(
                enabled = enabled,
                shape = shape,
                dragAxes = TouchDragAxes.None,
                claimAxes = TouchDragAxes.None,
                highlightAlpha = if (withGlow) 0f else 0.12f
            )
            .then(
                if (withGlow) Modifier.touchGlow(strength = 0.14f, radius = 90.dp)
                else Modifier
            )
        if (onClick != null) {
            motion.irisClickable(onClick = onClick, enabled = enabled, haptic = null)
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
        IrisBottomSheet(
            visible = visible,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            fullHeight = fullHeight,
            showHandle = showHandle,
            content = content
        )
    } else if (visible) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                content = content
            )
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
            .height(40.dp)
            .clip(shape)
            .background(fill)
            .then(
                if (showRing) Modifier.border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = focusRing.copy(alpha = if (isFocused) 0.85f else 0.45f),
                    shape = shape
                )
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
                color = textColor,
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
                            color = hintColor,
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
 * Unified ColorOS 17 circular glass palette button for all 4 tabs' top bar.
 */
@Composable
fun IrisGlassPaletteButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IrisIconButton(
        icon = Icons.Outlined.Palette,
        onClick = onClick,
        modifier = modifier,
        contentDescription = "Appearance",
        style = IconButtonStyle.Glass
    )
}
