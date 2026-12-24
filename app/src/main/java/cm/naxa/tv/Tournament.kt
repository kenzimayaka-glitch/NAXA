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
@Composable fun Tournament(t:(String,String,String)->String){
 var open by remember{mutableStateOf(false)}
 var raw by remember{mutableStateOf("")}
 var rounds by remember{mutableStateOf(listOf<List<Pair<String,String>>>())}
 TextButton(onClick={open=!open}){Text("NAXA Play · "+t("Tournoi local","Local tournament","بطولة محلية"))}
 AnimatedVisibility(open){
 Column {
 Text(t("Toutes rondes · un nom par ligne","Round robin · one name per line","دوري · اسم في كل سطر"))
 OutlinedTextField(raw,{raw=it.take(1200);rounds=emptyList()})
 val names=raw.lines().map{it.trim()}.filter{it.isNotEmpty()}
 Button(enabled=names.size in 2..32 && names.distinct().size==names.size,onClick={rounds=schedule(names)}){Text(t("Créer le calendrier","Create fixtures","إنشاء الجدول"))}
 rounds.forEachIndexed{i,matches->Text(t("Ronde","Round","جولة")+" "+(i+1),color=MaterialTheme.colorScheme.primary);matches.forEach{Text(it.first+"  ×  "+it.second)}}
 }
 }
}