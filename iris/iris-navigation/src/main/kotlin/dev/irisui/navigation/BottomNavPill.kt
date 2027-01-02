package dev.irisui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.Backdrop
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalBackdrop
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.glass
import dev.irisui.effects.touchGlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.tanh

/** One tab of [IrisBottomNavPill]. */
@Immutable
class NavItem(
    val label: String,
    val icon: ImageVector,
    /** Icon shown while selected (ColorOS fills the icon of the active tab). */
    val selectedIcon: ImageVector = icon,
)

/**
 * Pure gesture, overscroll, and liquid-stretch math for [IrisBottomNavPill].
 */
internal object BottomNavPillMath {
    const val MAX_STRETCH_X = 0.06f
    const val MAX_SQUASH_Y = 0.04f
    const val OVERDRAG_RESISTANCE = 0.16f
    const val MAX_VELOCITY_PX_PER_SEC = 2400f

    /** Maps a pointer X coordinate inside the pill to a clamped tab index. */
    fun indexAt(
        pointerX: Float,
        insetPx: Float,
        pillWidthPx: Float,
        itemCount: Int,
    ): Int {
        if (itemCount <= 1) return 0
        val trackWidth = (pillWidthPx - 2f * insetPx).coerceAtLeast(1f)
        val tabWidth = trackWidth / itemCount
        return ((pointerX - insetPx) / tabWidth).toInt().coerceIn(0, itemCount - 1)
    }

    /**
     * Soft-capped rubber-band overdrag past the left (`< 0f`) or right (`> maxOffsetPx`) edge.
     * Uses `tanh` so resistance starts at [resistance] and asymptotically approaches `±maxCapPx`.
     */
    fun rubberBandOverdrag(
        rawOffsetPx: Float,
        maxOffsetPx: Float,
        maxCapPx: Float,
        resistance: Float = OVERDRAG_RESISTANCE,
    ): Float {
        if (maxCapPx <= 0f) return 0f
        val excess = when {
            rawOffsetPx < 0f -> rawOffsetPx
            rawOffsetPx > maxOffsetPx -> rawOffsetPx - maxOffsetPx
            else -> return 0f
        }
        val scaled = abs(excess) * resistance
        return sign(excess) * maxCapPx * tanh((scaled / maxCapPx).toDouble()).toFloat()
    }

    /**
     * Computes velocity-based horizontal stretch in `[0f, MAX_STRETCH_X]`.
     * Pair with `scaleX = lensScale * (1f + stretch)` and `scaleY = lensScale * (1f - stretch * (MAX_SQUASH_Y / MAX_STRETCH_X))`.
     */
    fun velocityStretch(velocityPxPerSec: Float): Float {
        val speed = abs(velocityPxPerSec)
        if (speed <= 60f) return 0f
        val normalized = ((speed - 60f) / (MAX_VELOCITY_PX_PER_SEC - 60f)).coerceIn(0f, 1f)
        return normalized * MAX_STRETCH_X
    }

    /** Smoothly catches the lens up to the thumb when starting a scrub on an unselected tab. */
    fun catchUpStep(currentOffsetPx: Float, targetOffsetPx: Float, factor: Float = 0.32f): Float {
        val delta = targetOffsetPx - currentOffsetPx
        return if (abs(delta) <= 2.5f) targetOffsetPx else currentOffsetPx + delta * factor
    }
}

/**
 * The floating Liquid Glass pill at the bottom of ColorOS 17 apps.
 *
 * Supports both crisp taps and continuous horizontal thumb scrubbing across tabs:
 * - Instant touch-down lens scale (`1.0f -> 1.07f`) and specular rim highlight boost.
 * - Continuous draw-phase glass lens tracking with velocity-based liquid stretch.
 * - Selection haptic tick on every tab boundary crossing.
 * - Soft-capped edge rubber-band overscroll on both the lens and the outer floating dock.
 * - Under-damped elastic snap (`dampingRatio = 0.64f`, `stiffness = 460f`) and single tab commit on release.
 */
@Composable
fun IrisBottomNavPill(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
) {
    if (items.isEmpty()) return

    val colors = IrisTheme.colors
    val haptics = LocalColorOSHaptics.current
    val shape = IrisTheme.shapes.pill
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val currentSelected by rememberUpdatedState(selectedIndex.coerceIn(0, items.lastIndex))
    val currentOnChange by rememberUpdatedState(onSelectedChange)

    val insetDp = 8.dp
    val insetPx = with(density) { insetDp.toPx() }
    val maxOverdragPx = with(density) { 4.dp.toPx() }
    val lensVerticalPadDp = 4.dp

    var pillWidthPx by remember { mutableFloatStateOf(0f) }
    val trackWidthPx = (pillWidthPx - 2f * insetPx).coerceAtLeast(0f)
    val tabWidthPx = if (items.isNotEmpty() && trackWidthPx > 0f) trackWidthPx / items.size else 0f

    // Draw-phase animated physics state (read only inside graphicsLayer / drawWithContent).
    val lensOffsetX = remember { Animatable(0f) }
    val lensScale = remember { Animatable(1f) }
    val rimBoost = remember { Animatable(0f) }
    val velocityStretch = remember { Animatable(0f) }
    val dockOverscrollX = remember { Animatable(0f) }

    // Lightweight gesture coordination state (only changes on discrete transitions, never per drag frame).
    var hasInitializedOffset by remember { mutableStateOf(false) }
    var isGestureActive by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableIntStateOf(-1) }
    var lastGestureCommittedIndex by remember { mutableIntStateOf(-1) }
    var lensSnapJob by remember { mutableStateOf<Job?>(null) }

    val pressSpring = remember { spring<Float>(dampingRatio = 0.72f, stiffness = 700f) }
    val snapSpring = remember { spring<Float>(dampingRatio = 0.64f, stiffness = 460f) }
    val relaxSpring = remember { spring<Float>(dampingRatio = 0.7f, stiffness = 520f) }

    // Sync lens smoothly when selectedIndex changes externally (notifications, Back, Plan day-tap).
    LaunchedEffect(currentSelected, tabWidthPx) {
        if (tabWidthPx <= 0f) return@LaunchedEffect
        val targetX = currentSelected * tabWidthPx
        if (!hasInitializedOffset) {
            lensOffsetX.snapTo(targetX)
            hasInitializedOffset = true
            return@LaunchedEffect
        }
        if (isGestureActive) return@LaunchedEffect
        if (lastGestureCommittedIndex == currentSelected) {
            lastGestureCommittedIndex = -1
            return@LaunchedEffect
        }
        lastGestureCommittedIndex = -1
        lensSnapJob?.cancel()
        lensOffsetX.animateTo(targetX, snapSpring)
    }

    val visualActiveIndex = if (hoveredIndex in items.indices) hoveredIndex else currentSelected

    val lightOuterRimBrush = remember {
        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.08f)))
    }
    val lightInnerRimBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.85f),
            0.55f to Color.White.copy(alpha = 0.45f),
            1.0f to Color.White.copy(alpha = 0.25f)
        )
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(58.dp)
            .onSizeChanged { pillWidthPx = it.width.toFloat() }
            // Draw-phase rubber-band translation & micro-stretch for the outer floating dock.
            .graphicsLayer {
                val overX = dockOverscrollX.value
                translationX = overX
                if (overX != 0f && size.width > 0f) {
                    val microStretch = (abs(overX) / size.width).coerceAtMost(0.015f)
                    scaleX = 1f + microStretch
                    scaleY = 1f - microStretch * 0.5f
                }
            }
            .glass(shape, GlassDefaults.bottomBar(), backdrop)
            .clip(shape)
            .then(
                if (colors.isDark) {
                    Modifier
                } else {
                    Modifier.drawWithCache {
                        val outerOutline = shape.createOutline(size, layoutDirection, this)
                        val outerStroke = Stroke(width = 1.dp.toPx())
                        val insetPx = 1.25.dp.toPx()
                        val innerSize = Size(
                            width = (size.width - insetPx * 2f).coerceAtLeast(1f),
                            height = (size.height - insetPx * 2f).coerceAtLeast(1f)
                        )
                        val innerOutline = shape.createOutline(innerSize, layoutDirection, this)
                        val innerStroke = Stroke(width = 0.8.dp.toPx())
                        onDrawWithContent {
                            drawContent()
                            drawOutline(outline = outerOutline, brush = lightOuterRimBrush, style = outerStroke)
                            translate(left = insetPx, top = insetPx) {
                                drawOutline(outline = innerOutline, brush = lightInnerRimBrush, style = innerStroke)
                            }
                        }
                    }
                }
            )
            .touchGlow(strength = 0.135f, radius = 140.dp)
            .pointerInput(items.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = pillWidthPx.takeIf { it > 0f } ?: size.width.toFloat()
                    val localTrackWidth = (width - 2f * insetPx).coerceAtLeast(1f)
                    val localTabWidth = localTrackWidth / items.size
                    val maxOffset = ((items.size - 1) * localTabWidth).coerceAtLeast(0f)

                    val pointerId = down.id
                    val downX = down.position.x
                    val tappedIndex = BottomNavPillMath.indexAt(downX, insetPx, width, items.size)

                    isGestureActive = true
                    lensSnapJob?.cancel()

                    // Instant touch-down lens lift & specular rim boost.
                    scope.launch { lensScale.animateTo(1.07f, pressSpring) }
                    scope.launch { rimBoost.animateTo(1f, pressSpring) }

                    var didDrag = false
                    var releasedCleanly = false
                    var activeHover = tappedIndex
                    var hasCaughtUp = (tappedIndex == currentSelected)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                            if (!change.pressed) {
                                releasedCleanly = !change.isConsumed
                                break
                            }
                            if (change.isConsumed) {
                                // System gesture (e.g. edge back) claimed the pointer.
                                releasedCleanly = false
                                break
                            }

                            val currentX = change.position.x
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (!didDrag && abs(currentX - downX) > viewConfiguration.touchSlop) {
                                didDrag = true
                                activeHover = BottomNavPillMath.indexAt(currentX, insetPx, width, items.size)
                                hoveredIndex = activeHover
                                if (activeHover != currentSelected) {
                                    haptics.perform(IrisHaptic.Selection)
                                }
                            }

                            if (didDrag) {
                                // Once horizontal scrubbing starts, track X continuously even if thumb drifts vertically.
                                change.consume()

                                val rawLensX = (currentX - insetPx) - (localTabWidth * 0.5f)
                                val clampedLensX = rawLensX.coerceIn(0f, maxOffset)
                                val overdrag = BottomNavPillMath.rubberBandOverdrag(
                                    rawOffsetPx = rawLensX,
                                    maxOffsetPx = maxOffset,
                                    maxCapPx = maxOverdragPx,
                                )
                                val desiredLensX = clampedLensX + overdrag

                                val nextLensX = if (hasCaughtUp) {
                                    desiredLensX
                                } else {
                                    val stepped = BottomNavPillMath.catchUpStep(lensOffsetX.value, desiredLensX)
                                    if (stepped == desiredLensX) hasCaughtUp = true
                                    stepped
                                }

                                val vx = runCatching { velocityTracker.calculateVelocity().x }.getOrDefault(0f)
                                val targetStretch = if (overdrag != 0f) {
                                    0f
                                } else {
                                    BottomNavPillMath.velocityStretch(vx)
                                }

                                scope.launch {
                                    lensOffsetX.snapTo(nextLensX)
                                    dockOverscrollX.snapTo(overdrag)
                                    // Smoothly follow drag velocity without jitter.
                                    val blendedStretch =
                                        velocityStretch.value + (targetStretch - velocityStretch.value) * 0.35f
                                    velocityStretch.snapTo(blendedStretch)
                                }

                                val nextHover = BottomNavPillMath.indexAt(currentX, insetPx, width, items.size)
                                if (nextHover != activeHover) {
                                    activeHover = nextHover
                                    hoveredIndex = nextHover
                                    haptics.perform(IrisHaptic.Selection)
                                }
                            }
                        }
                    } finally {
                        isGestureActive = false
                        val targetIndex = if (releasedCleanly) {
                            if (didDrag) activeHover else tappedIndex
                        } else {
                            currentSelected
                        }
                        hoveredIndex = -1

                        if (releasedCleanly && !didDrag && targetIndex != currentSelected) {
                            haptics.perform(IrisHaptic.Selection)
                        }

                        if (releasedCleanly && targetIndex != currentSelected) {
                            lastGestureCommittedIndex = targetIndex
                        }

                        val snapTargetX = targetIndex * localTabWidth
                        lensSnapJob = scope.launch {
                            lensOffsetX.animateTo(snapTargetX, snapSpring)
                        }
                        scope.launch { lensScale.animateTo(1f, relaxSpring) }
                        scope.launch { rimBoost.animateTo(0f, relaxSpring) }
                        scope.launch { velocityStretch.animateTo(0f, relaxSpring) }
                        scope.launch { dockOverscrollX.animateTo(0f, relaxSpring) }

                        if (releasedCleanly && targetIndex != currentSelected) {
                            currentOnChange(targetIndex)
                        }
                    }
                }
            },
    ) {
        // Active Liquid Glass Lens — drawn strictly in draw/graphicsLayer phase (zero drag recompositions).
        if (tabWidthPx > 0f) {
            val lensWidthDp = with(density) { tabWidthPx.toDp() }
            val isDark = colors.isDark
            val baseFillColor = if (isDark) Color.White else Color.White
            val rimTopColor = colors.rimHighlight
            val rimBottomColor = colors.rimShade

            Box(
                modifier = Modifier
                    .padding(horizontal = insetDp, vertical = lensVerticalPadDp)
                    .fillMaxHeight()
                    .width(lensWidthDp)
                    .graphicsLayer {
                        translationX = lensOffsetX.value
                        val stretch = velocityStretch.value
                        val squash = stretch * (BottomNavPillMath.MAX_SQUASH_Y / BottomNavPillMath.MAX_STRETCH_X)
                        val baseScale = lensScale.value
                        scaleX = baseScale * (1f + stretch)
                        scaleY = baseScale * (1f - squash)
                    }
                    .drawWithContent {
                        val boost = rimBoost.value
                        val radius = size.height * 0.5f
                        val cornerRadius = CornerRadius(radius, radius)

                        // Translucent frosted lens fill (brightens subtly while pressed/scrubbed).
                        val fillAlpha = if (isDark) {
                            0.11f + 0.06f * boost
                        } else {
                            0.62f + 0.16f * boost
                        }
                        drawRoundRect(
                            color = baseFillColor.copy(alpha = fillAlpha),
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = cornerRadius,
                        )

                        // Directional specular glass rim (boosted on touch-down & scrub).
                        val topRimAlpha = (if (isDark) 0.24f else 0.75f) + 0.22f * boost
                        val bottomRimAlpha = (if (isDark) 0.07f else 0.18f) + 0.08f * boost
                        val strokePx = 1.dp.toPx()
                        val halfStroke = strokePx * 0.5f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    rimTopColor.copy(alpha = topRimAlpha.coerceIn(0f, 1f)),
                                    rimBottomColor.copy(alpha = bottomRimAlpha.coerceIn(0f, 1f)),
                                ),
                                startY = 0f,
                                endY = size.height,
                            ),
                            topLeft = Offset(halfStroke, halfStroke),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = CornerRadius(
                                (radius - halfStroke).coerceAtLeast(0f),
                                (radius - halfStroke).coerceAtLeast(0f),
                            ),
                            style = Stroke(width = strokePx),
                        )
                        drawContent()
                    },
            )
        }

        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = insetDp),
        ) {
            items.forEachIndexed { index, item ->
                val isVisuallyActive = index == visualActiveIndex
                val isCommittedSelected = index == currentSelected
                val tint by animateColorAsState(
                    targetValue = if (isVisuallyActive) colors.content else colors.contentVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navTint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = isCommittedSelected
                            contentDescription = item.label
                            onClick(label = item.label) {
                                if (index != currentSelected) {
                                    currentOnChange(index)
                                }
                                true
                            }
                        },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IrisIcon(
                        if (isVisuallyActive) item.selectedIcon else item.icon,
                        contentDescription = null,
                        tint = tint,
                        size = 24.dp,
                    )
                    IrisText(
                        item.label,
                        style = IrisTheme.typography.tabLabel,
                        color = tint,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
