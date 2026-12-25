package cm.naxa.collect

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
import kotlinx.coroutines.android.asCoroutineDispatcher
import java.util.UUID

@Composable fun BusinessPage(session:DraftSession?,store:Vault,ink:Color,tint:Color,contrast:Color){
 val scope=rememberCoroutineScope()
 // LazyList scrolling forces a synchronous remeasure. Always resume the
 // screen coroutine on the Android view owner after storage I/O.
 val uiThread=remember{android.os.Handler(android.os.Looper.getMainLooper()).asCoroutineDispatcher("Journal UI").immediate}
 var log by remember{mutableStateOf<Journal>(emptyList())}
 var loading by remember{mutableStateOf(true)}
 var locked by remember{mutableStateOf(false)}
 var saving by remember{mutableStateOf(false)}
 var message by remember{mutableStateOf("")}
 var query by rememberSaveable{mutableStateOf("")}
 var key by rememberSaveable{mutableStateOf("")}
 var op by rememberSaveable{mutableIntStateOf(-1)}
 var fields by rememberSaveable{mutableStateOf(arrayListOf<String>())}
 var withdrawals by remember(store){mutableStateOf<Journal>(emptyList())}
 val blocked=remember(withdrawals){withdrawnClients(withdrawals)}
 var askWithdrawal by remember(store,key){mutableStateOf(false)}
 val scroll=rememberLazyListState()
 androidx.activity.compose.BackHandler(enabled=op>=0 || key.isNotEmpty()){
  if(!saving){if(op>=0)op=-1 else key=""}
 }
 val history=log.filter{it[1]==key}
 var view by rememberSaveable{mutableIntStateOf(0)}
 var retry by remember{mutableIntStateOf(0)}
 var remote by remember(session){mutableStateOf("")}
 var conflicts by remember(session){mutableStateOf(emptySet<String>())}
 // Keep the correction while scrolling and through a failed access check.
 // Do not restore the typed value in another account, document or revision.
 var replacement by remember(session,key,log){mutableStateOf("")}
 var warning by remember(session,key,log){mutableStateOf("")}
 var reviewing by remember(session,key,log){mutableStateOf(false)}
 val conflictText="Une visite existe déjà pour ce client à cette date · saisie locale à vérifier"
 LaunchedEffect(session,log,retry){
  if(session!=null && log.isNotEmpty()){
   remote="Transmission en cours…"
   remote=try{
    val report=withContext(Dispatchers.IO){session.syncIndependent(log)}
    conflicts=report.conflicts
    if(report.conflicts.isEmpty())"Opérations relues sur le serveur · "+report.confirmed
    else "Conflits · "+report.conflicts.size+" dossier(s) à vérifier · "+report.confirmed+" opérations relues dans les autres dossiers"
   }catch(e:CancellationException){throw e}
   catch(e:RemoteFailure){if(e.status==403 || e.status==401)"Accès refusé · reconnectez-vous" else "Envoi refusé · vérifier les versions"}
   catch(e:Exception){"Transmission non confirmée"}
  }
 }
 val byId=remember(log){log.groupBy{it[1]}}
 val focus=byId.mapValues{attention(contactView(it.value,blocked))}
 val matches=log.filter{it[0]=="0" && it.drop(3).any{s->s.contains(query.trim(),true)}}
 val results=matches.filter{view==0 || focus.getValue(it[1]).flags[view-1]}
 fun edit(index:Int){
  fields=ArrayList(List(catalogue[index].names.size){""})
  message="";op=index
  scope.launch(uiThread){scroll.animateScrollToItem(0)}
 }
 LaunchedEffect(store){
  try{
   val data=withContext(Dispatchers.IO){store.read() to store.withdrawals().read().also{withdrawnClients(it)}}
   withdrawals=data.second
   log=data.first
  }catch(e:Exception){locked=true}
  loading=false
 }
 LazyColumn(state=scroll,modifier=Modifier.fillMaxSize().testTag("business"),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(18.dp)){
  item{
   Text(serviceTitle,style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics{heading()})
   Text((if(session==null)"Données locales · " else "Recette · ")+notice,style=MaterialTheme.typography.bodySmall)
   if(remote.isNotEmpty()){
    Text(remote,modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
    if(!remote.startsWith("Opérations") && !remote.startsWith("Transmission en cours"))TextButton(enabled=!saving,onClick={retry++}){Text("Vérifier à nouveau")}
   }
  }
  if(loading)item{LinearProgressIndicator()}
  else if(locked)item{Text("Journal illisible · écriture suspendue")}
  else if(op>=0){
   val spec=catalogue[op]
   val v=fields.map{it.trim()}
   val proposal=runCatching{checkedEvent(log,if(op==0)"new" else key,op,v,blocked)}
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
      choices.forEach{value->FilterChip(selected=fields[i]==value,onClick={update(value)},enabled=!saving,label={Text(value)},modifier=Modifier.testTag("choice"+i+value))}
     }
    }else 
    OutlinedTextField(fields[i],{if(it.length<=100)update(it)},enabled=!saving,label={Text(spec.names[i])},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("businessField"+i))
   }
   item{
    Column(Modifier.fillMaxWidth().animateContentSize()){
     Text(proposal.fold({decisionSummary(contactView((if(op==0)emptyList() else history)+listOf(it),blocked))},{it.message?:"Données invalides"}),modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
     if(message.isNotEmpty())Text(message,color=MaterialTheme.colorScheme.error)
     if(op!=0 && key in conflicts)Text("Corrigez d’abord le refus du dossier.",color=MaterialTheme.colorScheme.error)
     Button(modifier=Modifier.fillMaxWidth().testTag("saveBusiness"),enabled=!saving&&proposal.isSuccess&&(op==0||key !in conflicts),onClick={
      if(!saving){
       saving=true
       val nextKey=if(op==0)UUID.randomUUID().toString() else key
       scope.launch(uiThread){
        try{
         val before=log
         val updated=before+listOf(checkedEvent(log,nextKey,op,v,blocked))
         log=withContext(Dispatchers.IO){store.saveChecked(before,updated) { if(store.withdrawals().read()!=withdrawals)throw StaleJournal() }}
         key=nextKey;op=-1;message="";fields=arrayListOf();scroll.scrollToItem(0)
        }catch(e:CancellationException){throw e}
         catch(e:StaleJournal){message="Le journal a changé. Rouvrez le dossier avant de réessayer."}
         catch(e:Exception){message="Écriture non confirmée · vérifiez le journal"}
        finally{saving=false}
       }
      }
     }){Text("Enregistrer localement")}
    }
   }
  }else if(history.isNotEmpty()){
   item{
    TextButton(enabled=!saving,onClick={key="";message=""}){Text("Tous les dossiers")}
    Surface(color=ink,contentColor=Color.White,shape=MaterialTheme.shapes.large){
     Column(Modifier.fillMaxWidth().padding(20.dp).animateContentSize()){
      Text(attention(contactView(history,blocked)).note,style=MaterialTheme.typography.labelLarge)
      Text(caption(history.first()),style=MaterialTheme.typography.titleLarge)
      if(key in conflicts)Text(conflictText,modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
      Spacer(Modifier.height(8.dp))
      Text(balanceText(history),style=MaterialTheme.typography.titleMedium,modifier=Modifier.testTag("businessBalance"))
     }
    }
   }
   item{
    Column{
     val visit=history.first()
     val inactive=customer(visit[3]) in blocked
     Text(decisionSummary(contactView(history,blocked)),modifier=Modifier.testTag("detailSummary"),style=MaterialTheme.typography.bodyMedium)
     if(key !in conflicts)PaperPanel(store,key,log)
     if(inactive){
      Text("Consentement retiré · rappels bloqués sur ce compte et ce site, sur cet appareil.",modifier=Modifier.testTag("contactWithdrawn").semantics{liveRegion=LiveRegionMode.Polite})
     }else if(visit[6]!="Aucun"){
      TextButton(enabled=!saving,onClick={askWithdrawal=true;message=""},modifier=Modifier.testTag("withdrawContact")){Text("Retirer le consentement local")}
     }
     if(message.isNotEmpty())Text(message,color=MaterialTheme.colorScheme.error)
     if(askWithdrawal)AlertDialog(
      onDismissRequest={askWithdrawal=false},
      title={Text("Retirer le consentement ?")},
      text={Text("Client "+visit[3]+" · tous ses dossiers sur ce compte et ce site. Aucune relance locale. Le retrait reste sur cet appareil jusqu’à la déconnexion. Prévenez les autres agents séparément.")},
      dismissButton={TextButton(onClick={askWithdrawal=false}){Text("Annuler")}},
      confirmButton={TextButton(enabled=!saving,modifier=Modifier.testTag("confirmWithdrawal"),onClick={
       if(!saving){
        saving=true
        askWithdrawal=false
        scope.launch(uiThread){
         try{
          val next=withdraw(withdrawals,visit)
          withdrawals=withContext(Dispatchers.IO){
           val register=store.withdrawals()
           register.saveChecked(withdrawals,next){
            check(store.read()==log)
           }
          }
         }catch(e:CancellationException){throw e}
          catch(e:Exception){locked=true}
          finally{saving=false}
        }
       }
      }){Text("Retirer")}}
     )
    }
   }
   if(key in conflicts && session!=null)item{
    val refused=log.last{it[1]==key}
    val index=correctionField(refused)
    Column(Modifier.fillMaxWidth()){
     if(index==null)Text("Revue nécessaire · les opérations locales restent conservées.")
     else{
      val field=catalogue[refused[0].toInt()].names[index]
      Text("Dernière saisie · "+field+" · "+refused[index+3],style=MaterialTheme.typography.titleSmall)
      Text("Vérifiez le code sur le dossier client. Une visite déjà effectuée doit rester unique.")
      Text("L’ancienne saisie sera conservée sur cet appareil jusqu’à la déconnexion.")
      OutlinedTextField(replacement,{if(it.length<=100){replacement=it;warning=""}},label={Text(field+" corrigé")},singleLine=true,enabled=!saving,modifier=Modifier.fillMaxWidth().testTag("correctField"))
      val draft=runCatching{correctedDraft(log,key,replacement,blocked)}
      if(warning.isNotEmpty())Text(warning,color=MaterialTheme.colorScheme.error,modifier=Modifier.testTag("correctionWarning").semantics{liveRegion=LiveRegionMode.Polite})
      else if(replacement.isNotBlank() && draft.isFailure)Text(draft.exceptionOrNull()?.message?:"Vérifiez la valeur")
      val ready=!saving && draft.isSuccess && remote.startsWith("Conflits")
      Button(modifier=Modifier.fillMaxWidth().testTag("correctRejected"),enabled=ready,onClick={reviewing=true}){
       Text("Vérifier la correction")
      }
      if(reviewing)AlertDialog(
       onDismissRequest={reviewing=false},
       title={Text("Confirmer la correction ?")},
       text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text(caption(history.first()),style=MaterialTheme.typography.titleMedium)
        Text(field+" · "+refused[index+3]+" → "+replacement.trim())
        Text("Seul ce champ sera modifié. Attendez la confirmation du serveur avant de poursuivre.")
       }},
       dismissButton={TextButton(modifier=Modifier.testTag("cancelCorrection"),onClick={reviewing=false}){Text("Revenir")}},
       confirmButton={TextButton(modifier=Modifier.testTag("confirmCorrection"),enabled=ready,onClick={
        if(ready){
         reviewing=false
         saving=true
         warning=""
         val document=key
         val value=replacement
         val before=log
         scope.launch(uiThread){
          try{
           log=withContext(Dispatchers.IO){session.saveCorrection(store,before,document,value)}
           scroll.scrollToItem(0)
          }catch(e:CancellationException){throw e}
           catch(e:Exception){warning="Correction non confirmée · vérifiez la connexion, les droits et les opérations précédentes."}
           finally{saving=false}
         }
        }
       }){Text("Corriger et renvoyer")}}
      )
     }
    }
   }else item{
    Column{catalogue.indices.drop(1).chunked(2).forEach{pair->
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
      pair.forEach{n->OutlinedButton(modifier=Modifier.weight(1f).testTag("operation"+n),onClick={edit(n)}){Text(catalogue[n].title)}}
     }
    }}
   }
   itemsIndexed(history.asReversed(),key={index,_->"event:$key:"+(history.size-index)}){_,event->
    val spec=catalogue[event[0].toInt()]
    var expanded by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().clickable{expanded=!expanded}.padding(vertical=8.dp)){
     Text(spec.title+" · "+event[2].take(16).replace("T"," "),style=MaterialTheme.typography.titleSmall)
     Text(event[3])
     AnimatedVisibility(expanded){Column{spec.names.forEachIndexed{i,label->Text((if(event[0]=="0" && i==3)"Canal déclaré à la visite" else if(event[0]=="1" && i==2)"Rappel demandé à la saisie" else label)+" · "+event[i+3])}}}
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
    Column(Modifier.fillMaxWidth().clickable{key=r[1];scope.launch(uiThread){scroll.scrollToItem(0)}}.padding(vertical=10.dp)){
     Text(caption(r),style=MaterialTheme.typography.titleMedium)
     if(r[1] in conflicts)Text(conflictText,color=MaterialTheme.colorScheme.error)
     Text(balanceText(byId.getValue(r[1])))
     Text(focus.getValue(r[1]).note,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
     HorizontalDivider()
    }
   }
  }
 }
}