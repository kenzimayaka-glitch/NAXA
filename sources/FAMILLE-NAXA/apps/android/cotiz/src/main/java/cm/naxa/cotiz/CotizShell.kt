package cm.naxa.cotiz

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

internal fun cotizTabs(routes: Collection<String>) = listOf(
    "Accueil", "Découvrir", if ("Tontines" in routes) "Tontines" else "Communautés",
    if ("Finance" in routes) "Finance" else "COTIZ ID", "Profil"
)

private val english = mapOf("Accueil" to "Home","Découvrir" to "Explore","Communautés" to "Groups",
    "Profil" to "Profile","Vérification" to "Verification","Assistance" to "Help",
    "Appareils" to "Devices","Liens invitation" to "Invitation links","Livechat" to "Live chat",
    "Adhésions" to "Memberships","Habilitation" to "Permissions","Gouvernance" to "Governance")

@Composable
internal fun CotizShell(signedIn:Boolean,routes:List<String>,current:String,en:Boolean,busy:Boolean,reduceMotion:Boolean,
    select:(String)->Unit, body:@Composable (Modifier)->Unit) {
    if (!signedIn) { body(Modifier.safeDrawingPadding()); return }
    val tabs=cotizTabs(routes)
    fun title(route:String)=if(en) english[route] ?: route else route
    val drawer=rememberDrawerState(DrawerValue.Closed)
    val scope=rememberCoroutineScope()
    var more by remember { mutableStateOf(false) }
    var progress by remember(current) { mutableFloatStateOf(0f) }
    val latest by rememberUpdatedState(current)
    val blocked by rememberUpdatedState(busy)
    PredictiveBackHandler(enabled=current!="Accueil" && !drawer.isOpen && !more) { events ->
        val origin=current
        try {
            events.collect { event -> if(!blocked) progress=event.progress.coerceIn(0f,1f) }
            if(!blocked && latest==origin) select("Accueil")
        } catch(cancelled: CancellationException) {
            throw cancelled
        } finally { progress=0f }
    }
    ModalNavigationDrawer(drawerState=drawer,drawerContent={
        ModalDrawerSheet {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                Text("COTIZ",Modifier.padding(16.dp),style=MaterialTheme.typography.titleLarge)
                routes.filterNot { it in tabs }.forEach { route ->
                    NavigationDrawerItem(label={Text(title(route))},selected=current==route,onClick={
                        if(!busy) { select(route); scope.launch { drawer.close() } }
                    })
                }
            }
        }
    }) {
        Scaffold(topBar={
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=8.dp),
                verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                IconButton(onClick={scope.launch{drawer.open()}},modifier=Modifier.semantics{contentDescription="Menu"}) {
                    Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
                        HorizontalDivider(Modifier.width(22.dp),2.dp,MaterialTheme.colorScheme.onSurface)
                        HorizontalDivider(Modifier.width(15.dp),2.dp,MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text("COTIZ  ·  "+title(current),Modifier.weight(1f).semantics{heading()},style=MaterialTheme.typography.titleLarge)
                Box {
                    IconButton(onClick={more=true},modifier=Modifier.semantics{contentDescription=if(en)"More options" else "Autres options"}) {
                        Text("⋮",style=MaterialTheme.typography.headlineMedium)
                    }
                    DropdownMenu(expanded=more,onDismissRequest={more=false}){
                        routes.filter{it in listOf("Appareils","Vérification","Assistance","Administration")}.forEach{route->
                            DropdownMenuItem(text={Text(title(route))},enabled=!busy,onClick={more=false;select(route)})
                        }
                    }
                }
            }
        },bottomBar={
            NavigationBar {
                tabs.forEachIndexed { index,route ->
                    val central=index==2
                    val label=if(route=="Communautés"&&!en)"Groupes" else title(route)
                    NavigationBarItem(selected=current==route,enabled=!busy,onClick={select(route)},
                        modifier=Modifier.testTag("cotiz-tab-$index"),
                        icon={
                            Surface(shape=MaterialTheme.shapes.medium,
                                color=if(central)MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor=if(central)MaterialTheme.colorScheme.onPrimary else LocalContentColor.current){
                                CotizTabIcon(index, route)
                            }
                        },label={Text(label,style=MaterialTheme.typography.labelSmall)})
                }
            }
        }) { padding -> body(Modifier.padding(padding).graphicsLayer {
            if(!reduceMotion) {
                scaleX=1f-progress*0.045f
                scaleY=scaleX
                alpha=1f-progress*0.22f
            }
        }) }
    }
}

@Composable private fun CotizTabIcon(index:Int, route:String) {
    val ink=LocalContentColor.current
    Canvas(Modifier.padding(horizontal=10.dp,vertical=2.dp).size(24.dp)) {
        val u=size.minDimension/24f
        fun pt(x:Int,y:Int)=Offset(x*u,y*u)
        fun line(x:Int,y:Int,a:Int,b:Int)=drawLine(ink,pt(x,y),pt(a,b),1.9f*u,StrokeCap.Round)
        fun circle(x:Int,y:Int,r:Int)=drawCircle(ink,r*u,pt(x,y),style=Stroke(1.8f*u))
        when(index) {
            0 -> {line(2,11,12,3);line(12,3,22,11);line(5,10,5,21);line(19,10,19,21);line(5,21,19,21);line(12,21,12,15)}
            1 -> {circle(10,10,7);line(15,15,21,21)}
            2 -> {circle(12,5,3);circle(5,17,3);circle(19,17,3);line(4,11,6,7);line(18,7,20,11);line(10,20,14,20)}
            3 -> if(route=="Finance"){line(3,21,21,21);line(6,17,6,12);line(12,17,12,4);line(18,17,18,8)}
                 else {circle(6,6,3);circle(18,6,3);circle(6,18,3);line(15,15,20,15);line(20,15,20,21);line(15,19,15,21)}
            4 -> {circle(12,7,4);line(4,21,4,18);line(4,18,8,14);line(8,14,16,14);line(16,14,20,18);line(20,18,20,21)}
        }
    }
}
