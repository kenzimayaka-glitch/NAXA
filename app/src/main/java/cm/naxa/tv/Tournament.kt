package cm.naxa.tv
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.AnimatedVisibility

fun schedule(players:List<String>):List<List<Pair<String,String>>> {
 require(players.size in 2..32 && players.none{it.isBlank()} && players.distinct().size==players.size)
 val ring=players.toMutableList()
 if(ring.size%2==1)ring.add("")
 return List(ring.size-1){
    val matches=(0 until ring.size/2).map {ring[it] to ring[ring.lastIndex-it]}.filter{it.first!=""&&it.second!=""}
    ring.add(1,ring.removeAt(ring.lastIndex))
    matches
 }
}
data class Standing(val name:String,val played:Int,val points:Int)
fun standings(names:List<String>,results:Map<Pair<String,String>,Int>):List<Standing>{
 require(results.keys.all{it.first!=it.second && it.first in names && it.second in names})
 require(results.values.all{it in -1..1})
 require(results.keys.none{(it.second to it.first) in results})
 return names.map{player->
  val played=results.filterKeys{it.first==player || it.second==player}
  val points=played.entries.fold(0){sum,e->
   val outcome=if(e.key.first==player)e.value else -e.value
   sum+when(outcome){1->3;0->1;else->0}
  }
  Standing(player,played.size,points)
 }.sortedByDescending{it.points}
}
@Composable fun Tournament(t:(String,String,String)->String){
 var open by remember{mutableStateOf(false)}
 var raw by remember{mutableStateOf("")}
 val scores=remember{mutableStateMapOf<Pair<String,String>,Int>()}
 var page by remember{mutableIntStateOf(0)}
 var rounds by remember{mutableStateOf(listOf<List<Pair<String,String>>>())}
 TextButton(onClick={open=!open}){Text("NAXA Play · "+t("Tournoi local","Local tournament","بطولة محلية"))}
 AnimatedVisibility(open){
 Column {
 Text(t("Toutes rondes · un nom par ligne","Round robin · one name per line","دوري · اسم في كل سطر"))
 OutlinedTextField(raw,{scores.clear();page=0;raw=it.take(1200);rounds=emptyList()})
 val names=raw.lines().map{it.trim()}.filter{it.isNotEmpty()}
 Button(enabled=names.size in 2..32 && names.distinct().size==names.size,onClick={rounds=schedule(names)}){Text(t("Créer le calendrier","Create fixtures","إنشاء الجدول"))}
 if(rounds.isNotEmpty()){
 Text(t("Victoire 3 · nul 1 · défaite 0","Win 3 · draw 1 · loss 0","فوز ٣ · تعادل ١ · خسارة ٠"))
 Text(t("Ronde","Round","جولة")+" "+(page+1)+" / "+rounds.size)
 androidx.compose.foundation.layout.Row{
 TextButton(enabled=page>0,onClick={page--}){Text(t("Précédent","Previous","السابق"))}
 TextButton(enabled=page<rounds.lastIndex,onClick={page++}){Text(t("Suivant","Next","التالي"))}
 }
 rounds[page].forEach{match->
  Text(match.first+" × "+match.second)
  androidx.compose.foundation.layout.Row{
   listOf(1,0,-1).forEach{result->
    val label=when(result){1->"1";0->"=";else->"2"}
    FilterChip(selected=scores[match]==result,onClick={if(scores[match]==result)scores.remove(match) else scores[match]=result},label={Text(label)})
   }
  }
 }
 Text(if(scores.size==names.size*(names.size-1)/2)t("Résultat final","Final standings","النتيجة النهائية") else t("Classement provisoire","Live standings","ترتيب مؤقت"))
 val table=standings(names,scores)
 table.forEach{row->Text((table.indexOfFirst{it.points==row.points}+1).toString()+" · "+row.name+" · "+row.played+t(" joués"," played"," مباريات")+" · "+row.points+" pts")}
 }
 }
 }
}