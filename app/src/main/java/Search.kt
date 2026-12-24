package cm.naxa.logistics

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.*
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag

const val screenTitle="Recherche · Expéditions"
val filterNames=listOf("Origine","Destination ou service")
fun validFilters(f:List<String>):Boolean=f.size==filterNames.size
fun matches(r:List<String>,f:List<String>):Boolean{
 if(!validFilters(f))return false
 return r[0].contains(f[0],true) && (r[1].contains(f[1],true)||r[3].contains(f[1],true))
}
fun report(items:List<List<String>>):String{
 val unknown=items.count{it[4]=="Inconnu"}
 val weight=items.filter{it[4]!="Inconnu"}.fold(java.math.BigDecimal.ZERO){a,r->a+r[4].replace(",",".").toBigDecimal()}
 return "${items.size} demandes · $weight kg connus · $unknown poids à préciser"
}
@Composable
fun SearchPage(rows:List<List<String>>,go:(List<String>)->Unit){
 var filters by rememberSaveable{mutableStateOf(ArrayList(List(filterNames.size){""}))}
 val f=filters.map{it.trim()}
 val result=current(rows).filter{matches(it,f)}
 LazyColumn(Modifier.fillMaxSize().testTag("results"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{Text(screenTitle,style=MaterialTheme.typography.headlineSmall)}
  items(filterNames.size){index->
   OutlinedTextField(value=filters[index],onValueChange={value->if(value.length<=90)filters=ArrayList(filters).apply{set(index,value)}},label={Text(filterNames[index])},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("query"+index))
  }
  item{
   TextButton(onClick={filters=ArrayList(List(filterNames.size){""})}){Text("Effacer les filtres")}
   Column(Modifier.fillMaxWidth().animateContentSize()){
    Text(if(!validFilters(f))"Période invalide" else if(result.isEmpty())"Aucun résultat" else report(result),modifier=Modifier.testTag("summary"),style=MaterialTheme.typography.titleMedium)
    Text("Brouillons locaux · dernière version uniquement",style=MaterialTheme.typography.bodySmall)
   }
  }
  items(result,key={it[labels.size]}){r->
   Column(Modifier.fillMaxWidth().clickable{go(r)}.padding(vertical=12.dp)){
    Text(r.take(3).joinToString(" · "),style=MaterialTheme.typography.titleMedium)
    Text(display(r))
    Text(r.last(),style=MaterialTheme.typography.bodySmall)
    HorizontalDivider()
   }
  }
 }
}