package cm.naxa.naxaservices

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cm.naxa.naxaservices.AppRoute.*

internal fun workspaceTabs(allowed: Set<AppRoute>): List<AppRoute> {
    val priority = listOf(AGENDA, PRESSING, WORK_ORDERS, CASH, CUSTOMERS, STOCK,
        PURCHASES, SERVICES, REPORTS, BILLING, OBJECTIVES, NOTIFICATIONS, PROFILE,
        APPEARANCE, LOCAL_SITES, LOCAL_ACCOUNT)
    return listOf(DASHBOARD) + priority.filter { it in allowed }.take(3) + MENU
}

@Composable
internal fun tabTitle(route: AppRoute, en: Boolean): String {
    val pair = when(route) {
        DASHBOARD -> "Accueil" to "Home"
        AGENDA -> "Agenda" to "Agenda"
        PRESSING -> "Tickets" to "Tickets"
        WORK_ORDERS -> "Dossiers" to "Orders"
        CASH -> "Caisse" to "Cash"
        CUSTOMERS -> "Clients" to "Clients"
        STOCK -> "Stock" to "Stock"
        PURCHASES -> "Achats" to "Orders"
        SERVICES -> "Offre" to "Services"
        REPORTS -> "Bilans" to "Reports"
        BILLING -> "Factures" to "Invoices"
        OBJECTIVES -> "Buts" to "Goals"
        NOTIFICATIONS -> "Alertes" to "Alerts"
        PROFILE, LOCAL_ACCOUNT -> "Profil" to "Profile"
        APPEARANCE -> "Écran" to "Display"
        LOCAL_SITES -> "Sites" to "Sites"
        else -> "Menu" to "Menu"
    }
    return if (en) pair.second else pair.first
}

@Composable
internal fun WorkspaceBar(tabs: List<AppRoute>, selected: AppRoute, en: Boolean, open: (AppRoute)->Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            val active = selected == tab
            val tint by animateColorAsState(if(active) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant, tween(180), label="tab")
            val width by animateFloatAsState(if(active) 1f else 0f,tween(190),label="active tab")
            NavigationBarItem(
                modifier = Modifier.testTag(if(tab == MENU) "ns-nav-menu" else "ns-nav-"+tab.name),
                selected = active, onClick = { open(tab) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha=.11f)),
                label = {
                    Column(horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally) {
                        val title=tabTitle(tab,en)
                        val measure=androidx.compose.ui.text.rememberTextMeasurer()
                        val style=MaterialTheme.typography.labelMedium.copy(fontWeight=if(active) FontWeight.ExtraBold else FontWeight.SemiBold)
                        BoxWithConstraints {
                            val natural=measure.measure(title,style,softWrap=false).size.width.coerceAtLeast(1)
                            val factor=(constraints.maxWidth.toFloat()/natural).coerceIn(.6f,1f)
                            Text(title,color=tint,style=style,fontSize=(style.fontSize.value*factor).sp,
                                softWrap=false,maxLines=1)
                        }
                        Canvas(Modifier.width(20.dp).height(4.dp)) {
                            val half=size.width*width/2
                            if(half>0f)drawLine(tint,Offset(center.x-half,center.y),Offset(center.x+half,center.y),2.dp.toPx())
                        }
                    }
                },
                icon = {
                    Canvas(Modifier.size(24.dp)) {
                        val u = size.width/24f
                        val stroke = Stroke(width=1.8f*u, cap=StrokeCap.Round, join=StrokeJoin.Round)
                        fun line(vararg p:Int) {
                            val path = Path().apply {
                                moveTo(p[0]*u,p[1]*u)
                                for(i in 2 until p.size step 2) lineTo(p[i]*u,p[i+1]*u)
                            }
                            drawPath(path,tint,style=stroke)
                        }
                        when(tab) {
                            DASHBOARD -> line(3,10,12,3,21,10,21,21,15,21,15,14,9,14,9,21,3,21,3,10)
                            MENU -> {line(3,5,21,5);line(3,12,21,12);line(3,19,15,19)}
                            AGENDA -> {line(3,5,21,5,21,21,3,21,3,5);line(3,10,21,10);line(7,2,7,7);line(17,2,17,7)}
                            CASH -> {line(3,6,21,6,21,20,3,20,3,6,16,3);line(21,11,15,11,15,15,21,15)}
                            PROFILE, LOCAL_ACCOUNT, CUSTOMERS -> {
                                drawCircle(tint,4*u,Offset(12*u,7*u),style=stroke)
                                line(4,21,4,18,8,15,16,15,20,18,20,21)
                            }
                            REPORTS, OBJECTIVES -> {line(5,20,5,13);line(12,20,12,4);line(19,20,19,9)}
                            NOTIFICATIONS -> {line(3,17,6,13,6,7,10,3,14,3,18,7,18,13,21,17,3,17);line(10,21,14,21)}
                            STOCK, LOCAL_SITES -> {line(3,7,12,3,21,7,21,17,12,21,3,17,3,7,12,11,21,7);line(12,11,12,21)}
                            APPEARANCE -> {drawCircle(tint,9*u,style=stroke);line(12,3,12,21)}
                            PURCHASES -> {line(2,4,5,4,8,16,19,16,22,8,6,8);line(9,20,10,20);line(18,20,19,20)}
                            else -> {line(5,3,19,3,19,21,5,21,5,3);line(9,9,15,9);line(9,14,13,14)}
                        }
                    }
                })
        }
    }
}

@Composable
internal fun SiteComparison(sales: Long, costs: Long, en: Boolean) {
    if (sales < 0 || costs < 0 || maxOf(sales,costs)==0L) return
    val maximum = maxOf(sales,costs).toDouble()
    val labels = if(en) listOf("Recorded revenue","Operating expenses") else listOf("CA enregistré","Charges d’exploitation")
    listOf(sales,costs).forEachIndexed { i, value ->
        val color = if(i==0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
        val target = (value/maximum).toFloat()
        var shown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
        val level by animateFloatAsState(if(shown) target else 0f,tween(360),label="siteBar")
        LaunchedEffect(Unit) { shown=true }
        Text(labels[i]+" · "+value+" FCFA",style=MaterialTheme.typography.bodyMedium)
        Canvas(Modifier.fillMaxWidth().height(8.dp)) {
            drawRect(color, size=size.copy(width=size.width*level))
        }
    }
}

internal fun goalFraction(actual: Long, target: Long): Float? =
    if(target<=0) null else (actual.toDouble()/target).coerceIn(0.0,1.0).toFloat()

@Composable
internal fun completionColor() = if(MaterialTheme.colorScheme.background.luminance()<0.5f)
    Color(0xFF79DCA6) else ServiceInk.forest

@Composable
internal fun TargetRing(actual:Long, target:Long) {
    val ratio=goalFraction(actual,target) ?: return
    val track=MaterialTheme.colorScheme.outlineVariant
    val ink=if(actual>=target) completionColor() else MaterialTheme.colorScheme.secondary
    var entered by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered=true }
    val arc by animateFloatAsState(if(entered) ratio else 0f,tween(460),label="actual")
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        Canvas(Modifier.size(68.dp).padding(5.dp)) {
            val stroke=Stroke(7.dp.toPx())
            drawArc(track,-90f,360f,false,style=stroke)
            drawArc(ink,-90f,360f*arc,false,style=stroke)
        }
        Column {
            Text("%.1f %%".format(actual.toDouble()*100/target),style=MaterialTheme.typography.titleLarge)
            Text("$actual / $target FCFA")
        }
    }
}

@Composable
internal fun TicketProgress(status:String) {
    val stage=listOf("received","in_progress","ready","picked_up").indexOf(status)
    if(stage<0) return
    val finished=completionColor()
    val track=MaterialTheme.colorScheme.outlineVariant
    val active=MaterialTheme.colorScheme.secondary
    val step by animateFloatAsState(stage.toFloat(),tween(250),label="ticket")
    Canvas(Modifier.fillMaxWidth().height(20.dp).padding(horizontal=8.dp)) {
        val dx=size.width/3
        val y=center.y
        drawLine(track,Offset(0f,y),Offset(size.width,y),3.dp.toPx())
        drawLine(finished,Offset(0f,y),Offset(dx*step,y),3.dp.toPx())
        repeat(4) { i ->
            val done=i<stage || stage==3
            val pos=Offset(i*dx,y)
            drawCircle(if(done) finished else if(i==stage) active else track,7.dp.toPx(),pos)
            if(done) {
                val check=Path().apply {
                    moveTo(pos.x-3.dp.toPx(),y)
                    lineTo(pos.x-1.dp.toPx(),y+2.dp.toPx())
                    lineTo(pos.x+3.dp.toPx(),y-2.dp.toPx())
                }
                drawPath(check,if(finished.luminance()>.4f) Color.Black else Color.White,style=Stroke(1.5.dp.toPx()))
            }
        }
    }
}

@Composable
internal fun ticketLabel(state:String):String = when(state) {
    "received" -> androidx.compose.ui.res.stringResource(R.string.pressing_status_received)
    "in_progress" -> androidx.compose.ui.res.stringResource(R.string.pressing_status_in_progress)
    "ready" -> androidx.compose.ui.res.stringResource(R.string.pressing_status_ready)
    "picked_up" -> androidx.compose.ui.res.stringResource(R.string.pressing_status_picked_up)
    else -> localizedLabel("État à vérifier","Check status","Ƴeewto")
}

@Composable
internal fun operationLabel(state:String):String = when(state) {
    "open" -> localizedLabel("En attente","Waiting","Fadotooɗo")
    "contacted" -> localizedLabel("Client contacté","Contacted","Jokkondiraama")
    "pending" -> localizedLabel("En attente de confirmation","Awaiting confirmation","Ɗum ina fadí")
    "confirmed" -> localizedLabel("Confirmé","Confirmed","Tabbitinaama")
    "cancelled" -> localizedLabel("Annulé","Cancelled","Haaytaama")
    "booked" -> localizedLabel("Réservé","Booked","Danndaama")
    "completed" -> localizedLabel("Terminé","Completed","Timmi")
    "no_show" -> localizedLabel("Absent","No-show","Alaa ɗoo")
    "rejected" -> localizedLabel("Refusé","Rejected","Salaama")
    "refunded" -> localizedLabel("Remboursé","Refunded","Ruttaama")
    "voided" -> localizedLabel("Invalidé","Voided","Haaytaama")
    else -> localizedLabel("État à vérifier","Check status","Ƴeewto")
}

@Composable
private fun reveal(ms:Int):Float {
    var seen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val value by animateFloatAsState(if(seen) 1f else 0f,tween(ms),label="series")
    LaunchedEffect(Unit){ seen=true }
    return value
}

@Composable
internal fun RevenueTrend(points:List<PerformancePoint>, bars:Boolean, en:Boolean) {
    val max=points.maxOfOrNull { it.actualXaf } ?: return
    if(max<=0L) return
    val blue=MaterialTheme.colorScheme.secondary
    val baseline=MaterialTheme.colorScheme.outlineVariant
    val progress=reveal(if(bars) 380 else 520)
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(points.lastIndex) }
    val current=points[selected.coerceIn(points.indices)]
    Text((if(en) "Local sales" else "Ventes locales enregistrées")+" · "+current.label+" · "+current.actualXaf+" FCFA",
        style=MaterialTheme.typography.titleSmall)
    Canvas(Modifier.fillMaxWidth().height(128.dp).padding(vertical=10.dp)
        .pointerInput(points.size){ detectTapGestures { pos ->
            selected=(pos.x/size.width*points.size).toInt().coerceIn(points.indices)
        } }) {
        val dx=size.width/points.size
        drawLine(baseline,Offset(0f,size.height),Offset(size.width,size.height),1.dp.toPx())
        clipRect(right=if(bars) size.width else progress*size.width) {
            var last:Offset?=null
            points.forEachIndexed { i,p ->
                val height=(size.height*(p.actualXaf.toDouble()/max)).toFloat()
                val x=dx*(i+.5f)
                val dot=Offset(x,size.height-height)
                if (bars) {
                    drawRect(blue,Offset(x-dx*.32f,size.height-height*progress),size.copy(width=dx*.64f,height=height*progress))
                } else if(p.actualXaf>=0L) {
                    last?.let { start ->
                        val area=Path().apply {
                            moveTo(start.x,size.height); lineTo(start.x,start.y)
                            lineTo(x,dot.y); lineTo(x,size.height); close()
                        }
                        drawPath(area,blue.copy(alpha=.1f))
                        drawLine(blue,start,dot,2.dp.toPx())
                    }
                    drawCircle(blue,if(i==selected) 5.dp.toPx() else 3.dp.toPx(),dot)
                    last=dot
                } else last=null
            }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        Text(points.first().label,style=MaterialTheme.typography.labelSmall)
        Text(points.last().label,style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun PaymentShares(values:List<Long>,en:Boolean) {
    val total=values.sum()
    if(total<=0L) return
    val colors=listOf(MaterialTheme.colorScheme.secondary,MaterialTheme.colorScheme.tertiary,MaterialTheme.colorScheme.onSurfaceVariant)
    val labels=if(en) listOf("Cash","Mobile Money declared","Other") else listOf("Espèces","Mobile Money déclaré","Autres")
    val sweep=reveal(480)*360f
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(-1) }
    val active=selected.takeIf { it in values.indices && values[it]>0L }
    Text(if(en) "Recorded sales this month" else "Ventes enregistrées du mois",style=MaterialTheme.typography.titleLarge)
    val config=androidx.compose.ui.platform.LocalConfiguration.current
    if(config.fontScale>1.25f || config.screenWidthDp<360) {
        Text("Total · $total FCFA",style=MaterialTheme.typography.titleMedium)
        Canvas(Modifier.fillMaxWidth().height(32.dp)) {
            var start=0f
            values.forEachIndexed { i,v ->
                val span=(size.width*v.toDouble()/total).toFloat()
                val width=(size.width*sweep/360f-start).coerceIn(0f,span)
                if(width>0f) drawRect(colors[i],Offset(start,0f),size.copy(width=width,height=if(active==null || active==i) size.height else size.height*.65f))
                start+=span
            }
        }
    } else Box(Modifier.fillMaxWidth(),contentAlignment=androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.size(188.dp).padding(14.dp).pointerInput(values){
            detectTapGestures { p ->
                val x=p.x-size.width/2f
                val y=p.y-size.height/2f
                val angle=(Math.toDegrees(kotlin.math.atan2(y.toDouble(),x.toDouble()))+450)%360
                var end=0.0
                val i=values.indexOfFirst { end+=360.0*it/total; angle<end }
                selected=if(i==selected || kotlin.math.hypot(x,y)<size.width*.38f) -1 else i
            }
        }) {
            var start=0f
            values.forEachIndexed { i,v ->
                val angle=(360.0*v/total).toFloat()
                val visible=(sweep-start).coerceIn(0f,angle)
                if(visible>0f) drawArc(colors[i],start-90f,visible,false,style=Stroke(if(active==i) 22.dp.toPx() else 15.dp.toPx()))
                start+=angle
            }
        }
        Column(horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally,modifier=Modifier.widthIn(max=124.dp)) {
            Text(active?.let { labels[it] } ?: "Total",style=MaterialTheme.typography.labelMedium)
            Text((active?.let { values[it] } ?: total).toString()+" FCFA",style=MaterialTheme.typography.titleSmall)
        }
    }
    values.forEachIndexed { i,v ->
        if(v>0) TextButton(onClick={selected=if(active==i) -1 else i}) {
            Text(labels[i]+" · "+v+" FCFA · "+"%.1f %%".format(100.0*v/total),color=colors[i])
        }
    }
}

internal fun workspaceRole(code:String,en:Boolean):String {
    val name=when(code) {
        "promoter" -> "Promoteur" to "Owner"
        "network_manager" -> "Responsable réseau" to "Network manager"
        "site_manager" -> "Responsable de site" to "Site manager"
        "cashier" -> "Caisse" to "Cashier"
        "receptionist" -> "Réception" to "Reception"
        "hair_stylist" -> "Coiffure" to "Hair stylist"
        "pressing_operator" -> "Pressing" to "Laundry operator"
        "stock_manager" -> "Responsable de stock" to "Stock manager"
        "accountant" -> "Comptabilité" to "Accountant"
        "workstation_manager" -> "Responsable de poste" to "Workstation manager"
        else -> "Équipe" to "Team"
    }
    return if(en) name.second else name.first
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntrySheet(site:String,busy:Boolean,en:Boolean,close:()->Unit,fields:@Composable ColumnScope.()->Unit) {
    val state=rememberModalBottomSheetState(skipPartiallyExpanded=true,
        confirmValueChange={it!=SheetValue.Hidden || !busy})
    val context=androidx.compose.ui.platform.LocalContext.current
    val config=androidx.compose.ui.platform.LocalConfiguration.current
    ModalBottomSheet(onDismissRequest={if(!busy) close()},sheetState=state,containerColor=MaterialTheme.colorScheme.surface) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalContext provides context,
            androidx.compose.ui.platform.LocalConfiguration provides config
        ) {
        Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
            Text(site,modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
            TextButton(enabled=!busy,onClick=close) { Text(if(en) "Close" else "Fermer") }
        }
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp),content=fields)
        }
    }
}

@Composable
internal fun pendingInk()=if(MaterialTheme.colorScheme.background.luminance()<0.5f)
    Color(0xFFFFC46E) else Color(0xFF874E00)

@Composable
internal fun CountValue(value:Int) {
    val count by animateIntAsState(value,tween(240),label="count")
    Text(count.toString(),modifier=Modifier.clearAndSetSemantics { contentDescription=value.toString() },
        style=MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings="tnum"),fontWeight=FontWeight.Bold)
}

@Composable
internal fun HistoryMark(delivered:Boolean) {
    val progress=reveal(260)
    val color=if(delivered) completionColor() else MaterialTheme.colorScheme.secondary
    Canvas(Modifier.width(14.dp).height(44.dp)) {
        drawCircle(color,5.dp.toPx(),Offset(center.x,6.dp.toPx()))
        drawLine(color,Offset(center.x,6.dp.toPx()),Offset(center.x,6.dp.toPx()+(size.height-6.dp.toPx())*progress),2.dp.toPx())
    }
}

/** Keep days preceding the first local record distinct from a day with no local sale. */
internal fun coveredSales(points:List<PerformancePoint>,days:Int):List<Long?> =
    points.mapIndexed { i,p -> p.actualXaf.takeIf { i>=points.size-days.coerceIn(0,points.size) } }

@Composable
internal fun DailySales(points:List<PerformancePoint>,days:Int,en:Boolean) {
    if(points.isEmpty())return
    var calendar by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val amounts=coveredSales(points,days)
    val max=amounts.filterNotNull().maxOrNull()
    if(max==null) {
        Text(if(en) "No local sales history" else "Aucun historique de vente local")
        return
    }
    TextButton(onClick={calendar=!calendar}) {
        Text(if(calendar) { if(en) "Show trend" else "Afficher la courbe" }
            else { if(en) "Show calendar" else "Afficher le calendrier" })
    }
    if(!calendar) {
        RevenueTrend(points.takeLast(days.coerceIn(0,points.size)),false,en)
        return
    }
    var selectedDate by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(points.last().label) }
    val selected=points.indexOfFirst { it.label==selectedDate }.takeIf { it>=0 } ?: points.lastIndex
    val prefix=java.time.LocalDate.parse(points.first().label).dayOfWeek.value-1
    val blue=MaterialTheme.colorScheme.secondary
    val fill=reveal(320)
    val unknown=if(en) "No data" else "Sans donnée"
    fun label(index:Int)=points[index].label+" · "+(amounts[index]?.let { "$it FCFA" } ?: unknown)
    Text(label(selected),style=MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        val width=maxOf(48,androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.minus(42)/7).dp
        val names=if(en) listOf("Mo","Tu","We","Th","Fr","Sa","Su") else listOf("Lu","Ma","Me","Je","Ve","Sa","Di")
        names.forEachIndexed { col,name ->
            Column(Modifier.width(width),horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally) {
                Text(name,style=MaterialTheme.typography.labelMedium)
                repeat((prefix+points.size+6)/7) { row ->
                    val i=row*7+col-prefix
                    if(i !in points.indices) Spacer(Modifier.height(52.dp))
                    else {
                        val amount=amounts[i]
                        val fraction=if(amount==null || max<=0) 0f else (amount.toDouble()/max).toFloat()
                        val day=points[i].label.takeLast(2)
                        Box(Modifier.fillMaxWidth().height(52.dp)
                            .selectable(selected=i==selected,onClick={selectedDate=points[i].label})
                            .semantics { contentDescription=label(i) },
                            contentAlignment=androidx.compose.ui.Alignment.Center) {
                            Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                                if(amount!=null) drawRect(blue.copy(alpha=.05f+.19f*fraction*fill))
                                if(i==selected) drawRect(blue,style=Stroke(2.dp.toPx()))
                            }
                            Text(if(amount==null) "–" else day,style=MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
    Text("0 – $max FCFA  ·  – $unknown",style=MaterialTheme.typography.labelSmall)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun WorkspaceChoices(values:List<String>,selected:String,title:(String)->String,change:(String)->Unit) {
    FlowRow(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        values.forEach { code ->
            val chosen=code==selected
            Row(Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).selectable(
                selected=chosen,role=androidx.compose.ui.semantics.Role.RadioButton,
                onClick={if(!chosen)change(code)}
            ),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                RadioButton(selected=chosen,onClick=null)
                Spacer(Modifier.width(6.dp))
                Text(title(code),color=if(chosen)MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
