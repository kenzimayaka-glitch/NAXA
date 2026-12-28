package cm.naxa.naxa360

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
internal fun TrendLegend() {
    Text(stringResource(R.string.trend_plot_key), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun TrendMeasure(observed: Long, goal: Long, maximum: Long, date: String) {
    val palette = MaterialTheme.colorScheme
    val progress = remember(observed, goal, maximum, date) { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(320)) }
    // The adjacent date, exact pair, unit and revision provide the accessible text.
    Canvas(Modifier.fillMaxWidth().height(20.dp).testTag("trend-measure-" + date)) {
        val rtl = layoutDirection == LayoutDirection.Rtl
        val stroke = 2.dp.toPx()
        val width = (size.width - stroke).coerceAtLeast(0f)
        val length = width * (observed.toDouble() / maximum).toFloat() * progress.value
        val marker = width * (goal.toDouble() / maximum).toFloat() + stroke / 2
        val x = if (rtl) size.width - marker else marker
        val y = size.height * .25f
        val left = if (rtl) size.width - length else 0f
        drawRect(palette.surfaceVariant, Offset(0f, y), Size(size.width, 2 * y))
        drawRect(palette.secondary, Offset(left, y), Size(length, 2 * y))
        drawLine(palette.surface, Offset(x, 0f), Offset(x, size.height), stroke * 2)
        drawLine(palette.onSurface, Offset(x, 0f), Offset(x, size.height), stroke)
    }
}
