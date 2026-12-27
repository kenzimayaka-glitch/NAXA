package cm.naxa.widemeet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun WideMeetTabs(labels: List<String>, active: Int, dark: Boolean, select: (Int) -> Unit) {
    val ink = if (dark) Color(0xFFBBED86) else Color(0xFF07552C)
    val base = if (dark) Color(0xFF142018) else Color.White
    Surface(color = base) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
            .selectableGroup().height(IntrinsicSize.Min)) {
            labels.forEachIndexed { index, title ->
                val chosen = index == active
                val center = index == 2
                val tone = if (chosen) ink else if (dark) Color(0xFFD2DAD4) else Color(0xFF44544A)
                val plate = when {
                    center && chosen -> Color(0xFFFFE52B)
                    center -> Color(0xFF78C800)
                    !chosen -> Color.Transparent
                    dark -> Color(0xFF243E27)
                    else -> Color(0xFFE6F5D7)
                }
                Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 68.dp)
                    .testTag("wm-tab-$index").clip(RoundedCornerShape(16.dp))
                    .selectable(selected = chosen, role = Role.Tab, onClick = { select(index) })
                    .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
                    Box(Modifier.widthIn(max = 52.dp).fillMaxWidth().height(32.dp)
                        .background(plate, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        TabMark(index, if (center) Color(0xFF102713) else tone)
                    }
                    Text(title, color = tone, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun TabMark(index: Int, ink: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x: Int, y: Int, a: Int, b: Int) =
            drawLine(ink, Offset(x*u,y*u), Offset(a*u,b*u), stroke.width, StrokeCap.Round)
        fun frame(x: Int, y: Int, w: Int, h: Int, r: Int) =
            drawRoundRect(ink, Offset(x*u,y*u), Size(w*u,h*u), CornerRadius(r*u), style = stroke)
        when (index) {
            0 -> {
                val roof = Path().apply {
                    moveTo(2*u,11*u); lineTo(12*u,3*u); lineTo(22*u,11*u)
                    moveTo(5*u,9*u); lineTo(5*u,21*u); lineTo(10*u,21*u)
                    lineTo(10*u,14*u); lineTo(14*u,14*u); lineTo(14*u,21*u)
                    lineTo(19*u,21*u); lineTo(19*u,9*u)
                }
                drawPath(roof,ink,style=stroke)
            }
            1 -> {
                frame(3,5,18,16,3); line(3,10,21,10); line(8,3,8,7); line(16,3,16,7)
                line(8,15,11,15)
            }
            2 -> {
                drawPath(Path().apply {
                    moveTo(7*u,4*u); lineTo(17*u,4*u); quadraticBezierTo(21*u,4*u,21*u,8*u)
                    lineTo(21*u,14*u); quadraticBezierTo(21*u,18*u,17*u,18*u)
                    lineTo(11*u,18*u); lineTo(5*u,21*u); lineTo(5*u,17*u)
                    quadraticBezierTo(3*u,16*u,3*u,14*u); lineTo(3*u,8*u)
                    quadraticBezierTo(3*u,4*u,7*u,4*u); close()
                },ink,style=stroke)
                for (x in 8..16 step 4) drawCircle(ink,1.15f*u,Offset(x*u,11*u))
            }
            3 -> { frame(3,4,18,5,1); frame(5,9,14,11,2); line(10,13,14,13) }
            4 -> {
                drawCircle(ink,4*u,Offset(12*u,7*u),style=stroke)
                drawArc(ink,180f,180f,false,Offset(4*u,14*u),Size(16*u,13*u),style=stroke)
            }
        }
    }
}
