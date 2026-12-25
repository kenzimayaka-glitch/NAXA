package cm.naxa.tv
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.delay
import kotlin.random.Random

typealias TranslateTV=(String,String,String)->String
fun gameLabels(t:TranslateTV)=listOf(t("Awalé","Oware","أوالي"),t("Bataille navale","Fleet duel","المعركة البحرية"),t("8 américain","Crazy Eights","ثمانيات"),"Ludo","Solitaire",t("Quiz de logique","Logic quiz","اختبار المنطق"),t("Culture générale","General knowledge","ثقافة عامة"),t("Afrique et Cameroun","Africa and Cameroon","أفريقيا والكاميرون"))
@Composable fun MatchScreen(game:Int,t:TranslateTV,leave:()->Unit){
 var edition by remember{mutableIntStateOf(0)}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
  TextButton(onClick=leave){Text(t("Retour aux jeux","Back to games","العودة للألعاب"))}
  Text(gameLabels(t)[game],style=MaterialTheme.typography.headlineMedium)
  key(game,edition){
   when(game){
    0->SeedGame(t)
    1->FleetGame(t)
    2->CardGame(t)
    3->RacePanel(t)
    4->PatiencePanel(t)
    5->LogicQuiz(t)
    6,7->EditorialQuiz(game,t)
   }
  }
  TextButton(onClick={edition++}){Text(t("Nouvelle manche","New round","جولة جديدة"))}
 }
}
@Composable private fun Outcome(result:Int,t:TranslateTV){
 Text(when{result>0->t("Victoire","You win","فوز");result<0->t("Défaite","You lose","خسارة");else->t("Égalité","Draw","تعادل")},style=MaterialTheme.typography.titleLarge)
}
@Composable private fun SeedGame(t:TranslateTV){
 var g by remember{mutableStateOf(Oware())}
 LaunchedEffect(g){if(!g.ended&&g.side==1){delay(620);g=g.sow(g.bot())}}
 Text(t("Jouez en bas. Nourrissez le camp vide. Prise de 2 ou 3 sauf famine. À 25, victoire. En cas de blocage ou répétition, chacun garde ses graines.","Play bottom row. Feed empty side. Capture 2 or 3 without starving. Win at 25. On blockage or repetition keep your seeds.","العب في الأسفل وأطعم الخصم. خذ ٢ أو ٣ دون تجويع. الفوز عند ٢٥. عند التكرار يحتفظ كل لاعب ببذوره."))
 Text(t("Vous · Robot","You · Bot","أنت · الحاسوب")+"   "+g.score.joinToString(" — "))
 Column(Modifier.horizontalScroll(rememberScrollState())){
  for(indices in listOf(11 downTo 6,0..5))Row{
   for(i in indices){
    val label=t("Case","Pit","حفرة")+" "+(i+1)+" · "+g.pits[i]
    OutlinedButton(onClick={g=g.sow(i)},enabled=g.side==0&&i in g.moves(),contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp).semantics{contentDescription=label}){Text(g.pits[i].toString(),color=MaterialTheme.colorScheme.onSurface)}
   }
  }
 }
 if(g.ended)Outcome(g.score[0]-g.score[1],t)
}
@Composable private fun FleetGame(t:TranslateTV){
 var g by remember{mutableStateOf(Naval(List(2){fleet(Random.Default)}))}
 var own by remember{mutableStateOf(false)}
 LaunchedEffect(g){if(!g.finished&&g.turn==1){delay(520);g=g.fire((0..99).filter{it !in g.shots[1]}.random())}}
 Text(t("Tirs alternés · ○ manqué · + touché · × coulé","Alternate shots · ○ miss · + hit · × sunk","بالتناوب · ○ خطأ · + إصابة · × غرق"))
 Text(t("Navires coulés","Ships sunk","سفن غارقة")+"   "+g.sunk(0)+" — "+g.sunk(1))
 TextButton(onClick={own=!own}){Text(if(own)t("Viser","Aim","تصويب") else t("Ma flotte","My fleet","أسطولي"))}
 val player=if(own)1 else 0
 Column(Modifier.horizontalScroll(rememberScrollState())){
  repeat(10){r->Row{
   repeat(10){c->
    val i=r*10+c
    val cell=('A'+c).toString()+(r+1)
    val mark=g.mark(player,i)
    val text=if(mark=="·"&&(own||g.finished)&&g.boards[1-player].any{i in it})"■" else if(mark=="·")cell else mark
    OutlinedButton(onClick={g=g.fire(i)},enabled=!own&&!g.finished&&g.turn==0&&i !in g.shots[0],modifier=Modifier.size(48.dp).semantics{contentDescription="$cell $text"},contentPadding=PaddingValues(0.dp)){
     Text(text,color=MaterialTheme.colorScheme.onSurface)
    }
   }
  }}
 }
 if(g.finished)Outcome(g.sunk(0)-g.sunk(1),t)
}
private val suits=listOf("♠","♥","♦","♣")
private fun face(card:Int)=listOf("A","2","3","4","5","6","7","8","9","10","J","Q","K")[card%13]+suits[card/13]
@Composable private fun CardGame(t:TranslateTV){
 var g by remember{mutableStateOf(Eights.deal())}
 var eight by remember{mutableStateOf<Int?>(null)}
 LaunchedEffect(g){if(g.turn==1&&!g.finished){delay(540);g=g.auto()}}
 Text(t("Même rang ou famille. Le 8 choisit la famille. Sans coup, piochez puis passez. Main vide gagnante.","Match rank or suit. Eight selects suit. If stuck, draw and pass. Empty hand wins.","طابق القيمة أو النوع. الثمانية تحدد النوع. اسحب ومرر عند التعذر. أفرغ يدك للفوز."))
 Text(t("Robot","Bot","الحاسوب")+" · "+g.hands[1].size)
 Text(face(g.table.last())+"   →   "+suits[g.suit],style=MaterialTheme.typography.headlineLarge)
 if(g.finished){
  Text(g.penalty(0).toString()+" — "+g.penalty(1))
  Outcome(g.penalty(1)-g.penalty(0),t)
 }else if(eight!=null){
  Row{suits.forEachIndexed{i,s->Button(onClick={g=g.play(requireNotNull(eight),i);eight=null},contentPadding=PaddingValues(0.dp)){Text(s)}}}
 }else{
  g.hands[0].chunked(4).forEach{row->Row(Modifier.horizontalScroll(rememberScrollState())){
   row.forEach{card->OutlinedButton(enabled=g.turn==0&&card in g.moves(),onClick={if(card%13==7)eight=card else g=g.play(card)},contentPadding=PaddingValues(4.dp)){Text(face(card),color=MaterialTheme.colorScheme.onSurface)}}
  }}
  if(g.turn==0&&g.moves().isEmpty())Button(onClick={g=g.draw()}){Text(t("Piocher ou passer","Draw or pass","سحب أو تمرير"))}
 }
}