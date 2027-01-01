package dev.irisui.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import dev.irisui.core.IrisEasing
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme

/**
 * Tabular-numeral (`tnum`) rolling counter text with subtle vertical slide + fade driven by
 * ColorOS 17 easing ([IrisEasing.Decelerate]). Ideal for live set counts (`1/3`, `3/8 done`)
 * and live Epley 1RM readouts without horizontal jitter.
 */
@Composable
fun IrisRollingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = IrisTheme.typography.label,
    color: Color = IrisTheme.colors.content,
    textAlign: TextAlign = TextAlign.Unspecified,
    contentAlignment: Alignment = Alignment.Center,
) {
    val tnumStyle = style.copy(fontFeatureSettings = "tnum")
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        contentAlignment = contentAlignment,
        transitionSpec = {
            val enter = slideInVertically(
                animationSpec = tween(durationMillis = 170, easing = IrisEasing.Decelerate),
                initialOffsetY = { (it * 0.35f).toInt() },
            ) + fadeIn(animationSpec = tween(durationMillis = 140, easing = IrisEasing.Standard))
            val exit = slideOutVertically(
                animationSpec = tween(durationMillis = 130, easing = IrisEasing.Accelerate),
                targetOffsetY = { -(it * 0.35f).toInt() },
            ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = IrisEasing.Standard))
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        label = "irisRollingText",
    ) { value ->
        IrisText(
            text = value,
            style = tnumStyle,
            color = color,
            textAlign = textAlign,
            maxLines = 1,
            softWrap = false,
        )
    }
}
