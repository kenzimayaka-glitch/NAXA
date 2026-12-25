package cm.naxa.collect

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.time.Instant
import java.util.UUID

// Independent local supporting documents. Never queue these as approved events.
private const val paperTitle="Préparer la remise d’espèces"
private val paperFields=listOf("Numéro de bordereau","Montant déclaré en XAF","Coupures × nombres, par ex. 1000x3 500x4")
private fun paperKey(raw:String)=raw.trim().lowercase()

private fun countCash(denominations:String):Triple<Long,Long,Map<Long,Long>>{
 val seen=mutableMapOf<Long,Long>()
 var count=0L
 var total=0L
 for(part in denominations.split(Regex("\\s+"))){
  val pair=part.lowercase().replace('×','x').split('x')
  require(pair.size==2){"Inscrivez la valeur et le nombre de chaque coupure"}
  val unit=positive(pair[0])
  require(unit in setOf(1L,2L,5L,10L,25L,50L,100L,200L,500L,1000L,2000L,5000L,10000L)){"Valeur de coupure inconnue"}
  require(!seen.containsKey(unit)){"Regroupez les coupures de même valeur"}
  val n=positive(pair[1])
  seen[unit]=n
  count=Math.addExact(count,n)
  total=Math.addExact(total,Math.multiplyExact(n,unit))
 }
 return Triple(count,total,seen)
}

internal fun paperSummary(all:Journal,id:String,fields:Line):String{
 val v=fields.map{it.trim()}
 require(v.size==paperFields.size && v.all{s->s.isNotBlank() && s.length<=100 && s.none{it.isISOControl()}}){"Complétez chaque champ sur une ligne"}
 val h=all.filter{it[1]==id}
 require(h.isNotEmpty() && h.first()[0]=="0"){"Dossier absent"}
 val declared=positive(v[1])
 val (count,total)=countCash(v[2])
 require(total==declared){"Comptage · "+total+" XAF. Écart · "+(total-declared)+" XAF"}
 return count.toString()+" coupures · "+total+" XAF comptés\nBordereau en attente du caissier · Aucun reçu émis"
}

// Columns: schema, document, local UUID, recorded at, withdrawn at, fields.
private fun checkedPapers(rows:Journal):Journal{
 rows.forEach{
  require(it.size==5+paperFields.size && it[0]=="1" && it[1].isNotBlank())
  UUID.fromString(it[2])
  Instant.parse(it[3])
  if(it[4].isNotEmpty())Instant.parse(it[4])
 }
 require(rows.map{it[2]}.distinct().size==rows.size)
 return rows
}

internal fun addPaper(rows:Journal,all:Journal,id:String,fields:Line):Journal{
 val v=fields.map{it.trim()}
 paperSummary(all,id,v)
 val active=checkedPapers(rows).filter{it[4].isEmpty()}
 require(active.none{paperKey(it[5])==paperKey(v[0])}){"Référence déjà utilisée dans ce registre"}
 val breakdown=countCash(v[2]).third
 require(active.none{it[1]==id && countCash(it[7]).third==breakdown}){"Comptage identique déjà enregistré dans ce dossier"}
 val record=listOf("1",id,UUID.randomUUID().toString(),Instant.now().toString(),"")+v
 return rows+listOf(record)
}

internal fun retirePaper(rows:Journal,id:String,record:String):Journal{
 val index=checkedPapers(rows).indexOfFirst{it[1]==id && it[2]==record && it[4].isEmpty()}
 require(index>=0){"Pièce introuvable ou déjà retirée"}
 return rows.toMutableList().apply{
  set(index,rows[index].toMutableList().apply{set(4,Instant.now().toString())})
 }
}

@Composable internal fun PaperPanel(store:Vault,id:String,log:Journal){
 var open by remember(store,id){mutableStateOf(false)}
 OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth().testTag("paperOpen")){Text(paperTitle)}
 if(!open)return
 val ledger=remember(store){store.papers()}
 val scope=rememberCoroutineScope()
 var rows by remember{mutableStateOf<Journal?>(null)}
 var busy by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf("")}
 var fields by remember{mutableStateOf(List(paperFields.size){""})}
 var confirm by remember{mutableStateOf("")}
 val current=rows
 val mine=current.orEmpty().filter{it[1]==id}.asReversed()
 val preview=remember(fields,current,log,id){
  runCatching{
   val original=checkNotNull(current)
   addPaper(original,log,id,fields)
   paperSummary(log,id,fields)
  }
 }
 LaunchedEffect(ledger){
  try{rows=withContext(Dispatchers.IO){checkedPapers(ledger.read())}}
  catch(e:CancellationException){throw e}
  catch(e:Exception){error="Registre illisible. Saisie suspendue."}
 }
 fun save(remove:String?=null){
  if(busy || current==null)return
  busy=true
  val values=fields
  error=""
  scope.launch{
   try{
    rows=withContext(Dispatchers.IO){
     val next=if(remove==null)addPaper(current,log,id,values) else retirePaper(current,id,remove)
     ledger.saveChecked(current,next){
      if(store.read()!=log)throw StaleJournal()
     }
    }
    fields=List(paperFields.size){""}
    confirm=""
   }catch(e:CancellationException){throw e}
    catch(e:StaleJournal){error="Le dossier a changé. Rouvrez le journal avant de poursuivre."}
    catch(e:Exception){error="Écriture non confirmée. Rouvrez ce registre pour vérifier."}
    finally{busy=false}
  }
 }
 AlertDialog(
  onDismissRequest={if(!busy)open=false},
  title={Text(paperTitle)},
  text={Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Comptage local à faire vérifier par la caisse. Une promesse reste distincte d’un versement.",style=MaterialTheme.typography.bodySmall)
   Text("Sur cet appareil · "+mine.count{it[4].isEmpty()}+" en cours · "+mine.count{it[4].isNotEmpty()}+" retiré(s)",
     modifier=Modifier.testTag("paperCount").semantics{liveRegion=LiveRegionMode.Polite})
   if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
   if(current==null && error.isEmpty())LinearProgressIndicator()
   if(current!=null){
    paperFields.forEachIndexed{i,label->
     OutlinedTextField(fields[i],{value->
      if(value.length<=100)fields=fields.toMutableList().apply{set(i,value)}
     },label={Text(label)},singleLine=true,enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("paperField"+i))
    }
    if(fields.any{it.isNotBlank()})Text(
     preview.fold({it},{it.message?:"Vérifiez la saisie"}),
     color=if(preview.isFailure)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
     modifier=Modifier.testTag(if(preview.isFailure)"paperError" else "paperPreview").semantics{liveRegion=LiveRegionMode.Polite})
    mine.forEach{row->
     HorizontalDivider()
     Text(row[5]+" · "+row[3].take(16).replace("T"," ")+" UTC",style=MaterialTheme.typography.titleSmall)
     Text(row.drop(6).joinToString(" · "),style=MaterialTheme.typography.bodySmall)
     if(row[4].isNotEmpty()){
      Text("Retiré le "+row[4].take(16).replace("T"," ")+" UTC")
     }else{
      val refreshed=runCatching{paperSummary(log,id,row.drop(5))}
      Text(refreshed.getOrElse{"À réexaminer · "+it.message},modifier=Modifier.testTag("paperStored"))
      if(confirm==row[2]){
       Text("Retirer cette pièce locale ? L’historique sera conservé.")
       TextButton(enabled=!busy,onClick={save(row[2])},modifier=Modifier.testTag("paperRetireConfirm")){Text("Confirmer le retrait")}
       TextButton(enabled=!busy,onClick={confirm=""}){Text("Annuler")}
      }else TextButton(enabled=!busy,onClick={confirm=row[2]},modifier=Modifier.testTag("paperRetire")){Text("Retirer "+row[5])}
     }
    }
   }
  }},
  confirmButton={TextButton(enabled=!busy && preview.isSuccess && confirm.isEmpty(),onClick={save()},modifier=Modifier.testTag("paperSave")){Text("Enregistrer ici")}},
  dismissButton={TextButton(enabled=!busy,onClick={open=false},modifier=Modifier.testTag("paperClose")){Text("Fermer")}}
 )
}
