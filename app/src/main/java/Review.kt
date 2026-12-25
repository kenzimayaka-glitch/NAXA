package cm.naxa.logistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

internal val reviewName="Vérifier un changement de véhicule"
internal val reviewFields=listOf("Véhicule envisagé","Capacité en places","Intervalle minimal entre départs, en minutes")
internal val reviewHint="Simulation locale sans réaffectation. L’intervalle saisi s’applique avant et après le départ. Vérifiez aussi les autres guichets et les horaires d’arrivée."
internal fun review(h:Journal,all:Journal,fields:Line):String{
 require(h.none{it[0]=="3"}){"Départ déjà retiré"}
 val trip=h.first()
 val vehicle=fields[0].trim()
 require(vehicle.isNotBlank() && vehicle.none{it.isISOControl()}){"Indiquez un véhicule"}
 val capacity=positive(fields[1].trim()).also{require(it<=80L){"Maximum 80 places"}}
 val interval=positive(fields[2].trim())
 fun start(r:Line)=java.time.LocalDateTime.parse(r[5]+"T"+r[6])
 val at=start(trip)
 require(at.isAfter(java.time.LocalDateTime.now(java.time.ZoneId.of("Africa/Douala")))){"Départ déjà passé"}
 val cancelled=all.filter{it[0]=="3"}.map{it[1]}.toSet()
 val overlaps=all.filter{it[0]=="0" && it[1]!=trip[1] && it[1] !in cancelled &&
   it[7].trim().equals(vehicle,true) && kotlin.math.abs(java.time.Duration.between(start(it),at).toMinutes())<interval}
 require(overlaps.isEmpty()){"Conflit horaire · "+overlaps.joinToString{it[5]+" à "+it[6]}}
 val selected=occupied(h).map{it.toLong()}.sorted()
 require(selected.size<=capacity){"Capacité insuffisante pour "+selected.size+" voyageurs"}
 val change=selected.filter{it>capacity}
 return "Aucun conflit de départ dans les dossiers locaux\n"+
  "Sélection · "+selected.size+" sur "+capacity+" places\n"+
  if(change.isEmpty())"Numéros de siège compatibles" else "Réaffectation nécessaire · sièges "+change.joinToString()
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
      if(value.length<=100)fields=fields.toMutableList().apply{set(i,value)}
     },label={Text(field)},singleLine=true,maxLines=1,modifier=Modifier.fillMaxWidth().testTag("reviewField"+i))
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
