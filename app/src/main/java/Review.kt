package cm.naxa.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

internal val reviewName="Pointer un relevé"
internal val reviewFields=listOf("Lignes du relevé · référence | montant XAF")
internal val reviewHint="Une ligne par règlement, par exemple R-2 | 1500. Comparaison locale avec les montants déclarés de cette facture. Aucune écriture."
internal fun review(h:Journal,all:Journal,fields:Line):String{
 val invoice=requireNotNull(h.singleOrNull{it[0]=="1"}){"Préparez d’abord la facture"}
 require(h.none{it[0]=="4"}){"Facture contestée · revue humaine nécessaire"}
 val lines=fields.single().trim().lines().filter{it.isNotBlank()}
 require(lines.isNotEmpty()){"Saisissez une ligne du relevé"}
 // Use exactly the same canonical key for lookup, duplicates and residue.
 // equals(ignoreCase=true) also treats dotless i as I, unlike lowercase.
 fun reference(text:String)=text.trim().lowercase()
 val payments=h.filter{it[0]=="3"}
 val index=all.filter{it[0]=="3"}.groupBy{reference(it[3])}
 val matched=mutableSetOf<String>()
 var paid=0L
 for((i,row) in lines.withIndex()){
  val ref=row.substringBeforeLast("|","").trim()
  require(ref.isNotBlank() && ref.none{it.isISOControl()}){"Référence absente en ligne "+(i+1)}
  val amount=positive(row.substringAfterLast("|").trim())
  val key=reference(ref)
  require(matched.add(key)){"Référence en double en ligne "+(i+1)}
  val payment=requireNotNull(index[key]?.singleOrNull()){"Règlement absent ou ambigu en ligne "+(i+1)}
  require(payment[1]==invoice[1]){"Autre facture en ligne "+(i+1)}
  require(amount==payment[4].toLong()){"Montant discordant en ligne "+(i+1)}
  paid=Math.addExact(paid,amount)
 }
 // A partial statement cannot hide an overpayment or duplicate elsewhere
 // on this invoice. Reconcile the entire ledger before reporting a balance.
 val gross=Math.addExact(positive(h.first()[5]),natural(h.first()[6]))
 val base=h.filter{it[0]=="2"}.fold(gross){net,credit->
  require(credit[1]==invoice[1]){"Avoir d’une autre facture"}
  Math.subtractExact(net,positive(credit[4]))
 }
 val declared=payments.fold(0L){sum,row->
  require(row[1]==invoice[1] && index[reference(row[3])]?.singleOrNull()==row){"Règlement absent ou ambigu dans le dossier"}
  Math.addExact(sum,positive(row[4]))
 }
 require(declared<=base){"Les règlements déclarés dépassent le net de la facture"}
 require(paid<=base){"Le relevé dépasse le net de la facture"}
 val pending=payments.filter{reference(it[3]) !in matched}
 return "Facture "+invoice[3]+" · net des avoirs "+base+" XAF\n"+
  "Concordances · "+matched.size+" · "+paid+" XAF\n"+
  "Reste à justifier · "+(base-paid)+" XAF\n"+
  if(pending.isEmpty())"Aucun autre règlement déclaré" else "Non pointés · "+pending.joinToString {it[3]}
}

@Composable internal fun ReviewPanel(h:Journal,all:Journal){
 var dialog by remember(h,all){mutableStateOf(false)}
 TextButton(modifier=Modifier.testTag("openReview"),onClick={dialog=true}){Text(reviewName)}
 if(dialog){
  var fields by remember{mutableStateOf(List(reviewFields.size){""})}
  val result=remember(fields,h,all){runCatching{review(h,all,fields)}}
  AlertDialog(
   onDismissRequest={dialog=false},
   title={Text(reviewName)},
   text={Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Text(caption(h.first()))
    Text(reviewHint,style=MaterialTheme.typography.bodySmall)
    reviewFields.forEachIndexed{i,field->
     OutlinedTextField(fields[i],{value->
      if(value.length<=6000)fields=fields.toMutableList().apply{set(i,value)}
     },label={Text(field)},singleLine=false,maxLines=5,modifier=Modifier.fillMaxWidth().testTag("reviewField"+i))
    }
    if(fields.any{it.isNotBlank()})Text(
     result.fold({it},{it.message?:"Vérifiez la saisie"}),
     color=if(result.isFailure)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
     modifier=Modifier.testTag(if(result.isFailure)"reviewError" else "reviewResult").semantics{liveRegion=LiveRegionMode.Polite})
   }},
   confirmButton={TextButton(onClick={dialog=false},modifier=Modifier.testTag("closeReview")){Text("Fermer")}}
  )
 }
}
