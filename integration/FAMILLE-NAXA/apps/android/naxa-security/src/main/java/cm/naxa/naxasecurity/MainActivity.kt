package cm.naxa.naxasecurity
import android.os.Bundle
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun searchKey(value: String): String =
    java.text.Normalizer.normalize(value.trim(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(java.util.Locale.ROOT)

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{
  val palette = if (androidx.compose.foundation.isSystemInDarkTheme())
   darkColorScheme(primary=Color(0xFF69D1DC),onPrimary=Color(0xFF0B1426),background=Color(0xFF0B1426),surface=Color(0xFF152238))
  else lightColorScheme(primary=Color(0xFF197B8C),onPrimary=Color.White,background=Color.White,surface=Color.White,onSurface=Color(0xFF0B1426))
  MaterialTheme(colorScheme=palette){
   SecurityNativeWorkspace { SecurityNavigation() }
  }
 }}
}
@Composable private fun SecurityNavigation(){
 var tab by rememberSaveable { mutableStateOf("Accueil") }
 var selected by rememberSaveable { mutableStateOf("") }
 var searches by rememberSaveable { mutableStateOf(ArrayList(List(securityTabs.size){ "" })) }
 val index = securityTabs.indexOf(tab).coerceAtLeast(0)
 val search = searches.getOrNull(index).orEmpty()
 fun updateSearch(value: String) {
  searches = ArrayList(List(securityTabs.size){ if(it == index) value else searches.getOrNull(it).orEmpty() })
 }
 val tabState=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
 val screen=securityScreens.firstOrNull{it.id==selected}
 BackHandler(screen!=null || search.isNotEmpty() || tab!="Accueil"){
  when {
   screen!=null -> selected=""
   search.isNotEmpty() -> updateSearch("")
   else -> tab="Accueil"
  }
 }
 Scaffold(bottomBar={NavigationBar {securityTabs.forEachIndexed { i,item ->
  NavigationBarItem(modifier=Modifier.testTag("vigil-tab-$i"),selected=tab==item,onClick={tab=item;selected=""},icon={
    Box(Modifier.size(32.dp),contentAlignment=Alignment.Center){
     if(item=="Alertes")AlertTabIcon(tab==item)
     else Text(item.take(1),Modifier.clearAndSetSemantics { })
    }
   },label={Text(if(item=="Surveillance") "Suivi" else item,modifier=Modifier.semantics { contentDescription=item },maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)})
 } }}) { padding ->
  Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)){
   Text("VIGIL by Naxa",style=MaterialTheme.typography.headlineSmall)
   SecurityNativeSessionPanel()
   if(screen==null && tab=="Profil") HardwareStatusButton()
   Spacer(Modifier.height(12.dp))
   if(screen!=null){
    TextButton(onClick={selected=""}){Text("Retour")}
    Text(screen.title,style=MaterialTheme.typography.headlineMedium)
    Text(screen.id+" · "+screen.bulk)
    
    Text("Écrans associés",Modifier.padding(top=16.dp),style=MaterialTheme.typography.titleMedium)
    LazyColumn{item { SecurityBusinessPanel(screen) };items(securityScreens.filter{it.bulk==screen.bulk&&it.id!=screen.id}){item->
     TextButton(onClick={selected=item.id;tab=item.tab}){Text(item.title)}
    }}
   }else tabState.SaveableStateProvider(tab){
    Text(tab,style=MaterialTheme.typography.headlineMedium)
    OutlinedTextField(value=search,onValueChange={updateSearch(it)},label={Text("Rechercher un écran")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("vigil-query"),trailingIcon={if(search.isNotEmpty()) TextButton(onClick={updateSearch("")},modifier=Modifier.testTag("vigil-clear")){Text("Effacer")}})
    val query=searchKey(search)
    val visible=securityScreens.filter{it.tab==tab&&(searchKey(it.title).contains(query)||searchKey(it.id).contains(query))}
    Text(when(visible.size){0->"Aucun écran trouvé";1->"1 écran";else->"${visible.size} écrans"},modifier=Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(vertical=8.dp))
    if(visible.isEmpty()) TextButton(onClick={updateSearch("")}) { Text("Afficher tout l’onglet") }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(visible,key={it.id}){item->
     OutlinedButton(onClick={selected=item.id},modifier=Modifier.fillMaxWidth()){Text(item.title+" · "+item.id)}
    }}
   }
  }
 }
}

@Composable private fun HardwareStatusButton(){
 val context=androidx.compose.ui.platform.LocalContext.current
 var open by rememberSaveable { mutableStateOf(false) }
 TextButton(onClick={open=true},modifier=Modifier.testTag("hardware-check")){
  Text("Vérifier les équipements")
 }
 if(!open)return
 val pm=context.packageManager
 fun has(feature:String)=pm.hasSystemFeature(feature)
 val capabilities=listOf(
  "Caméra" to has(android.content.pm.PackageManager.FEATURE_CAMERA_ANY),
  "Localisation GPS" to has(android.content.pm.PackageManager.FEATURE_LOCATION_GPS),
  "Lecteur NFC" to has(android.content.pm.PackageManager.FEATURE_NFC),
  "Bluetooth basse consommation" to has(android.content.pm.PackageManager.FEATURE_BLUETOOTH_LE)
 )
 AlertDialog(onDismissRequest={open=false},
  title={Text("Équipements de cet appareil")},
  text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
    capabilities.forEachIndexed { i, entry ->
     Text(entry.first+" · "+(if(entry.second)"Détecté" else "Non détecté"),
      modifier=Modifier.testTag("hardware-feature-"+i))
    }
    Text("Capacités déclarées par Android. La lecture d’un badge, la position et les échanges avec une balise restent à vérifier sur site.")
  }},
  confirmButton={TextButton(onClick={open=false},modifier=Modifier.testTag("hardware-close")){Text("Fermer")}})
}

@Composable private fun AlertTabIcon(active:Boolean){
 val colors=MaterialTheme.colorScheme
 Canvas(Modifier.size(32.dp).testTag("vigil-alert-icon")){
  val d=size.minDimension
  drawCircle(colors.primary,d*.44f)
  drawLine(colors.onPrimary,Offset(d*.5f,d*.27f),Offset(d*.5f,d*.53f),d*.105f,StrokeCap.Round)
  drawCircle(colors.onPrimary,d*.06f,Offset(d*.5f,d*.72f))
  if(active)drawCircle(colors.onPrimary,d*.39f,style=Stroke(width=d*.04f))
 }
}
