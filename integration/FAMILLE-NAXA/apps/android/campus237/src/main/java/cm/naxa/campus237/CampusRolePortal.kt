package cm.naxa.campus237

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

// Only the authenticated application host supplies projections. No role picker or demo session.
internal interface CampusPortalProvider { val campusPortal:StateFlow<CampusProjection?> }
internal data class CampusScope(
 val epoch:String, val school:String, val actor:String, val role:String, val child:String?=null
)
internal data class CampusRecord(
 val scope:CampusScope, val resource:String, val id:String, val title:String, val summary:String, val detail:String
)
internal data class CampusProjection(
 val scope:CampusScope, val heading:String, val expiresAt:Long,
 val grants:Set<String>, val records:List<CampusRecord>
)
private val family=listOf("timetable","attendance","grades","homework","canteen")
internal val campusRoutes=mapOf(
 "parent" to family,
 "student" to listOf("timetable","grades","homework","attendance","library"),
 "teacher" to listOf("classes","attendance","timetable","grades","homework"),
 "director" to listOf("admissions","classes","attendance","grades","services")
)
private val terms=mapOf(
 "timetable" to ("Agenda" to "Agenda"),"grades" to ("Notes" to "Grades"),
 "homework" to ("Devoirs" to "Tasks"),"attendance" to ("Appel" to "Roll"),
 "canteen" to ("Repas" to "Meals"),"library" to ("Livres" to "Books"),
 "classes" to ("Classes" to "Classes"),"admissions" to ("Entrées" to "Intake"),
 "services" to ("Services" to "Services")
)
internal fun CampusProjection.routes(now:Long):List<String>{
 val routes=campusRoutes[scope.role]?:return emptyList()
 if(expiresAt<=now||scope.epoch.isBlank()||scope.actor.isBlank()||scope.school.isBlank()||heading.isBlank())return emptyList()
 if(scope.role in listOf("parent","student")&&scope.child.isNullOrBlank())return emptyList()
 if(!grants.containsAll(routes)||records.any{it.scope!=scope||it.resource !in grants||it.id.isBlank()||it.title.isBlank()})return emptyList()
 if(records.distinctBy{it.resource to it.id}.size!=records.size)return emptyList()
 return routes
}

@Composable internal fun CampusPortal(host:StateFlow<CampusProjection?>,close:()->Unit){
 val value by host.collectAsState()
 val french=LocalConfiguration.current.locales[0].language=="fr"
 val projection=value
 var now by remember(projection){mutableLongStateOf(System.currentTimeMillis())}
 LaunchedEffect(projection){
  val expiry=projection?.expiresAt?:return@LaunchedEffect
  while(expiry>now){delay((expiry-now).coerceIn(1L,1000L));now=System.currentTimeMillis()}
 }
 val routes=projection?.routes(now).orEmpty()
 if(projection==null||routes.size!=5){
  Column(Modifier.padding(16.dp)){
   CampusStatus(if(french)"Accès indisponible. Actualisez votre session." else "Access unavailable. Refresh your session.",true)
   TextButton(onClick=close){Text(if(french)"Quitter" else "Exit")}
  }
  BackHandler{close()}
  return
 }
 fun label(resource:String):String=terms.getValue(resource).let{if(french)it.first else it.second}
 key(projection.scope){
  // Only navigation metadata is saved. Text and rights always come from the current projection.
  val holder=rememberSaveableStateHolder()
  var current by rememberSaveable{mutableIntStateOf(0)}
  val selected=routes[current]
  Column(Modifier.fillMaxSize()){
   Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
    Text(projection.heading,Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
    TextButton(onClick=close){Text(if(french)"Quitter" else "Exit")}
   }
   Box(Modifier.weight(1f).fillMaxWidth()){
    holder.SaveableStateProvider(selected){
     var opened by rememberSaveable{mutableStateOf<String?>(null)}
     val items=projection.records.filter{it.resource==selected}
     val record=items.firstOrNull{it.id==opened}
     LaunchedEffect(items,opened){if(record==null)opened=null}
     BackHandler{
      if(record!=null)opened=null else if(current!=0)current=0 else close()
     }
     val scroll=rememberScrollState()
     val detailScroll=rememberScrollState()
     Column(Modifier.fillMaxSize().verticalScroll(if(record==null)scroll else detailScroll).padding(16.dp),
      verticalArrangement=Arrangement.spacedBy(12.dp)){
      CampusHeading(label(selected))
      if(record!=null){
       TextButton(onClick={opened=null}){Text(if(french)"Retour à la liste" else "Back to list")}
       CampusSection(record.title)
       Text(record.detail,modifier=Modifier.testTag("edu-detail"))
      }else{
       if(items.isEmpty())CampusStatus(if(french)"Aucun élément publié" else "Nothing published")
       for(item in items)CampusDestination(item.title,item.summary){
        if(host.value==projection&&System.currentTimeMillis()<projection.expiresAt)opened=item.id
       }
      }
     }
    }
   }
   NavigationBar{
    routes.forEachIndexed{index,resource->
     val active=current==index
     NavigationBarItem(selected=active,onClick={current=index},
      modifier=Modifier.heightIn(min=48.dp).testTag("edu-tab-"+resource),
      icon={
       val central=index==2
       Box(Modifier.size(34.dp).background(if(central)Color(0xFFF5C841)else Color.Transparent),contentAlignment=Alignment.Center){
        Text(if(active)"✓" else (index+1).toString(),fontWeight=FontWeight.Bold,
         color=if(central)Color(0xFF302300)else LocalContentColor.current)
       }
      },
      label={Text(label(resource),fontWeight=if(active)FontWeight.Bold else FontWeight.Normal)}
     )
    }
   }
  }
 }
}
