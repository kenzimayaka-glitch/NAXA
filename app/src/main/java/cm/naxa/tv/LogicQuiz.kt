package cm.naxa.tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import kotlin.random.Random

data class Puzzle(val prompt:String,val answer:Int,val choices:List<Int>)
fun puzzles(seed:Int):List<Puzzle>{
 val rng=Random(seed)
 return List(10){i->
  val a=rng.nextInt(2,20)
  val b=rng.nextInt(2,10)
  val (q,n)=when(i%5){
   0->"$a + ? = ${a+b}" to b
   1->"$a, ${a+b}, ${a+2*b}, ${a+3*b}, ?" to a+4*b
   2->"${a*b} ÷ $b = ?" to a
   3->"($a + $b) × 2 = ?" to (a+b)*2
   else->"$a × ? = ${a*b}" to b
  }
  Puzzle(q,n,listOf(n-1,n,n+1,n+2).shuffled(rng))
 }
}
@Composable fun LogicQuiz(t:TranslateTV){
 val seed=rememberSaveable{Random.nextInt()}
 val deck=remember(seed){puzzles(seed)}
 var answers by rememberSaveable{mutableStateOf(intArrayOf())}
 val index=answers.size
 val question=deck.getOrNull(index)
 if(question==null){
  val score=answers.indices.count{answers[it]==deck[it].answer}
  Text(t("Résultat","Score","النتيجة")+" $score / 10",Modifier.semantics{liveRegion=LiveRegionMode.Polite})
  deck.forEachIndexed{i,p->Text("\u2066${p.prompt} → ${p.answer}\u2069 "+t("Réponse donnée","Your answer","إجابتك")+" "+answers[i])}
 }else{
  Text(t("Solo · 1 point par bonne réponse","Solo · 1 point per correct answer","فردي · نقطة لكل إجابة صحيحة"))
  Text("${index+1} / 10 · \u2066${question.prompt}\u2069",Modifier.semantics{liveRegion=LiveRegionMode.Polite})
  question.choices.forEach{choice->Button(onClick={if(answers.size==index)answers=answers+choice}){Text(choice.toString())}}
 }
}