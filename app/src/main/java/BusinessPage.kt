package cm.naxa.logistics

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.util.UUID

@Composable fun BusinessPage(session:DraftSession?,store:Vault,ink:Color,tint:Color,contrast:Color){
 val scope=rememberCoroutineScope()
 var log by remember{mutableStateOf<Journal>(emptyList())}
 var loading by remember{mutableStateOf(true)}
 var locked by remember{mutableStateOf(false)}
 var saving by remember{mutableStateOf(false)}
 var message by remember{mutableStateOf("")}
 var query by rememberSaveable{mutableStateOf("")}
 var key by rememberSaveable{mutableStateOf("")}
 var op by rememberSaveable{mutableIntStateOf(-1)}
 var fields by rememberSaveable{mutableStateOf(arrayListOf<String>())}
 val scroll=rememberLazyListState()
 androidx.activity.compose.BackHandler(enabled=op>=0 || key.isNotEmpty()){
  if(!saving){if(op>=0)op=-1 else key=""}
 }
 val history=log.filter{it[1]==key}
 var view by rememberSaveable{mutableIntStateOf(0)}
 var retry by remember{mutableIntStateOf(0)}
 var remote by remember{mutableStateOf("")}
 LaunchedEffect(session,log,retry){
  if(session!=null && log.isNotEmpty()){
   remote="Transmission en cours…"
   remote=try{
    val count=withContext(Dispatchers.IO){session.syncBook(log)}
    "Opérations relues sur le serveur · "+count
   }catch(e:CancellationException){throw e}
   catch(e:RemoteFailure){if(e.status==403 || e.status==401)"Accès refusé · reconnectez-vous" else "Envoi refusé · vérifier les versions"}
   catch(e:Exception){"Transmission non confirmée"}
  }
 }
 val byId=remember(log){log.groupBy{it[1]}}
 val focus=byId.mapValues{attention(it.value)}
 val matches=log.filter{it[0]=="0" && it.drop(3).any{s->s.contains(query.trim(),true)}}
 val results=matches.filter{view==0 || focus.getValue(it[1]).flags[view-1]}
 fun edit(index:Int){
  fields=ArrayList(List(catalogue[index].names.size){""})
  message="";op=index
  scope.launch{scroll.animateScrollToItem(0)}
 }
 LaunchedEffect(store){
  try{log=withContext(Dispatchers.IO){store.read()}}catch(e:Exception){locked=true}
  loading=false
 }
 LazyColumn(state=scroll,modifier=Modifier.fillMaxSize().testTag("business"),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(18.dp)){
  item{
   Text(serviceTitle,style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics{heading()})
   Text((if(session==null)"Données locales · " else "Recette · ")+notice,style=MaterialTheme.typography.bodySmall)
   if(remote.isNotEmpty()){
    Text(remote,modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
    if(!remote.startsWith("Opérations") && !remote.startsWith("Transmission en cours"))TextButton(onClick={retry++}){Text("Vérifier à nouveau")}
   }
  }
  if(loading)item{LinearProgressIndicator()}
  else if(locked)item{Text("Journal illisible · écriture suspendue")}
  else if(op>=0){
   val spec=catalogue[op]
   val v=fields.map{it.trim()}
   val proposal=runCatching{propose(log,if(op==0)"new" else key,op,v)}
   item{
    Text(spec.title,style=MaterialTheme.typography.titleLarge)
    if(op!=0 && history.isNotEmpty())Text(caption(history.first()))
    TextButton(enabled=!saving,onClick={op=-1;message=""}){Text("Annuler la saisie")}
   }
   items(spec.names.size){i->
    fun update(s:String){fields=ArrayList(fields).apply{set(i,s)};message=""}
    val choices=options(op,i)
    if(choices.isNotEmpty()){
     Text(spec.names[i])
     Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
      choices.forEach{value->FilterChip(selected=fields[i]==value,onClick={update(value)},enabled=!saving,label={Text(value)})}
     }
    }else if(op==1 && i==0 && history.isNotEmpty()){
     val unavailable=occupied(history)
     val selected=fields[i].split(",").filter{it.isNotEmpty()}
     Text("Sélection · "+selected.size+" place(s) · "+(selected.size*history.first()[9].toLong())+" XAF")
     (1..history.first()[8].toInt()).chunked(4).forEach{line->
      Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
       line.forEachIndexed{position,seat->
        if(position==2)Spacer(Modifier.width(12.dp))
        val s=seat.toString()
        FilterChip(selected=s in selected,enabled=!saving&&s !in unavailable,onClick={
         val seats=if(s in selected)selected-s else selected+s
         update(seats.joinToString(","))
         fields=ArrayList(fields).apply{set(2,seats.size.toString())}
        },label={Text(s)},modifier=Modifier.semantics{contentDescription="Siège "+s+(if(s in unavailable)" indisponible" else "")})
       }
      }
     }
    }else
    OutlinedTextField(fields[i],{if(it.length<=100)update(it)},enabled=!saving,label={Text(spec.names[i])},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("businessField"+i))
   }
   item{
    Column(Modifier.fillMaxWidth().animateContentSize()){
     Text(proposal.fold({balanceText((if(op==0)emptyList() else history)+listOf(it))},{it.message?:"Données invalides"}),modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
     if(message.isNotEmpty())Text(message,color=MaterialTheme.colorScheme.error)
     Button(modifier=Modifier.fillMaxWidth().testTag("saveBusiness"),enabled=!saving&&proposal.isSuccess,onClick={
      if(!saving){
       saving=true
       val nextKey=if(op==0)UUID.randomUUID().toString() else key
       scope.launch{
        try{
         val updated=log+listOf(propose(log,nextKey,op,v))
         log=withContext(Dispatchers.IO){store.save(updated);store.read().also{check(it==updated)}}
         key=nextKey;op=-1;message="";fields=arrayListOf();scroll.scrollToItem(0)
        }catch(e:Exception){message="Écriture non confirmée · vérifiez le journal"}
        finally{saving=false}
       }
      }
     }){Text("Enregistrer localement")}
    }
   }
  }else if(history.isNotEmpty()){
   item{
    TextButton(onClick={key="";message=""}){Text("Tous les dossiers")}
    Surface(color=ink,contentColor=Color.White,shape=MaterialTheme.shapes.large){
     Column(Modifier.fillMaxWidth().padding(20.dp).animateContentSize()){
      Text(attention(history).note,style=MaterialTheme.typography.labelLarge)
      Text(caption(history.first()),style=MaterialTheme.typography.titleLarge)
      Spacer(Modifier.height(8.dp))
      Text(balanceText(history),style=MaterialTheme.typography.titleMedium,modifier=Modifier.testTag("businessBalance"))
     }
    }
   }
   item{
    Column{catalogue.indices.drop(1).chunked(2).forEach{pair->
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
      pair.forEach{n->OutlinedButton(modifier=Modifier.weight(1f),onClick={edit(n)}){Text(catalogue[n].title)}}
     }
    }}
   }
   items(history.asReversed(),key={it[2]}){event->
    val spec=catalogue[event[0].toInt()]
    var expanded by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().clickable{expanded=!expanded}.padding(vertical=8.dp)){
     Text(spec.title+" · "+event[2].take(16).replace("T"," "),style=MaterialTheme.typography.titleSmall)
     Text(event[3])
     AnimatedVisibility(expanded){Column{spec.names.forEachIndexed{i,label->Text(label+" · "+event[i+3])}}}
     HorizontalDivider()
    }
   }
  }else{
   item{
    Surface(color=ink,contentColor=Color.White,shape=MaterialTheme.shapes.large){
     Column(Modifier.fillMaxWidth().padding(20.dp)){
      Text("Dossiers locaux · "+log.count{it[0]=="0"},style=MaterialTheme.typography.titleLarge)
      Button(onClick={edit(0)},modifier=Modifier.testTag("createBusiness"),colors=ButtonDefaults.buttonColors(containerColor=tint,contentColor=contrast)){Text("+ "+catalogue.first().title)}
     }
    }
   }
   item{
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     views.forEachIndexed{n,title->
      val count=matches.count{n==0 || focus.getValue(it[1]).flags[n-1]}
      FilterChip(selected=view==n,onClick={view=n},label={Text(title+" · "+count)},modifier=Modifier.testTag("focus"+n))
     }
    }
    OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),label={Text("Rechercher dans les dossiers")},singleLine=true)}
   if(results.isEmpty())item{Text(if(log.isEmpty())"Aucun dossier enregistré" else "Aucun résultat")}
   items(results.asReversed(),key={it[1]}){r->
    Column(Modifier.fillMaxWidth().clickable{key=r[1];scope.launch{scroll.scrollToItem(0)}}.padding(vertical=10.dp)){
     Text(caption(r),style=MaterialTheme.typography.titleMedium)
     Text(balanceText(byId.getValue(r[1])))
     Text(focus.getValue(r[1]).note,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
     HorizontalDivider()
    }
   }
  }
 }
}