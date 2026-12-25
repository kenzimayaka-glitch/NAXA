package cm.naxa.logistics

import android.os.Bundle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.animateContentSize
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
  setContent{ Workspace(applicationContext,vault) }
 }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun App(vault:Vault,account:AccountSpace?,canLogin:Boolean,openSession:()->Unit){
 val system=isSystemInDarkTheme()
 var dark by rememberSaveable{mutableStateOf(system)}
 val navy=Color(0xFF103B50)
 val accent=Color(0xFFE7B62D)
 val stack=remember{mutableStateListOf(0)}
 val scope=rememberCoroutineScope()
 var rows by remember{mutableStateOf(listOf<List<String>>())}
 val business=remember(vault){vault.business()}
 val ledger=remember{vault.related()}
 val other=remember{vault.extraLedger()}
 var more by remember{mutableStateOf(listOf<List<String>>())}
 var records by remember{mutableStateOf(listOf<List<String>>())}
 var saving by remember{mutableStateOf(false)}
 var warning by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(true)}
 var failed by remember{mutableStateOf(false)}
 var fields by rememberSaveable{mutableStateOf(ArrayList(List(labels.size){""}))}
 var edit by rememberSaveable{mutableStateOf<String?>(null)}
 var selected by rememberSaveable{mutableStateOf("")}
 var expanded by remember{mutableStateOf(false)}
 var message by remember{mutableStateOf("")}
 var menu by remember{mutableStateOf(false)}
 val drawer=rememberDrawerState(DrawerValue.Closed)
 fun go(i:Int){if(stack.last()!=i){if(i==0)stack.removeRangeSafe() else if(i in stack){while(stack.last()!=i)stack.removeAt(stack.lastIndex)}else stack.add(i)}}
 LaunchedEffect(Unit){
  try{rows=withContext(Dispatchers.IO){vault.read()};records=withContext(Dispatchers.IO){ledger.read()};more=withContext(Dispatchers.IO){other.read()}}catch(e:Exception){failed=true}
  busy=false
 }
 var transmission by remember{mutableStateOf("Aucune version envoyée")}
 var retry by remember{mutableIntStateOf(0)}
 LaunchedEffect(account,rows,records,more,busy,retry){
  if(account!=null && !busy && !failed && rows.isNotEmpty()){
   transmission="Envoi en attente"
   transmission=try{sendScoped(account,rows,records.map{"P007" to it} + more.map{"P012" to it})}
   catch(e:CancellationException){throw e}
   catch(e:Exception){"Envoi non confirmé · vérifier la session"}
  }
 }
 MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=Color(0xFFB3D9FF)) else lightColorScheme(primary=navy,background=Color(0xFFF8FAFC))){
 ModalNavigationDrawer(drawerState=drawer,drawerContent={ModalDrawerSheet{
  Text(product,Modifier.padding(24.dp),style=MaterialTheme.typography.headlineSmall)
  NavigationDrawerItem(label={Text(serviceTitle)},selected=stack.last()==9,onClick={go(9);scope.launch{drawer.close()}})
  NavigationDrawerItem(label={Text("Synchronisation")},selected=stack.last()==8,onClick={go(8);scope.launch{drawer.close()}})
  tabs.forEachIndexed{i,t->NavigationDrawerItem(label={Text(t)},selected=stack.last()==i,onClick={go(i);scope.launch{drawer.close()}})}
 }}){
 Scaffold(topBar={TopAppBar(title={Text(product)},navigationIcon={IconButton(onClick={scope.launch{drawer.open()}}){Column(Modifier.semantics{contentDescription="Ouvrir la navigation"}){HorizontalDivider(Modifier.width(22.dp),2.dp,LocalContentColor.current);Spacer(Modifier.height(5.dp));HorizontalDivider(Modifier.width(14.dp),2.dp,LocalContentColor.current)}}},actions={
  IconButton(onClick={menu=true}){Text("⋮",modifier=Modifier.semantics{contentDescription="Options"},style=MaterialTheme.typography.headlineMedium)}
  DropdownMenu(expanded=menu,onDismissRequest={menu=false}){DropdownMenuItem(text={Text(if(dark)"Mode clair" else "Mode sombre")},onClick={dark=!dark;menu=false})}
 })},bottomBar={NavigationBar{
  tabs.forEachIndexed{i,t->NavigationBarItem(selected=stack.lastOrNull{it in tabs.indices}==i,onClick={go(i)},icon={
   Surface(shape=MaterialTheme.shapes.large,color=if(i==2)accent else Color.Transparent){
    Text(listOf("⌂","≡","+","◎","⋯")[i],Modifier.clearAndSetSemantics{}.padding(horizontal=12.dp,vertical=3.dp),color=if(i==2)navy else LocalContentColor.current,style=MaterialTheme.typography.titleLarge)
   }
  },label={Text(t,style=MaterialTheme.typography.labelSmall)})}
 }}){pad->
 NavDisplay(backStack=stack,onBack={if(stack.size>1)stack.removeAt(stack.lastIndex)},modifier=Modifier.padding(pad).imePadding(),entryProvider={i:Int->NavEntry(i){
  if(i==9)BusinessPage(account?.session,business,navy,accent,navy)
  else if(i==8)QueuePage(if(account==null)null else transmission,rows,records + more){key->selected=key;expanded=false;go(6)}
  else if(i==7)SearchPage(rows){r->selected=r[labels.size];expanded=false;go(6)}
  else LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
   item{Text(if(i==2)operation else if(i>=5)"Brouillon" else tabs[i],style=MaterialTheme.typography.headlineMedium)
    Text(if(account==null)"Essai hors ligne · données fictives uniquement" else "Site de recette · données fictives",style=MaterialTheme.typography.bodySmall)}
   if(failed)item{Text("Lecture impossible. Écriture bloquée pour protéger les données.")}
   else if(busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
   else when(i){
    0,1->{
     if(i==0 && canLogin)item{
      Column{
       TextButton(enabled=!saving,onClick=openSession){Text(if(account==null)"Connexion de recette" else "Déconnexion")}
       if(account!=null){
        Text(transmission)
        if(transmission.startsWith("Envoi non"))TextButton(onClick={retry++}){Text("Réessayer")}
       }
      }
     }
     item{FilledTonalButton(modifier=Modifier.fillMaxWidth().testTag("openBusiness"),onClick={go(9)}){Text(serviceTitle)}}
     item{OutlinedButton(onClick={go(7)},modifier=Modifier.fillMaxWidth()){Text(screenTitle)}}
     if(i==0)item{TextButton(onClick={go(8)}){Text(if(account==null)"File hors ligne" else "Suivi des envois")}}
     if(i==0)item{Surface(shape=MaterialTheme.shapes.large,color=navy,contentColor=Color.White){Column(Modifier.fillMaxWidth().padding(22.dp)){
      Image(painterResource(R.drawable.brand),null,Modifier.size(64.dp))
      Text(operation,style=MaterialTheme.typography.titleLarge)
      Text("Brouillons locaux · "+current(rows).size)
      Button(onClick={go(2)},colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=navy)){Text("Préparer")}
     }}}
     item{Text(if(rows.isEmpty())"Aucun brouillon" else "Journal local",style=MaterialTheme.typography.titleMedium)}
     items(current(rows)){r->Column(Modifier.fillMaxWidth().clickable{selected=r[labels.size];expanded=false;go(6)}.padding(vertical=12.dp)){Text(r.take(3).joinToString(" · "));Text(display(r));Text("Ouvrir le dossier",style=MaterialTheme.typography.labelLarge);HorizontalDivider(Modifier.padding(top=12.dp))}}
    }
    2->{
     item{Text(if(edit==null)"Nouveau brouillon" else "Correction · historique conservé")}
     items(labels.size){k->
      fun change(value:String){fields=ArrayList(fields).apply{set(k,value)};message=""}
      if(k==4)TextButton(onClick={change(if(fields[k]=="Inconnu")"" else "Inconnu")}){Text(if(fields[k]=="Inconnu")"Préciser le poids" else "Poids inconnu")}
      OutlinedTextField(value=fields[k],onValueChange={v->if(v.length<=100)change(v)},label={Text(labels[k])},singleLine=true,modifier=Modifier.fillMaxWidth())
     }
     item{
      val v=fields.map{it.trim()}
      val result=review(v)
      Text(result?:(hint+" "+extraHint))
      Button(enabled=result!=null,onClick={go(5)}){Text("Relire")}
      TextButton(onClick={fields=ArrayList(List(labels.size){""});edit=null;message=""}){Text("Réinitialiser la saisie")}
     }
    }
    5->{
     val v=fields.map{it.trim()}
     item{Text("Vérifier avant enregistrement",style=MaterialTheme.typography.titleLarge)}
     items(labels.size){k->Text(labels[k]+" · "+v[k])}
     item{
      Text(display(v))
      Text("Brouillon local uniquement · aucune transmission")
      Text(message)
      Button(enabled=!busy && review(v)!=null,onClick={
       if(!busy){
        busy=true
        scope.launch{
         try{
          val next=revision(rows,v,edit,java.time.OffsetDateTime.now().withNano(0).toString())
          rows=withContext(Dispatchers.IO){vault.save(next);vault.read().also{check(it==next)}}
          fields=ArrayList(List(labels.size){""});edit=null;message="";go(0)
         }catch(e:IllegalArgumentException){message="Brouillon identique ou invalide"}
         catch(e:Exception){message="Échec de sauvegarde ou de relecture"}
         finally{busy=false}
        }
       }
      }){Text("Enregistrer le brouillon")}
      TextButton(onClick={stack.removeAt(stack.lastIndex);message=""}){Text("Modifier")}
     }
    }
    6->{
     val history=rows.filter{it[labels.size]==selected}
     items(history.size){j->
      val r=history[j]
      Column(Modifier.fillMaxWidth().animateContentSize()){
       Text("Version "+r[labels.size+1]+" · "+r.last(),style=MaterialTheme.typography.titleMedium)
       Text(display(r))
       if(j==0 || expanded){
        labels.forEachIndexed{k,label->Text(label+" · "+r[k].ifBlank{"Non renseigné"})}
       }
       if(j==0 || expanded){
        NextPanel(r,j==0,more,saving){v->
         if(!saving && !busy){
          saving=true;warning=""
          scope.launch{
           try{
            val next=nextAttach(rows,r,v,more)
            more=withContext(Dispatchers.IO){other.save(next);other.read().also{check(it==next)}}
           }catch(e:Exception){warning="Enregistrement non confirmé. Vérifiez les données et la date."}
           finally{saving=false}
          }
         }
        }
        LinkedPanel(r,j==0,records,saving){v->
         if(!saving && !busy){
          saving=true;warning=""
          scope.launch{
           try{
            val next=attach(rows,r,v,records)
            records=withContext(Dispatchers.IO){ledger.save(next);ledger.read().also{check(it==next)}}
           }catch(e:Exception){warning="Enregistrement non confirmé. Vérifiez les données et la date."}
           finally{saving=false}
          }
         }
        }
        if(j==0 && warning.isNotEmpty())Text(warning)
       }
       if(j==0){
        Button(enabled=fields.all{it.isBlank()} || edit==selected,onClick={
         fields=ArrayList(r.take(labels.size));edit=selected;message="";go(2)
        }){Text("Corriger")}
        if(history.size>1)TextButton(onClick={expanded=!expanded}){Text(if(expanded)"Réduire" else "Afficher les anciennes valeurs")}
       }
       HorizontalDivider()
      }
     }
    }
    3->{
     item{FilledTonalButton(modifier=Modifier.fillMaxWidth().testTag("openBusiness"),onClick={go(9)}){Text(serviceTitle)}}
     val groups=current(rows).groupBy{it[3]}
     if(groups.isEmpty())item{Text("Aucune donnée enregistrée")}
     groups.forEach{(name,list)->item{Text(name,style=MaterialTheme.typography.titleMedium);Text("Brouillons · "+list.size);list.forEach{Text(display(it))}}}
    }
    else->item{Text(if(account==null)"Stockage chiffré sur cet appareil. Aucun envoi au serveur." else transmission);Text("Version 0.12 · Test interne")}
   }
  }
 }})
 }
 }
 }
}
fun MutableList<Int>.removeRangeSafe(){while(size>1)removeAt(lastIndex)}