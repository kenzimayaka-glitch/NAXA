package cm.naxa.btp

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
private const val paperTitle="Rapprocher un bon de transfert"
private val paperFields=listOf("Pièce du chantier","Bon de transfert","Quantité expédiée","Coût unitaire en XAF")
private fun paperKey(raw:String)=raw.trim().lowercase()

internal fun paperSummary(all:Journal,id:String,fields:Line):String{
 val v=fields.map{it.trim()}
 require(v.size==paperFields.size && v.all{s->s.isNotBlank() && s.length<=100 && s.none{it.isISOControl()}}){"Complétez chaque champ sur une ligne"}
 val h=all.filter{it[1]==id}
 require(h.isNotEmpty() && h.first()[0]=="0"){"Dossier absent"}
  val stock=h.first()
 val transfer=requireNotNull(h.singleOrNull{it[0]=="2" && paperKey(it[5])==paperKey(v[1])}){"Bon absent ou ambigu dans ce dossier"}
 val units=positive(v[2])
 require(units==transfer[3].toLong()){"Quantité différente du transfert"}
 val cost=positive(v[3])
 val value=units.toBigInteger()*cost.toBigInteger()
 val arrival=h.singleOrNull{it[0]=="4" && it[3]==transfer[5]}
 val phase=if(arrival==null)"En transit" else "Arrivée au journal · "+arrival[4]
 return transfer[5]+" · "+stock[3]+" → "+transfer[4]+"\n"+
  units+" "+stock[5]+" × "+cost+" XAF = "+value+" XAF\n"+phase+" · Visa à obtenir"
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
 require(active.none{it[1]==id && paperKey(it[6])==paperKey(v[1])}){"Une pièce active existe pour ce bon"}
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
   Text("Préparation locale du visa. La remise entre agents exige une validation sur le serveur.",style=MaterialTheme.typography.bodySmall)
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
