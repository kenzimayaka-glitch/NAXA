package cm.naxa.finance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.*

class MainActivity:ComponentActivity(){
 override fun onCreate(state:Bundle?){
  super.onCreate(state)
  enableEdgeToEdge()
  window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
  val vault=Vault(this)
  setContent{ App(vault) }
 }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun App(vault:Vault){
 val system=isSystemInDarkTheme()
 var dark by rememberSaveable{mutableStateOf(system)}
 val navy=Color(0xFF102441)
 val accent=Color(0xFF087F68)
 val stack=remember{mutableStateListOf(0)}
 val scope=rememberCoroutineScope()
 var rows by remember{mutableStateOf(listOf<List<String>>())}
 var busy by remember{mutableStateOf(true)}
 var failed by remember{mutableStateOf(false)}
 var fields by rememberSaveable{mutableStateOf(ArrayList(List(5){""}))}
 var message by remember{mutableStateOf("")}
 var menu by remember{mutableStateOf(false)}
 val drawer=rememberDrawerState(DrawerValue.Closed)
 fun go(i:Int){if(stack.last()!=i){if(i==0)stack.removeRangeSafe() else stack.add(i)}}
 LaunchedEffect(Unit){
  try{rows=withContext(Dispatchers.IO){vault.read()}}catch(e:Exception){failed=true}
  busy=false
 }
 MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=Color(0xFFB3D9FF)) else lightColorScheme(primary=navy,background=Color(0xFFFFFFFF))){
 ModalNavigationDrawer(drawerState=drawer,drawerContent={ModalDrawerSheet{
  Text(product,Modifier.padding(24.dp),style=MaterialTheme.typography.headlineSmall)
  tabs.forEachIndexed{i,t->NavigationDrawerItem(label={Text(t)},selected=stack.last()==i,onClick={go(i);scope.launch{drawer.close()}})}
 }}){
 Scaffold(topBar={TopAppBar(title={Text(product)},navigationIcon={IconButton(onClick={scope.launch{drawer.open()}}){Text("☰")}},actions={
  IconButton(onClick={menu=true}){Text("⋮",style=MaterialTheme.typography.headlineMedium)}
  DropdownMenu(expanded=menu,onDismissRequest={menu=false}){DropdownMenuItem(text={Text(if(dark)"Mode clair" else "Mode sombre")},onClick={dark=!dark;menu=false})}
 })},bottomBar={NavigationBar{
  tabs.forEachIndexed{i,t->NavigationBarItem(selected=stack.last()==i,onClick={go(i)},icon={
   Surface(shape=MaterialTheme.shapes.large,color=if(i==2)accent else Color.Transparent){
    Text(listOf("⌂","≡","+","◎","⋯")[i],Modifier.padding(horizontal=12.dp,vertical=3.dp),color=if(i==2)Color.White else LocalContentColor.current,style=MaterialTheme.typography.titleLarge)
   }
  },label={Text(t,style=MaterialTheme.typography.labelSmall)})}
 }}){pad->
 NavDisplay(backStack=stack,onBack={if(stack.size>1)stack.removeAt(stack.lastIndex)},modifier=Modifier.padding(pad).imePadding(),entryProvider={i:Int->NavEntry(i){
  LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
   item{Text(if(i==2)operation else tabs[i],style=MaterialTheme.typography.headlineMedium)
    Text("Essai hors ligne · données fictives uniquement",style=MaterialTheme.typography.bodySmall)}
   if(failed)item{Text("Lecture impossible. Écriture bloquée pour protéger les données.")}
   else if(busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
   else when(i){
    0,1->{
     if(i==0)item{Surface(shape=MaterialTheme.shapes.large,color=navy,contentColor=Color.White){Column(Modifier.fillMaxWidth().padding(22.dp)){
      Image(painterResource(R.drawable.brand),null,Modifier.size(64.dp))
      Text(operation,style=MaterialTheme.typography.titleLarge)
      Text("Brouillons locaux · "+rows.size)
      Button(onClick={go(2)},colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=Color.White)){Text("Préparer")}
     }}}
     item{Text(if(rows.isEmpty())"Aucun brouillon" else "Journal local",style=MaterialTheme.typography.titleMedium)}
     items(rows){r->Column{Text(r.take(3).joinToString(" · "));Text(summary(r).orEmpty());HorizontalDivider(Modifier.padding(top=12.dp))}}
    }
    2->{
     items(5){k->OutlinedTextField(value=fields[k],onValueChange={v->if(v.length<=100){fields=ArrayList(fields).apply{set(k,v)};message=""}},label={Text(labels[k])},singleLine=true,modifier=Modifier.fillMaxWidth())}
     item{val v=fields.map{it.trim()}
      val result=summary(v)
      Text(result?:hint)
      Button(enabled=result!=null,onClick={
       if(rows.contains(v))message="Brouillon déjà enregistré"
       else{busy=true;scope.launch{
        try{val next=listOf(v)+rows;withContext(Dispatchers.IO){vault.save(next)}
         rows=next;fields=ArrayList(List(5){""});message="";go(0)
        }catch(e:Exception){message="Échec de sauvegarde"}finally{busy=false}
       }}
      }){Text("Enregistrer le brouillon")}
      Text(message)
     }
    }
    3,4->{
     val groups=rows.groupBy{it[1]}
     if(groups.isEmpty())item{Text("Aucune donnée enregistrée")}
     groups.forEach{(name,list)->item{Text(name,style=MaterialTheme.typography.titleMedium);Text("Brouillons · "+list.size);list.forEach{Text(summary(it).orEmpty())}}}
    }
    else->item{Text("Stockage chiffré sur cet appareil. Aucun envoi au serveur.");Text("Version 0.1 · Test interne")}
   }
  }
 }})
 }
 }
 }
}
fun MutableList<Int>.removeRangeSafe(){while(size>1)removeAt(lastIndex)}