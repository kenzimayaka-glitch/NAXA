package cm.naxa.btp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val slate = Color(0xFF122641)
private val ochre = Color(0xFFE8AE43)
private val paper = Color(0xFFFAF8F2)

internal fun siteColors(dark: Boolean) = if (dark) darkColorScheme(
    primary = ochre, onPrimary = slate, primaryContainer = Color(0xFF374B65),
    onPrimaryContainer = paper, secondary = Color(0xFFBAD4F7), onSecondary = slate,
    secondaryContainer = Color(0xFF293F5B), onSecondaryContainer = paper,
    background = Color(0xFF0C192C), onBackground = paper,
    surface = Color(0xFF101F34), onSurface = paper, surfaceVariant = Color(0xFF293F5B),
    onSurfaceVariant = Color(0xFFCBD7E6), surfaceContainer = slate,
    surfaceContainerLow = Color(0xFF172D48), surfaceContainerHigh = Color(0xFF233953),
    surfaceContainerHighest = Color(0xFF293F5B), surfaceTint = ochre
) else lightColorScheme(
    primary = slate, onPrimary = paper, primaryContainer = ochre, onPrimaryContainer = slate,
    secondary = Color(0xFF2458A6), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFEAF8), onSecondaryContainer = slate,
    background = paper, onBackground = slate, surface = paper, onSurface = slate,
    surfaceVariant = Color(0xFFE6EAF0), onSurfaceVariant = Color(0xFF46566C),
    surfaceContainer = Color.White, surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color(0xFFF1EFE9), surfaceContainerHighest = Color(0xFFE6EAF0),
    surfaceTint = slate, error = Color(0xFFB3261E)
)

@Composable
internal fun SiteNavigation(labels: List<String>, current: Int?, choose: (Int) -> Unit) {
    Surface(color = slate, contentColor = paper) {
        BoxWithConstraints(Modifier.fillMaxWidth().windowInsetsPadding(NavigationBarDefaults.windowInsets)) {
            val large = LocalDensity.current.fontScale
            val stacked = maxWidth < 355.dp * large
            Column(Modifier.fillMaxWidth().selectableGroup().padding(vertical = 4.dp)) {
                labels.indices.chunked(if (stacked) 3 else 5).forEach { group ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        group.forEach { i ->
                            val active = current == i
                            Column(
                                Modifier.weight(1f).heightIn(min = 56.dp)
                                    .selectable(active, role = Role.Tab, onClick = { choose(i) })
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (i == 2) ochre else Color.Transparent
                                ) {
                                    SiteGlyph(i, if (i == 2) slate else if (active) ochre else paper)
                                }
                                Text(labels[i], textAlign = TextAlign.Center,
                                    color = if (active) ochre else paper,
                                    style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.height(3.dp))
                                Surface(Modifier.size(22.dp, 3.dp),
                                    color = if (active) ochre else Color.Transparent,
                                    shape = RoundedCornerShape(2.dp)) {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteGlyph(index: Int, ink: Color) {
    Canvas(Modifier.padding(horizontal = 10.dp, vertical = 3.dp).size(24.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            fun line(x: Int, y: Int, u: Int, v: Int) = drawLine(
                ink, Offset(x.toFloat(), y.toFloat()), Offset(u.toFloat(), v.toFloat()),
                strokeWidth = 1.8f, cap = StrokeCap.Round)
            when (index) {
                0 -> {
                    line(2,11,12,3)
                    line(12,3,22,11)
                    line(5,9,5,21)
                    line(5,21,19,21)
                    line(19,21,19,9)
                    line(12,21,12,15)
                }
                1 -> {
                    line(3,21,21,21)
                    line(7,21,7,3)
                    line(7,3,19,8)
                    line(3,8,21,8)
                    line(18,8,18,14)
                    line(18,14,16,14)
                    line(11,21,11,5)
                }
                2 -> {
                    drawArc(ink, 180f, 180f, false, Offset(3f,6f),
                        androidx.compose.ui.geometry.Size(18f,20f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.8f))
                    line(12,5,12,11)
                    line(2,16,22,16)
                    line(3,19,21,19)
                }
                3 -> {
                    line(3,8,12,3)
                    line(12,3,21,8)
                    line(3,8,12,13)
                    line(12,13,21,8)
                    line(3,8,3,16)
                    line(21,8,21,16)
                    line(3,16,12,21)
                    line(12,21,21,16)
                    line(12,13,12,21)
                }
                4 -> {
                    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(1.8f)
                    drawCircle(ink, 4f, Offset(12f,7f), style = stroke)
                    drawArc(ink, 180f, 180f, false, Offset(4f,14f),
                        androidx.compose.ui.geometry.Size(16f,14f), style = stroke)
                }
            }
        }
    }
}
