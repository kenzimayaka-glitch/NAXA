package cm.naxa.bootik

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateColorAsState

internal val LocalBootikEnglish=staticCompositionLocalOf{false}
private fun BootikNavItem.caption(english:Boolean,short:Boolean=false):String{
 if(!english)return if(short)compactRouteLabel(this) else label
 return when(id){
  "overview"->"Home"
  "cash"->if(short)"Till" else "Till and sales"
  "stock"->"Stock"
  "catalog"->"Catalog"
  "purchases"->"Purchases"
  "customers"->"Customers"
  "finance"->"Finance"
  "team"->if(label=="Mon pointage")"Attendance" else "Team"
  "billing"->if(label=="Mes droits")"My access" else "Subscription"
  "security"->"Security"
  "profile"->"Profile"
  "assistance"->"Help"
  else->label
 }
}
internal data class BootikNavItem(val id:String,val label:String)
internal object BootikWorkspacePolicy {
 private val items=mapOf("overview" to "Accueil","cash" to "Caisse et ventes","stock" to "Stocks et inventaires","catalog" to "Catalogue et tiers","purchases" to "Achats et fournisseurs","customers" to "Clients et fidélité","finance" to "Finances","team" to "Équipe et pointage","billing" to "Abonnement","security" to "Sécurité et accès","profile" to "Mon profil","assistance" to "Assistance")
 private val orders=mapOf(
 "promoteur" to listOf("overview","finance","customers","stock","cash","catalog","purchases","team","billing","security","profile","assistance"),
 "manager" to listOf("overview","cash","stock","purchases","catalog","customers","finance","team","billing","security","profile","assistance"),
 "staff" to listOf("overview","cash","stock","team","profile","security","billing","assistance"))
 fun routes(role:String)=orders[role].orEmpty().map { id->BootikNavItem(id,if(role=="staff"&&id=="billing")"Mes droits" else if(role=="staff"&&id=="team")"Mon pointage" else items.getValue(id)) }
 private val professionalQuick=mapOf("director" to listOf("finance","customers","stock","team"),"site_manager" to listOf("stock","cash","purchases","team"),"stock_manager" to listOf("stock","catalog","purchases"),"buyer" to listOf("purchases","catalog","stock"),"cashier" to listOf("cash","stock","team"),"accountant" to listOf("finance","cash","purchases"),"auditor" to listOf("finance","stock","security"),"delivery" to listOf("stock","team","assistance"),"territory_manager" to listOf("customers","team","stock"),"sales" to listOf("stock","team","assistance"),"picker" to listOf("stock","catalog"),"collection" to listOf("cash","team"),"crm" to listOf("stock","team","assistance"))
 fun quick(role:String,functionCode:String?)=if(role=="promoteur"||functionCode==null)routes(role).drop(1).take(3) else (professionalQuick[functionCode]?:emptyList()).mapNotNull{id->routes(role).firstOrNull{it.id==id}}
 fun ordered(role:String,functionCode:String?):List<BootikNavItem>{val original=routes(role);if(role=="promoteur"||!professionalQuick.containsKey(functionCode))return original;return (original.filter{it.id=="overview"}+quick(role,functionCode)+original).distinctBy{it.id}}
 fun primary(role:String,functionCode:String?)=ordered(role,functionCode).take(5)
 fun secondary(role:String,functionCode:String?)=ordered(role,functionCode).drop(5)
 fun safe(role:String,id:String)=if(routes(role).any{it.id==id})id else "overview"
 fun title(role:String)=when(role){"promoteur"->"Pilotage de votre entreprise";"manager"->"Gestion de votre site";else->"Votre espace de travail"}
}
// Stable Material3 implementation of RC experience; no experimental dependency added.
internal fun compactRouteLabel(item:BootikNavItem)=when(item.id){"overview"->"Accueil";"cash"->"Caisse";"stock"->"Stocks";"catalog"->"Catalogue";"purchases"->"Achats";"customers"->"Clients";"finance"->"Finances";"team"->if(item.label=="Mon pointage")"Pointage" else "Équipe";"billing"->"Droits";"security"->"Sécurité";"profile"->"Profil";else->item.label}
@Composable internal fun BootikWorkspaceNav(role:String,route:String,onSelect:(String)->Unit,functionCode:String?=null){
 val english=LocalBootikEnglish.current
 val primary=BootikWorkspacePolicy.primary(role,functionCode)
 NavigationBar(containerColor=MaterialTheme.colorScheme.surface,tonalElevation=0.dp,modifier=Modifier.fillMaxWidth().testTag("workspace-primary-navigation"),windowInsets=WindowInsets(0,0,0,0)){
  primary.forEach{item->NavigationBarItem(colors=NavigationBarItemDefaults.colors(selectedIconColor=MaterialTheme.colorScheme.onSecondaryContainer,indicatorColor=MaterialTheme.colorScheme.secondaryContainer),selected=route==item.id,onClick={onSelect(item.id)},icon={
   val ink=LocalContentColor.current
   Canvas(Modifier.size(24.dp)){
    val s=size.width/24
    fun line(x:Int,y:Int,a:Int,b:Int)=drawLine(ink,Offset(x*s,y*s),Offset(a*s,b*s),2*s,StrokeCap.Round)
    fun ring(x:Int,y:Int,r:Int)=drawCircle(ink,r*s,Offset(x*s,y*s),style=Stroke(2*s))
    when(item.id){
     "overview"->{line(2,11,12,3);line(12,3,22,11);line(5,10,5,21);line(19,10,19,21);line(5,21,19,21)}
     "cash"->{line(3,10,21,10);line(3,10,3,20);line(21,10,21,20);line(3,20,21,20);line(8,6,16,6);line(10,15,14,15)}
     "stock"->{line(3,5,21,5);line(3,5,3,20);line(21,5,21,20);line(3,20,21,20);line(3,12,21,12);line(12,12,12,20)}
     "catalog"->{for(x in listOf(6,17))for(y in listOf(6,17))ring(x,y,4)}
     "purchases"->{line(2,4,5,4);line(5,4,8,15);line(8,15,19,15);line(19,15,22,7);line(22,7,6,7);ring(9,20,1);ring(18,20,1)}
     "finance"->{line(5,20,5,14);line(12,20,12,8);line(19,20,19,3)}
     "security"->{ring(12,14,7);ring(12,6,4)}
     "assistance"->{ring(12,12,9);ring(12,12,4)}
     else->{ring(10,7,4);line(3,20,3,17);line(3,17,10,14);line(10,14,17,17);line(17,17,17,20);if(item.id!="profile")ring(19,9,2)}
    }
   }
  },label={Text(item.caption(english,true),maxLines=2,overflow=TextOverflow.Ellipsis)},alwaysShowLabel=true,modifier=Modifier.testTag("route-"+item.id).semantics{contentDescription=item.caption(english)})}
 }
}
@Composable internal fun BootikSecondaryDrawer(role:String,route:String,functionCode:String?,siteName:String,onSelect:(String)->Unit){
 ModalDrawerSheet(modifier=Modifier.widthIn(max=320.dp)){
  Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text("BootiK",style=MaterialTheme.typography.headlineSmall)
   Text(siteName,style=MaterialTheme.typography.titleMedium)
   Text(BootikAccountCatalog.memberLabel(functionCode.orEmpty(),role))
   BootikWorkspacePolicy.secondary(role,functionCode).forEach{item->NavigationDrawerItem(label={Text(item.caption(LocalBootikEnglish.current))},selected=route==item.id,onClick={onSelect(item.id)},modifier=Modifier.testTag("drawer-"+item.id))}
  }
 }
}
@Composable internal fun BootikWorkspaceHeader(session:BootikSession,site:String,online:Boolean,route:String,onSelect:(String)->Unit,onMenu:()->Unit){
 val english=LocalBootikEnglish.current
 var expanded by remember(session.member,site,route){mutableStateOf(false)}
 val ink=MaterialTheme.colorScheme.primary
 Row(Modifier.fillMaxWidth().padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
  Box(contentAlignment=Alignment.Center,modifier=Modifier.size(48.dp).clickable(role=Role.Button,onClick=onMenu).testTag("workspace-drawer-open").semantics{contentDescription=if(english)"More sections" else "Autres rubriques"}){
   Canvas(Modifier.size(24.dp)){
    drawLine(ink,Offset(0f,size.height*.34f),Offset(size.width,size.height*.34f),2.dp.toPx())
    drawLine(ink,Offset(0f,size.height*.68f),Offset(size.width*.65f,size.height*.68f),2.dp.toPx())
   }
  }
  Column(Modifier.weight(1f)){
   Text(BootikWorkspacePolicy.routes(session.role).firstOrNull{it.id==route}?.caption(english).orEmpty(),style=MaterialTheme.typography.titleMedium,color=ink,modifier=Modifier.semantics{heading()})
   Text(session.sites.firstOrNull{it.id==site}?.name.orEmpty(),style=MaterialTheme.typography.bodySmall,maxLines=2,overflow=TextOverflow.Ellipsis)
   if(!online)Text(if(english)"Offline" else "Hors connexion",color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
  val actions=BootikWorkspacePolicy.routes(session.role).filter{it.id!=route&&it.id in setOf("profile","assistance","security")}
  if(actions.isNotEmpty())Box{
   Box(contentAlignment=Alignment.Center,modifier=Modifier.size(48.dp).clickable(role=Role.Button,onClick={expanded=true}).testTag("workspace-options").semantics{contentDescription="Options"}){
    Canvas(Modifier.size(24.dp)){for(i in 1..3)drawCircle(ink,2.dp.toPx(),Offset(center.x,size.height*i/4))}
   }
   DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){
    actions.forEach{item->DropdownMenuItem(text={Text(item.caption(LocalBootikEnglish.current))},onClick={expanded=false;onSelect(item.id)})}
   }
  }
 }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun BootikRoleDashboard(session:BootikSession,site:String,onSelect:(String)->Unit){
 Surface(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.surface){
  Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text(session.sites.firstOrNull{it.id==site}?.name.orEmpty(),style=MaterialTheme.typography.headlineMedium,color=MaterialTheme.colorScheme.primary)
   Text(BootikAccountCatalog.memberLabel(session.functionCode.orEmpty(),session.role),style=MaterialTheme.typography.titleMedium)
   HorizontalDivider()
   FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){BootikWorkspacePolicy.quick(session.role,session.functionCode).forEach{item->TextButton(onClick={onSelect(item.id)}){Text(item.caption(LocalBootikEnglish.current))}}}
  }
 }
}
// Keep the existing composable state and its in-flight requests when switching
// destinations, but do not measure, place or expose hidden controls.
@Composable internal fun BootikWorkspaceSection(visible:Boolean,content:@Composable ColumnScope.()->Unit){
 val modifier=if(visible)Modifier.fillMaxWidth() else Modifier.clearAndSetSemantics{}
 Layout(modifier=modifier,content={Column(verticalArrangement=Arrangement.spacedBy(10.dp),content=content)}){measurables,constraints->
  if(!visible)layout(constraints.minWidth,constraints.minHeight){}
  else {val child=measurables.single().measure(constraints);layout(child.width,child.height){child.placeRelative(0,0)}}
 }
}
