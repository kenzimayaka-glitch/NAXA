package cm.naxa.naxa360

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay

internal enum class Section(val label: Int) {
    TODAY(R.string.nav_today), CLIENTS(R.string.nav_clients), FIELD(R.string.nav_field),
    PERFORMANCE(R.string.nav_performance), SPACE(R.string.nav_space)
}

internal enum class Analysis(val label: Int) {
    WEEK(R.string.view_week), PACE(R.string.view_pace), REMINDERS(R.string.view_reminders),
    REVENUE(R.string.view_revenue), METRICS(R.string.view_metrics),
    CAPACITY(R.string.view_capacity), CONVERSION(R.string.view_conversion)
}

internal class PersonalNavigator {
    var selected by mutableStateOf(Section.TODAY)
        private set
    private val stacks = Section.entries.associateWith { mutableStateListOf(it.name) }
    val stack get() = stacks.getValue(selected)
    fun select(section: Section) {
        if (selected == section) {
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
        }
        selected = section
    }
    fun open(analysis: Analysis) {
        if (selected == Section.PERFORMANCE && stack.size == 1) stack.add(analysis.name)
    }
    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
        else if (selected != Section.TODAY) select(Section.TODAY)
    }
}

@Composable
internal fun SectionSymbol(section: Section, tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.minDimension / 24
        fun pt(x: Int, y: Int) = Offset(x*u,y*u)
        val pen = Stroke(1.9f*u, cap = StrokeCap.Round)
        fun line(a: Int,b: Int,c: Int,d: Int) =
            drawLine(tint,pt(a,b),pt(c,d),pen.width,StrokeCap.Round)
        when (section) {
            Section.TODAY -> {
                line(2,11,12,3)
                line(12,3,22,11)
                line(5,10,5,21)
                line(5,21,19,21)
                line(19,21,19,10)
                line(12,21,12,15)
            }
            Section.CLIENTS -> {
                drawCircle(tint,3.5f*u,pt(9,7),style=pen)
                drawArc(tint,180f,180f,false,pt(2,14),Size(14*u,12*u),style=pen)
                drawArc(tint,-80f,160f,false,pt(13,4),Size(7*u,7*u),style=pen)
                drawArc(tint,-80f,80f,false,pt(11,14),Size(11*u,12*u),style=pen)
            }
            Section.FIELD -> {
                val path=Path().apply {
                    moveTo(12*u,22*u)
                    cubicTo(9*u,18*u,4*u,13*u,4*u,9*u)
                    cubicTo(4*u,0f,20*u,0f,20*u,9*u)
                    cubicTo(20*u,13*u,15*u,18*u,12*u,22*u)
                    close()
                }
                drawPath(path,tint,style=pen)
                drawCircle(tint,2.5f*u,pt(12,9),style=pen)
            }
            Section.PERFORMANCE -> {
                line(4,20,4,14)
                line(10,20,10,10)
                line(16,20,16,6)
                line(22,20,22,3)
            }
            Section.SPACE -> {
                drawCircle(tint,10*u,pt(12,12),style=pen)
                drawCircle(tint,3*u,pt(12,9),style=pen)
                drawArc(tint,190f,160f,false,pt(5,15),Size(14*u,12*u),style=pen)
            }
        }
    }
}

@Composable
private fun PersonalTabs(nav: PersonalNavigator) {
    val colors = MaterialTheme.colorScheme
    val tiny = LocalConfiguration.current.run { screenWidthDp / fontScale < 390f }
    Surface(color = colors.surface) {
        Column {
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().selectableGroup().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Section.entries.forEach { section ->
                    val active = section == nav.selected
                    val center = section == Section.FIELD
                    val tint = if (active) colors.primary else colors.onSurfaceVariant
                    Column(
                        Modifier.weight(if (section==Section.PERFORMANCE) 1.32f else 1f)
                            .heightIn(min=64.dp).testTag("nav-" + section.name)
                            .selectable(active,role=Role.Tab,onClick={ nav.select(section) }),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val bg = when {
                            center -> Color(0xFFE3B80C)
                            active -> colors.primaryContainer
                            else -> Color.Transparent
                        }
                        Box(Modifier.size(if(center) 36.dp else 32.dp).background(bg,CircleShape),
                            contentAlignment=Alignment.Center) {
                            SectionSymbol(section,if (center) Color(0xFF102820) else tint)
                        }
                        val label = stringResource(section.label)
                        if (tiny && section == Section.PERFORMANCE) {
                            Text(stringResource(R.string.nav_short_performance),
                                Modifier.semantics { contentDescription=label },
                                style=MaterialTheme.typography.labelSmall, color=tint,
                                textAlign=TextAlign.Center, fontWeight=if(active) FontWeight.Bold else FontWeight.Normal)
                        } else Text(label,style=MaterialTheme.typography.labelSmall,color=tint,
                            textAlign=TextAlign.Center,fontWeight=if(active) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PersonalShell(
    nav: PersonalNavigator,
    book: PersonalBook,
    hidden: Boolean,
    toggle: () -> Unit,
    disconnect: () -> Unit,
    today: @Composable () -> Unit,
    analysis: @Composable (Analysis) -> Unit,
    settings: @Composable () -> Unit = {},
    offline:Boolean=false
) {
    val tabs = nav.selected
    val scroll = Section.entries.associateWith { rememberScrollState() }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),
            verticalAlignment=Alignment.CenterVertically) {
            NaxaWordmark(compact=true)
            Spacer(Modifier.weight(1f))
            TextButton(onClick=toggle,modifier=Modifier.testTag("personal-mask")) {
                Text(stringResource(if(hidden) R.string.nav_show else R.string.nav_hide))
            }
        }
        if (hidden) {
            TextButton(onClick=disconnect,modifier=Modifier.testTag("org-logout")) {
                Text(stringResource(R.string.nav_signout))
            }
            return@Column
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val backStack = if (tabs == Section.TODAY) nav.stack.toList()
                else listOf(Section.TODAY.name) + nav.stack
            NavDisplay(
                backStack = backStack,
                onBack = { nav.back() },
                entryProvider = { route ->
                    NavEntry(route) {
                        val section = Section.entries.firstOrNull { it.name == route }
                        when (section) {
                            Section.CLIENTS -> ClientsPanel(book)
                            Section.FIELD -> FieldPanel(book)
                            Section.TODAY -> today()
                            Section.SPACE -> Column(
                                Modifier.fillMaxSize().verticalScroll(scroll.getValue(Section.SPACE)).padding(20.dp),
                                verticalArrangement=Arrangement.spacedBy(16.dp)
                            ) {
                                PageTitle(stringResource(R.string.nav_space))
                                Text(stringResource(R.string.space_scope))
                                OutlinedButton(onClick=disconnect,modifier=Modifier.testTag("org-logout")) {
                                    Text(stringResource(R.string.nav_signout))
                                }
                                settings()
                                if(!offline) TermsNotice(login=false,organization=true,personal=true)
                            }
                            Section.PERFORMANCE -> Column(
                                Modifier.fillMaxSize().verticalScroll(scroll.getValue(Section.PERFORMANCE)).padding(20.dp),
                                verticalArrangement=Arrangement.spacedBy(8.dp)
                            ) {
                                PageTitle(stringResource(R.string.nav_performance))
                                if(offline) Text(stringResource(R.string.vault_local))
                                else Text(stringResource(R.string.view_scope),style=MaterialTheme.typography.bodyMedium)
                                if(!offline) Analysis.entries.forEach { view ->
                                    TextButton(onClick={nav.open(view)},
                                        modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("view-"+view.name)) {
                                        Text(stringResource(view.label), Modifier.weight(1f),
                                            style=MaterialTheme.typography.titleMedium)
                                    }
                                    HorizontalDivider()
                                }
                            }
                            null -> {
                                val view = Analysis.valueOf(route)
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                                    TextButton(onClick={nav.back()},modifier=Modifier.testTag("view-back")) {
                                        Text(stringResource(R.string.view_back))
                                    }
                                    PageTitle(stringResource(view.label))
                                    analysis(view)
                                }
                            }
                        }
                    }
                }
            )
        }
        PersonalTabs(nav)
    }
}

@Composable
private fun PageTitle(title: String) {
    Text(title,Modifier.semantics{heading()},style=MaterialTheme.typography.headlineMedium)
}
