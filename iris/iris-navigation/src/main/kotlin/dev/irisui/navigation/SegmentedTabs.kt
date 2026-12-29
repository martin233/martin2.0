package dev.irisui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.touchMotion
import kotlinx.coroutines.launch

private fun edgeSpring(response: Float) = spring<Float>(
    dampingRatio = 0.85f,
    stiffness = (2.0 * Math.PI / response).let { (it * it).toFloat() },
)

/** The edge of the thumb that leads the move is a little quicker than the one that trails (measured on the Battery page). */
private val LeadingEdge = edgeSpring(0.405f)
private val TrailingEdge = edgeSpring(0.47f)

/**
 * Native ColorOS 17 segmented control:
 * - Light mode: soft recessed track with an elevated crisp white active pill (`colors.surface`) and subtle shadow/rim.
 * - Dark / AMOLED mode: recessed dark track (`colors.field`) with a clearly separated elevated dark surface
 *   (`colors.surfaceElevated`) and subtle specular top rim.
 * - Two-spring elastic thumb stretch (`LeadingEdge` / `TrailingEdge`) + horizontal drag switching.
 */
@Composable
fun IrisSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = if (IrisTheme.colors.isDark) {
        IrisTheme.colors.field
    } else {
        Color.Black.copy(alpha = 0.06f)
    },
    thumbColor: Color = if (IrisTheme.colors.isDark) {
        IrisTheme.colors.surfaceElevated
    } else {
        IrisTheme.colors.surface
    },
    selectedContentColor: Color = IrisTheme.colors.content,
    unselectedContentColor: Color = IrisTheme.colors.contentSecondary,
) {
    val isDark = IrisTheme.colors.isDark
    val shape = IrisTheme.shapes.pill
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnChange by rememberUpdatedState(onSelectedChange)
    val safeCount = options.size.coerceAtLeast(1)
    val clampedIndex = selectedIndex.coerceIn(0, safeCount - 1)
    val left = remember { Animatable(clampedIndex.toFloat()) }
    val right = remember { Animatable(clampedIndex + 1f) }
    LaunchedEffect(clampedIndex, safeCount) {
        val towardsEnd = clampedIndex + 1f > right.targetValue
        launch { left.animateTo(clampedIndex.toFloat(), if (towardsEnd) TrailingEdge else LeadingEdge) }
        launch { right.animateTo(clampedIndex + 1f, if (towardsEnd) LeadingEdge else TrailingEdge) }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            // The whole control shrinks while held; the thumb itself still follows the finger across the segments.
            .touchMotion(shape = shape, yieldToConsumers = false, highlightAlpha = 0f)
            .clip(shape)
            .drawWithCache {
                val inset = 3.5.dp.toPx()
                val trackRadius = CornerRadius(size.height / 2f)
                val thumbHeight = (size.height - 2f * inset).coerceAtLeast(1f)
                val thumbRadius = CornerRadius(thumbHeight / 2f)
                val segment = (size.width - 2f * inset) / safeCount
                val trackStroke = Stroke(width = 0.6.dp.toPx())
                val thumbStroke = Stroke(width = 0.75.dp.toPx())
                val trackBorderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f)
                val thumbRimBrush = if (isDark) {
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.16f),
                        0.6f to Color.White.copy(alpha = 0.04f),
                        1.0f to Color.Transparent,
                        startY = inset,
                        endY = inset + thumbHeight,
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.03f),
                        1.0f to Color.Black.copy(alpha = 0.08f),
                        startY = inset,
                        endY = inset + thumbHeight,
                    )
                }
                val lightShadowOffset = 1.dp.toPx()
                val lightShadowSpread = 0.75.dp.toPx()
                val lightShadowColor = Color.Black.copy(alpha = 0.06f)

                onDrawBehind {
                    drawRoundRect(trackColor, cornerRadius = trackRadius)
                    drawRoundRect(trackBorderColor, cornerRadius = trackRadius, style = trackStroke)

                    val x0 = inset + left.value * segment
                    val x1 = (inset + right.value * segment).coerceAtLeast(x0 + 1f)
                    val thumbWidth = x1 - x0

                    if (!isDark) {
                        // Subtle elevation shadow beneath the crisp white active pill in Light mode
                        drawRoundRect(
                            color = lightShadowColor,
                            topLeft = Offset(x0 - lightShadowSpread, inset + lightShadowOffset),
                            size = Size(thumbWidth + 2f * lightShadowSpread, thumbHeight),
                            cornerRadius = thumbRadius,
                        )
                    }
                    drawRoundRect(
                        color = thumbColor,
                        topLeft = Offset(x0, inset),
                        size = Size(thumbWidth, thumbHeight),
                        cornerRadius = thumbRadius,
                    )
                    drawRoundRect(
                        brush = thumbRimBrush,
                        topLeft = Offset(x0, inset),
                        size = Size(thumbWidth, thumbHeight),
                        cornerRadius = thumbRadius,
                        style = thumbStroke,
                    )
                }
            }
            .pointerInput(safeCount) {
                awaitEachGesture {
                    fun indexAt(x: Float) =
                        (x / (size.width.toFloat() / safeCount)).toInt().coerceIn(0, safeCount - 1)

                    fun commit(index: Int) {
                        if (index != currentSelected) {
                            currentOnChange(index)
                        }
                    }

                    val down = awaitFirstDown(requireUnconsumed = false)
                    commit(indexAt(down.position.x))
                    drag(down.id) { change ->
                        commit(indexAt(change.position.x))
                        change.consume()
                    }
                }
            },
    ) {
        val baseLabelStyle = IrisTheme.typography.label.copy(
            fontSize = if (options.size >= 3) 12.sp else 14.sp,
            lineHeight = 16.sp,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == clampedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IrisText(
                        label,
                        style = baseLabelStyle.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) selectedContentColor else unselectedContentColor,
                        textAlign = TextAlign.Center,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
