package cm.naxa.naxa360

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.delay

internal class RuleAccess(val mandate:OrgMandate,val ledger:RuleLedger,val template:PolicyProfile,
    val facts:List<PolicyFact>,val asOf:Instant,val day:LocalDate) {
    init {
        require(ledger.matches(mandate) && mandate.role==OrgRole.ADMIN)
        require(facts.all { it.tenant==mandate.scope.organization && it.at<=asOf })
    }
}

internal enum class WorkspacePage { ATLAS, INTERVIEW, FIELD, CONTRACT, AUDIENCE, SUPPORT, RIGHTS, INSIGHTS, LEDGER }

internal class WorkspaceLink(val mandate:OrgMandate,val page:WorkspacePage,
    private val grant:(OrgMandate)->Boolean,val render:@Composable (()->Unit)->Unit) {
    fun visible(actor:OrgMandate)=actor===mandate && runCatching { grant(actor) }.getOrDefault(false)
}

@Composable private fun WorkspacePage.label()=when(this) {
    WorkspacePage.ATLAS->journeyText("Sources et carte","Sources and map","المصادر والخريطة")
    WorkspacePage.INTERVIEW->journeyText("Entretien","Review meeting","المقابلة")
    WorkspacePage.FIELD->journeyText("Collecte terrain","Field form","استمارة ميدانية")
    WorkspacePage.CONTRACT->journeyText("Devis et services","Quotes and services","العروض والخدمات")
    WorkspacePage.AUDIENCE->journeyText("Audience consentante","Consenting audience","الجمهور الموافق")
    WorkspacePage.SUPPORT->journeyText("Assistance","Support","الدعم")
    WorkspacePage.RIGHTS->journeyText("Mes droits","My rights","حقوقي")
    WorkspacePage.INSIGHTS->journeyText("Conseils","Insights","التوصيات")
    WorkspacePage.LEDGER->journeyText("Mouvements","Transactions","الحركات")
}

internal fun atlasLink(reader:MandateReader,epoch:Long,maxAgeMs:Long)=
    WorkspaceLink(reader.mandate,WorkspacePage.ATLAS,{ it.permits(OrgRight.DETAIL) }) {
        ProducerAtlas(reader,epoch,maxAgeMs)
    }

internal fun interviewLink(m:OrgMandate,coaching:PerfCoaching,epoch:Long)=
    WorkspaceLink(m,WorkspacePage.INTERVIEW,coaching::allowed) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            PerfInterviewPanel(coaching,m,true,epoch)
        }
    }

internal fun fieldLink(m:OrgMandate,store:FieldFormStore,epoch:Long,mayOpen:(OrgMandate)->Boolean,
    export:(FieldTicket)->Unit):WorkspaceLink {
    require(store.scope==m.scope.organization+"/"+m.scope.site && '/' !in m.scope.organization && '/' !in m.scope.site)
    return WorkspaceLink(m,WorkspacePage.FIELD,mayOpen) { close ->
        FieldFormScreen(store,m.actor,true,epoch,close) { file-> check(mayOpen(m)); export(file) }
    }
}

private enum class WorkTab {
    TODAY, CLIENTS, FIELD, PERFORMANCE, SPACE,
    HOME, DOCUMENTS, CONTRACTS, SUPPORT, PROFILE
}

private val teamTabs=listOf(WorkTab.TODAY,WorkTab.CLIENTS,WorkTab.FIELD,WorkTab.PERFORMANCE,WorkTab.SPACE)
private val portalTabs=listOf(WorkTab.HOME,WorkTab.DOCUMENTS,WorkTab.CONTRACTS,WorkTab.SUPPORT,WorkTab.PROFILE)

@Composable private fun WorkTab.title(short:Boolean=false):String = when(this) {
    WorkTab.TODAY -> if(short) journeyText("Jour","Day","اليوم") else journeyText("Aujourd’hui","Today","اليوم")
    WorkTab.CLIENTS -> journeyText("Clients","Clients","العملاء")
    WorkTab.FIELD -> journeyText("Terrain","Field","الميدان")
    WorkTab.PERFORMANCE -> if(short) journeyText("Perf.","Goals","الأداء") else journeyText("Performance","Performance","الأداء")
    WorkTab.SPACE -> journeyText("Espace","Space","مساحتي")
    WorkTab.HOME -> journeyText("Accueil","Home","الرئيسية")
    WorkTab.DOCUMENTS -> if(short) journeyText("Docs","Docs","وثائق") else journeyText("Documents","Documents","الوثائق")
    WorkTab.CONTRACTS -> journeyText("Contrats","Contracts","العقود")
    WorkTab.SUPPORT -> if(short) journeyText("Aide","Help","الدعم") else journeyText("Assistance","Support","الدعم")
    WorkTab.PROFILE -> journeyText("Profil","Profile","ملفي")
}

// A tab only groups links already granted by the host. It never confers a right.
private fun WorkTab.includes(page:WorkspacePage):Boolean=when(this) {
    WorkTab.HOME -> page in setOf(WorkspacePage.CONTRACT,WorkspacePage.SUPPORT,WorkspacePage.RIGHTS)
    WorkTab.TODAY -> true
    WorkTab.CLIENTS -> page in setOf(WorkspacePage.CONTRACT,WorkspacePage.AUDIENCE,WorkspacePage.SUPPORT)
    WorkTab.FIELD -> page==WorkspacePage.FIELD || page==WorkspacePage.ATLAS
    WorkTab.PERFORMANCE -> page in setOf(WorkspacePage.INTERVIEW,WorkspacePage.INSIGHTS,WorkspacePage.LEDGER,WorkspacePage.ATLAS)
    WorkTab.SPACE,WorkTab.PROFILE -> page==WorkspacePage.RIGHTS
    WorkTab.DOCUMENTS -> false
    WorkTab.CONTRACTS -> page==WorkspacePage.CONTRACT
    WorkTab.SUPPORT -> page==WorkspacePage.SUPPORT
}

@Composable private fun WorkSymbol(tab:WorkTab,tint:Color) {
    when(tab) {
        WorkTab.HOME,WorkTab.TODAY -> SectionSymbol(Section.TODAY,tint)
        WorkTab.CLIENTS -> SectionSymbol(Section.CLIENTS,tint)
        WorkTab.FIELD -> SectionSymbol(Section.FIELD,tint)
        WorkTab.PERFORMANCE -> SectionSymbol(Section.PERFORMANCE,tint)
        WorkTab.PROFILE,WorkTab.SPACE -> SectionSymbol(Section.SPACE,tint)
        else -> Canvas(Modifier.size(24.dp)) {
            val unit=size.minDimension/24f
            fun line(a:Int,b:Int,c:Int,d:Int) {
                drawLine(tint,Offset(a*unit,b*unit),Offset(c*unit,d*unit),1.8f*unit,StrokeCap.Round)
            }
            if(tab==WorkTab.SUPPORT) {
                line(3,4,21,4); line(21,4,21,16); line(21,16,10,16)
                line(10,16,4,21); line(4,21,4,16); line(4,16,3,16); line(3,16,3,4)
                for(x in 8..16 step 4) drawCircle(tint,unit,Offset(x*unit,10*unit))
            } else {
                line(5,2,15,2); line(15,2,19,6); line(19,6,19,22)
                line(19,22,5,22); line(5,22,5,2); line(9,8,15,8)
                if(tab==WorkTab.CONTRACTS) {
                    line(8,15,11,18); line(11,18,16,12)
                } else {
                    line(9,12,15,12); line(9,16,13,16)
                }
            }
        }
    }
}

@Composable private fun WorkNavigation(tabs:List<WorkTab>, selected:WorkTab, select:(WorkTab)->Unit) {
    val palette=MaterialTheme.colorScheme
    val short=LocalConfiguration.current.run { screenWidthDp / fontScale < 430f }
    Surface(color=palette.surface) {
        Column(Modifier.navigationBarsPadding()) {
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().selectableGroup().padding(vertical=4.dp)) {
                tabs.forEachIndexed { index,tab ->
                    val active=selected==tab
                    val center=index==2
                    val title=tab.title()
                    val indicator by animateColorAsState(
                        if(center) Color(0xFFE3B80C) else if(active) palette.primaryContainer else Color.Transparent,
                        animationSpec=tween(150),label="work-selection")
                    val outline by animateColorAsState(if(active) palette.primary else Color.Transparent,
                        animationSpec=tween(150),label="work-outline")
                    Column(Modifier.weight(1f).heightIn(min=64.dp).testTag("work-tab-"+tab.name)
                        .selectable(active,role=Role.Tab,onClick={ select(tab) })
                        .semantics { contentDescription=title },
                        horizontalAlignment=Alignment.CenterHorizontally,
                        verticalArrangement=Arrangement.Center) {
                        Box(Modifier.size(40.dp)
                            .border(2.dp,outline,CircleShape)
                            .padding(if(center) 3.dp else 5.dp).background(indicator,CircleShape),
                            contentAlignment=Alignment.Center) {
                            WorkSymbol(tab,if(center) Color(0xFF102820) else if(active) palette.primary else palette.onSurfaceVariant)
                        }
                        Text(tab.title(short),Modifier.clearAndSetSemantics {},
                            style=MaterialTheme.typography.labelSmall,
                            textAlign=TextAlign.Center,fontWeight=if(active) FontWeight.Bold else FontWeight.Normal,
                            color=if(active) palette.primary else palette.onSurfaceVariant,
                            maxLines=2,overflow=TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable private fun WorkIndex(tab:WorkTab,office:OrgOffice,m:OrgMandate,available:List<WorkspaceLink>,
    showRules:Boolean,showDesk:Boolean,open:(String)->Unit) {
    val quick=available.filter { tab.includes(it.page) && it.visible(m) }
    val journey=when(tab) {
        WorkTab.HOME,WorkTab.DOCUMENTS -> m.permits(OrgRight.PORTAL)
        WorkTab.TODAY -> m.permits(OrgRight.ROUTE) || m.permits(OrgRight.AUDIT)
        WorkTab.FIELD -> m.permits(OrgRight.ROUTE)
        WorkTab.SPACE -> m.permits(OrgRight.AUDIT)
        else -> false
    }
    val assigned=tab==WorkTab.CLIENTS && m.permits(OrgRight.ROUTE)
    Column(Modifier.fillMaxSize()) {
        if(showRules)OutlinedButton({open("rules")},
            Modifier.fillMaxWidth().padding(horizontal=16.dp).testTag("work-rules")) {
            Text(journeyText("Politiques","Policies","السياسات"))
        }
        if(showDesk)OutlinedButton({open("desk")},
            Modifier.fillMaxWidth().padding(horizontal=16.dp).testTag("work-desk")) {
            Text(journeyText("Pilotage","Performance","الأداء"))
        }
        if(quick.isNotEmpty()) {
            Column(Modifier.heightIn(max=200.dp).verticalScroll(rememberScrollState())) {
                quick.forEach { entry ->
                    TextButton({ if(entry.visible(m)) open(entry.page.name) },
                        Modifier.fillMaxWidth().testTag("work-"+entry.page.name)) { Text(entry.page.label()) }
                }
            }
        }
        when {
            journey -> OrgJourneyPanel(office,m)
            assigned -> Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                val assignedLeads=remember(office,m) { runCatching { office.routeDay(m).leads }.getOrNull() }
                if(assignedLeads==null) JourneyDenied() else {
                    JourneyHeading(journeyText("Prospects affectés","Assigned leads","العملاء المحتملون"))
                    if(assignedLeads.isEmpty()) Text(journeyText("Aucun prospect affecté.","No assigned leads.","لا توجد فرص مخصصة."))
                    assignedLeads.forEach { Text(it) }
                }
            }
            !showRules && !showDesk && quick.isEmpty() -> {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    JourneyHeading(tab.title())
                    Text(journeyText("Aucun contenu disponible pour ce mandat.",
                        "No content available for this access scope.","لا يوجد محتوى متاح لهذا التفويض."),
                        Modifier.testTag("work-empty"))
                }
            }
        }
    }
}

// Mount only with a separate authenticated organization mandate. Replacing the mandate
// destroys the navigation stack, including outgoing content during an animation.
@Composable
internal fun ProfessionalWorkspace(office:OrgOffice,mandate:OrgMandate?,epoch:Long,
    rules:RuleAccess?=null,desk:PerfDesk?=null,links:List<WorkspaceLink> = emptyList()) {
    if(mandate==null || !office.live(mandate)) {
        JourneyDenied()
        return
    }
    key(office,mandate,epoch,rules,desk,links) {
        var active by remember { mutableStateOf(true) }
        var available by remember { mutableStateOf(links.filter { it.visible(mandate) }) }
        LaunchedEffect(Unit) {
            while(active) {
                delay(500)
                active=office.live(mandate)
                available=available.filter { it.visible(mandate) }
            }
        }
        val portal=mandate.role==OrgRole.CUSTOMER
        val tabs=if(portal) portalTabs else teamTabs
        // Route names are scoped to their tab. No data or identifiers enter saved state.
        var selected by remember { mutableStateOf(tabs.first()) }
        // Each tab has a root and at most one authorized detail. Look up the tab at
        // the moment of the event, including when an earlier NavEntry is being removed.
        val details=remember { mutableStateMapOf<WorkTab,String>() }
        val currentDetail=details[selected]
        val stack=if(currentDetail==null) listOf(selected.name) else listOf(selected.name,selected.name+"/"+currentDetail)
        if(!active || !office.live(mandate) || (portal && !mandate.permits(OrgRight.PORTAL))) JourneyDenied()
        else {
            fun select(tab:WorkTab) {
                if(!office.live(mandate)) return
                if(selected==tab) {
                    details.remove(tab)
                } else selected=tab
            }
            fun back() {
                if(details.containsKey(selected)) details.remove(selected)
                else selected=tabs.first()
            }
            Column(Modifier.fillMaxSize()) {
                if(stack.size>1)TextButton({back()},Modifier.testTag("work-back")) {
                    Text(if(selected==tabs.first()) journeyText("Retour au profil","Back to profile","العودة للملف")
                        else selected.title())
                }
                val path=if(selected==tabs.first()) stack.toList() else listOf(tabs.first().name)+stack
                NavDisplay(backStack=path,onBack={back()},modifier=Modifier.weight(1f),entryProvider={ route ->
                    NavEntry(route) {
                        val tab=tabs.single { it.name==route.substringBefore('/') }
                        val detail=route.substringAfter('/',"")
                        val showRules=(tab==WorkTab.TODAY || tab==WorkTab.SPACE) && rules?.mandate===mandate
                        val showDesk=(tab==WorkTab.TODAY || tab==WorkTab.PERFORMANCE) && desk?.boundTo(mandate)==true
                        val link=available.singleOrNull {
                            it.page.name==detail && tab.includes(it.page) && it.visible(mandate)
                        }
                        when {
                            !office.live(mandate) -> JourneyDenied()
                            detail.isEmpty() -> WorkIndex(tab,office,mandate,available,showRules,showDesk) { target ->
                                if(tab==selected && !details.containsKey(tab) && office.live(mandate)) details[tab]=target
                            }
                            detail=="rules" && showRules && rules!=null ->
                                RuleStudio(rules.ledger,rules.template,rules.facts,rules.asOf,rules.day,epoch)
                            detail=="desk" && showDesk && desk!=null -> PerfDeskScreen(desk,true,epoch)
                            link!=null -> link.render { if(selected==tab && details[tab]==detail) details.remove(tab) }
                            else -> JourneyDenied()
                        }
                    }
                })
                WorkNavigation(tabs,selected) { tab -> select(tab) }
            }
        }
    }
}
