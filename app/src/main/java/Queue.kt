package cm.naxa.logistics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.UUID

data class Pending(val doc:String,val id:String,val revision:Int,val row:List<String>,val ready:Boolean)
data class Ack(val actor:String,val site:String,val doc:String,val event:String,val revision:Int,val receivedAt:String)
fun Pending.accepts(ack:Ack,actor:String,site:String)=ready && actor.isNotBlank() && site.isNotBlank() && actor==ack.actor && site==ack.site && doc==ack.doc && id==ack.event && revision==ack.revision && runCatching{java.time.OffsetDateTime.parse(ack.receivedAt)}.isSuccess
fun pending(rows:List<List<String>>):List<Pending>{
 val blocked=mutableSetOf<String>()
 val expected=mutableMapOf<String,Int>()
 return rows.asReversed().map{r->
  val key=r[labels.size]
  val n=r[labels.size+1].toInt()
  val doc=runCatching{UUID.fromString(key).toString()}.getOrNull()
  val event=UUID.nameUUIDFromBytes("logistics/$key/$n".toByteArray()).toString()
  if(doc==null || review(r.take(labels.size))==null || n!=(expected[key]?:1))blocked.add(key)
  expected[key]=n+1
  Pending(doc?:key,event,n,r,key !in blocked)
 }
}
@Composable fun QueuePage(status:String?,rows:List<List<String>>,linked:List<List<String>>,open:(String)->Unit){
 val entries=remember(rows){pending(rows)}
 var blockedOnly by rememberSaveable{mutableStateOf(false)}
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{
   Text("Synchronisation",modifier=Modifier.semantics{heading()},style=MaterialTheme.typography.headlineMedium)
   Text(status?:"Mode local · aucun compte connecté")
   entries.lastOrNull()?.let{Text("Dernière saisie locale · "+it.row.last(),style=MaterialTheme.typography.bodySmall)}
   Text("Versions liées locales · "+linked.size+"")
   Text("Versions locales · "+entries.size,modifier=Modifier.testTag("versions"))
   FilterChip(selected=blockedOnly,onClick={blockedOnly=!blockedOnly},label={Text("À vérifier · "+entries.count{!it.ready})})
  }
  if(entries.isEmpty())item{Text("Aucune version enregistrée")}
  if(blockedOnly && entries.isNotEmpty() && entries.all{it.ready})item{Text("Aucune anomalie locale détectée")}
  items(entries.filter{!blockedOnly || !it.ready},key={it.id}){entry->
   var expanded by rememberSaveable{mutableStateOf(false)}
   Column(Modifier.fillMaxWidth()){
    Text(entry.row[0]+" · V"+entry.revision,style=MaterialTheme.typography.titleMedium)
    Text(if(entry.ready)status?:"En attente de connexion" else "Source incomplète ou historique à vérifier")
    if(!entry.ready)Text(if(runCatching{UUID.fromString(entry.doc)}.isFailure)"Ancienne référence · reprise manuelle requise" else if(review(entry.row.take(labels.size))==null)"Champs incomplets ou invalides" else "Vérifier les versions antérieures")
    TextButton(onClick={expanded=!expanded},modifier=Modifier.semantics{stateDescription=if(expanded)"Version affichée" else "Version repliée"}){Text(if(expanded)"Réduire" else "Voir la version")}
    AnimatedVisibility(expanded){
     Column{
      Text(display(entry.row))
      linked.filter{it.take(2)==linkKey(entry.row)}.forEach{r->Text("V"+r[2]+" · "+r[4],style=MaterialTheme.typography.titleSmall)}
      Text(entry.row.last())
      labels.forEachIndexed{k,label->Text(label+" · "+entry.row[k].ifBlank{"Non renseigné"})}
      Text("Événement "+entry.id,style=MaterialTheme.typography.bodySmall)
      OutlinedButton(onClick={open(entry.doc)}){Text("Ouvrir le dossier")}
     }
    }
    HorizontalDivider()
   }
  }
 }
}