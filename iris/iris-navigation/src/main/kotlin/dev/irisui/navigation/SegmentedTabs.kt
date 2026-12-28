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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
 * Segmented control of the Battery page: a 40 dp track, a neutral 32 dp thumb 4 dp inside it, and labels that keep one
 * color. The two edges of the thumb are springs of their own (damping 0.85, response 0.41 s for the edge in front, 0.47 s
 * for the one behind), so the thumb stretches by about 10 % on the way. The whole control shrinks to 96 % while it is
 * held. A selection change is silent, like on the Battery page (checked with the vibrator log).
 */
@Composable
fun IrisSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = IrisTheme.colors.content.copy(alpha = 0.135f),
    thumbColor: Color = IrisTheme.colors.content.copy(alpha = 0.22f),
    selectedContentColor: Color = IrisTheme.colors.content,
    unselectedContentColor: Color = selectedContentColor,
) {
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
            .touchMotion(shape = shape, yieldToConsumers = false)
            .clip(shape)
            .drawBehind {
                drawRoundRect(trackColor, cornerRadius = CornerRadius(size.height / 2f))
                val inset = 4.dp.toPx()
                val segment = (size.width - 2f * inset) / safeCount
                val x0 = inset + left.value * segment
                val x1 = (inset + right.value * segment).coerceAtLeast(x0 + 1f)
                val thumbHeight = (size.height - 2f * inset).coerceAtLeast(1f)
                drawRoundRect(
                    thumbColor,
                    topLeft = Offset(x0, inset),
                    size = Size(x1 - x0, thumbHeight),
                    cornerRadius = CornerRadius(thumbHeight / 2f),
                )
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
        val labelStyle = IrisTheme.typography.label.copy(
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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IrisText(
                        label,
                        style = labelStyle,
                        color = if (index == clampedIndex) selectedContentColor else unselectedContentColor,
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
