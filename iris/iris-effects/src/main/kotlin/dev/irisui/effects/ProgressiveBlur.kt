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
@Composable
fun ProgressiveBlur(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    /** Blur radius at the top edge (a Gaussian sigma; the stock value is 26 px at 480 dpi). */
    maxBlur: Dp = (26f / 3f).dp,
    steps: Int = 5,
    tint: Color = IrisTheme.colors.background,
    tintAlpha: Float = 1.0f,
) {
    val isLight = !IrisTheme.colors.isDark
    val scrimBrush = remember(tint, tintAlpha, isLight) {
        val peak = tintAlpha.coerceIn(0f, 1f)
        if (isLight) {
            // Solid page-color backing through the status bar & collapsed top-bar band,
            // then a smooth multi-stop dissolve so saturated controls never bleed through.
            Brush.verticalGradient(
                0.00f to tint.copy(alpha = peak),
                0.64f to tint.copy(alpha = peak),
                0.82f to tint.copy(alpha = (peak * 0.78f).coerceIn(0f, 1f)),
                0.93f to tint.copy(alpha = (peak * 0.34f).coerceIn(0f, 1f)),
                1.00f to Color.Transparent,
            )
        } else {
            // Solid dark / AMOLED #000000 backing through the collapsed title band so scrolled
            // white section headers (e.g., "Week 1 Schedule") never ghost behind the top bar.
            Brush.verticalGradient(
                0.00f to tint.copy(alpha = peak),
                0.64f to tint.copy(alpha = peak),
                0.82f to tint.copy(alpha = (peak * 0.76f).coerceIn(0f, 1f)),
                0.93f to tint.copy(alpha = (peak * 0.32f).coerceIn(0f, 1f)),
                1.00f to Color.Transparent,
            )
        }
    }

    Box(modifier) {
        for (k in 1..steps) {
            // Layer k holds the full radius k / steps of maxBlur above the slice it fades in over.
            val sigma = maxBlur * (k.toFloat() / steps)
            val fullUntil = 1f - k.toFloat() / steps
            val goneFrom = 1f - (k - 1).toFloat() / steps
            val maskBrush = remember(fullUntil, goneFrom) {
                Brush.verticalGradient(
                    0f to Color.Black,
                    fullUntil.coerceAtLeast(0.0001f) to Color.Black,
                    goneFrom to Color.Transparent,
                    1f to Color.Transparent,
                )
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
