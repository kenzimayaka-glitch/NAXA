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

internal val reviewName="Valoriser le stock"
internal val reviewFields=listOf("Coût unitaire estimé en XAF")
internal val reviewHint="Estimation locale au coût saisi, sans ajustement du stock ni visa."
internal fun review(h:Journal,all:Journal,fields:Line):String{
 val cost=positive(fields.single().trim()).toBigInteger()
 val unit=h.first()[5]
 var units=h.first()[6].toBigInteger()
 val inTransit=mutableMapOf<String,java.math.BigInteger>()
 var count:String?=null
 for (r in h.drop(1)){
  when(r[0]){
   "5"->units+=r[3].toBigInteger()
   "1"->units-=r[3].toBigInteger()
   "2"->{units-=r[3].toBigInteger();inTransit[r[5]]=r[3].toBigInteger()}
   "4"->inTransit.remove(r[3])
   "3"->{
    val diff=r[3].toBigInteger()-units
    count="Inventaire "+r[4]+" · attendu "+units+" "+unit+" · compté "+r[3]+" "+unit+
     "\nÉcart à la date du comptage · "+diff+" "+unit+" · "+(diff*cost)+" XAF"
   }
  }
  require(units.signum()>=0){"Vérifiez les mouvements de stock"}
 }
 val pending=inTransit.values.fold(java.math.BigInteger.ZERO){total,n->total+n}
 return "Disponible · "+units+" "+unit+" · "+(cost*units)+" XAF"+
  "\nEn transit · "+pending+" "+unit+" · "+(cost*pending)+" XAF"+
  "\n"+(count?:"Aucun inventaire saisi")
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
