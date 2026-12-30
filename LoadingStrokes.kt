package cm.naxa.kiosko

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/** A single pass on first display. The parent owns loading state and announcements. */
@Composable
internal fun LoadingStrokes(
    widths: List<Float>, height: Dp, radius: Dp, tint: Color,
    motion: Boolean = ValueAnimator.areAnimatorsEnabled()
) {
    val sweep = remember(motion) { Animatable(0f) }
    LaunchedEffect(sweep) {
        if (motion) sweep.animateTo(1f, tween(960, easing = LinearEasing))
    }
    val colors = remember(tint) { listOf(tint, tint.copy(alpha = tint.alpha * .32f), tint) }
    for (width in widths) {
        Canvas(Modifier.fillMaxWidth(width).height(height).clip(RoundedCornerShape(radius))) {
            val fraction = sweep.value
            if (fraction <= 0f || fraction >= 1f || size.width < 1f) {
                drawRect(tint)
            } else {
                val progress = if (layoutDirection == LayoutDirection.Rtl) 1f - fraction else fraction
                val center = (1.5f * progress - .25f) * size.width
                val half = .25f * size.width
                drawRect(Brush.linearGradient(colors, Offset(center - half, 0f),
                    Offset(center + half, 0f), TileMode.Clamp))
            }
        }
    }
}
