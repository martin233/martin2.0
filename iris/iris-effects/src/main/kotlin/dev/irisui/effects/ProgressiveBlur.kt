package dev.irisui.effects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisTheme

/**
 * The blur under a top bar. Measured on the Settings app: the content that scrolls under the bar
 * is blurred with a radius that falls linearly from [maxBlur] at the top edge to nothing at the bottom edge, and it is
 * covered by a smooth multi-stop page-colour dissolve so saturated controls (like accent buttons) fade cleanly
 * behind the status bar, collapsed title, and glass toolbar buttons without bleeding through.
 *
 * The variable radius is built from [steps] stacked blurs of increasing radius, each fading in over its own slice
 * of the bar, which is indistinguishable from a true variable blur at five steps.
 */
/** Anchor edge where [ProgressiveBlur] reaches full Gaussian blur strength. */
enum class ProgressiveBlurDirection { Top, Bottom }

/**
 * ColorOS 17 progressive edge blur for top bars and floating bottom docks.
 * Content scrolling past the edge is blurred with a radius that ramps smoothly from [maxBlur]
 * at the anchored edge to `0.dp` at the inner edge, paired with a translucent page-colour dissolve
 * so titles and chrome remain crisp while scrolled cards visibly glow underneath.
 */
@Composable
fun ProgressiveBlur(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    /** Peak Gaussian blur radius at the anchored viewport edge. */
    maxBlur: Dp = 18.dp,
    steps: Int = 5,
    tint: Color = IrisTheme.colors.background,
    tintAlpha: Float = 1.0f,
    direction: ProgressiveBlurDirection = ProgressiveBlurDirection.Top,
) {
    val isLight = !IrisTheme.colors.isDark
    val scrimBrush = remember(tint, tintAlpha, isLight, direction) {
        val peak = tintAlpha.coerceIn(0f, 1f)
        when (direction) {
            ProgressiveBlurDirection.Top -> if (isLight) {
                Brush.verticalGradient(
                    0.00f to tint.copy(alpha = peak * 0.80f),
                    0.42f to tint.copy(alpha = peak * 0.54f),
                    0.76f to tint.copy(alpha = peak * 0.22f),
                    1.00f to Color.Transparent,
                )
            } else {
                Brush.verticalGradient(
                    0.00f to tint.copy(alpha = peak * 0.84f),
                    0.42f to tint.copy(alpha = peak * 0.58f),
                    0.76f to tint.copy(alpha = peak * 0.24f),
                    1.00f to Color.Transparent,
                )
            }

            ProgressiveBlurDirection.Bottom -> if (isLight) {
                Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.42f to tint.copy(alpha = peak * 0.20f),
                    0.78f to tint.copy(alpha = peak * 0.54f),
                    1.00f to tint.copy(alpha = peak * 0.82f),
                )
            } else {
                Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.42f to tint.copy(alpha = peak * 0.22f),
                    0.78f to tint.copy(alpha = peak * 0.58f),
                    1.00f to tint.copy(alpha = peak * 0.86f),
                )
            }
        }
    }

    Box(modifier) {
        for (k in 1..steps) {
            // Layer k holds radius k / steps of maxBlur across its progressive edge slice.
            val sigma = maxBlur * (k.toFloat() / steps)
            val maskBrush = remember(k, steps, direction) {
                when (direction) {
                    ProgressiveBlurDirection.Top -> {
                        val fullUntil = (1f - k.toFloat() / steps).coerceAtLeast(0.0001f)
                        val goneFrom = (1f - (k - 1).toFloat() / steps).coerceAtMost(1f)
                        Brush.verticalGradient(
                            0f to Color.Black,
                            fullUntil to Color.Black,
                            goneFrom to Color.Transparent,
                            1f to Color.Transparent,
                        )
                    }

                    ProgressiveBlurDirection.Bottom -> {
                        val goneUntil = ((k - 1).toFloat() / steps).coerceAtLeast(0f)
                        val fullFrom = (k.toFloat() / steps).coerceAtMost(0.9999f)
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            goneUntil to Color.Transparent,
                            fullFrom to Color.Black,
                            1f to Color.Black,
                        )
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = maskBrush,
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .glass(RectangleShape, GlassStyle(material = GlassMaterial(sigma, emptyList()), fallbackBackdrop = tint), backdrop),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(scrimBrush),
        )
    }
}
