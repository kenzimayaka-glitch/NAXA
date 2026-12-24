package cm.naxa.finance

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

const val screenTitle="Recherche dans le journal"
val filterNames=listOf("Compte débit ou crédit","Pièce ou libellé","Axe analytique","Du AAAA-MM-JJ","Au AAAA-MM-JJ")
fun validFilters(f:List<String>):Boolean=f.drop(3).all{it.isEmpty()||dateOk(it)} && (f[3].isEmpty()||f[4].isEmpty()||f[3]<=f[4])
fun matches(r:List<String>,f:List<String>):Boolean{
 if(!validFilters(f))return false
 return (f[0].isEmpty() || f[0]==r[1] || f[0]==r[2]) && (r[0].contains(f[1],true)||r[7].contains(f[1],true)) && r[6].contains(f[2],true) && (f[3].isEmpty()||r[5]>=f[3]) && (f[4].isEmpty()||r[5].isNotBlank() && r[5]<=f[4])
}
fun report(items:List<List<String>>):String{
 val debit=items.fold(java.math.BigInteger.ZERO){a,r->a+r[3].toBigInteger()}
 val credit=items.fold(java.math.BigInteger.ZERO){a,r->a+r[4].toBigInteger()}
 return "${items.size} écritures · débit $debit XAF · crédit $credit XAF · non comptabilisé"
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