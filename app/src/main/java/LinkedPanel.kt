package cm.naxa.logistics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LinkedPanel(source:List<String>,active:Boolean,records:List<List<String>>,saving:Boolean,onSave:(List<String>)->Unit){
 val history=records.filter{it.take(2)==linkKey(source)}
 var open by rememberSaveable(source){mutableStateOf(false)}
 var details by rememberSaveable(source){mutableStateOf(false)}
 var form by rememberSaveable(source){mutableStateOf(ArrayList(history.firstOrNull()?.drop(5)?:List(prompts.size){""}))}
 Column(Modifier.fillMaxWidth().animateContentSize(),verticalArrangement=Arrangement.spacedBy(8.dp)){
  if(history.isNotEmpty()){
   Text(actionTitle,style=MaterialTheme.typography.titleMedium)
   Text(history.first()[4])
   TextButton(onClick={details=!details}){Text(if(details)"Masquer" else "Historique des versions ("+history.size+")")}
   if(details)history.forEach{entry->
    Text("V"+entry[2]+" · "+entry[3],style=MaterialTheme.typography.labelLarge)
    Text(entry[4])
    prompts.forEachIndexed{i,name->Text(name+" · "+entry[i+5])}
    HorizontalDivider()
   }
  }
  if(active){
   if(review(source.take(labels.size))==null)Text("Complétez le dossier avant de poursuivre.")
   else if(source[4]=="Inconnu")Text(actionHint)
   else{
    OutlinedButton(enabled=!saving,onClick={open=!open}){Text(if(open)"Replier" else actionTitle)}
    AnimatedVisibility(visible=open){
     Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
      Text(actionHint)
      prompts.forEachIndexed{i,name->
       OutlinedTextField(value=form[i],onValueChange={value->if(value.length<=100)form=ArrayList(form).apply{set(i,value)}},singleLine=true,label={Text(name)},modifier=Modifier.fillMaxWidth())
      }
      val v=form.map{it.trim()}
      val output=preview(source,v)
      if(output!=null)Text(output,style=MaterialTheme.typography.titleMedium)
      else if(v.none{it.isBlank()})Text("Vérifiez les valeurs et les dates.",color=MaterialTheme.colorScheme.error)
      Button(enabled=!saving && output!=null && history.firstOrNull()?.drop(5)!=v,onClick={onSave(v)}){Text("Conserver cette version locale")}
     }
    }
   }
  }
 }
}