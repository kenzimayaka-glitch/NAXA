package cm.naxa.tv
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

@Composable fun RacePanel(t:TranslateTV){
 var state by remember{mutableStateOf(Race())}
 var last by remember{mutableIntStateOf(0)}
 var duo by remember{mutableStateOf(false)}
 val bot=!duo&&state.side==1
 val names=listOf(t("Jaune","Yellow","أصفر"),t("Bleu","Blue","أزرق"))
 fun roll(){last=Random.nextInt(1,7);state=state.roll(last)}
 LaunchedEffect(state,duo){
  if(bot&&state.winner<0){
   delay(580)
   if(state.die==0)roll() else state=state.move(state.choices().maxBy{state.pawns[1][it]})
  }
 }
 if(last==0)FilterChip(selected=duo,onClick={duo=!duo},label={Text(t("Duel local","Local duel","مباراة محلية"))})
 Text(t("Un 6 pour sortir et rejouer. Le troisième 6 passe la main. Étoiles protégées, arrivée exacte à 57.","Roll 6 to enter and play again. Third six skips. Stars are safe. Finish exactly at 57.","٦ للخروج وإعادة اللعب. الثالثة تمرر الدور. النجوم آمنة. النهاية عند ٥٧ بالضبط."))
 val colors=listOf(Color(0xFFF9D923),Color(0xFF58B9FF))
 Canvas(Modifier.fillMaxWidth().aspectRatio(1f).background(Color(0xFF111B35))){
  val u=size.minDimension/100f
  fun point(i:Int,r:Float):Offset{
   val angle=i*2*PI/52-PI/2
   return center+Offset(cos(angle).toFloat()*r*u,sin(angle).toFloat()*r*u)
  }
  repeat(52){i->
   drawCircle(Color(0xFF52617D),2.4f*u,point(i,46f))
   if(i%13 in listOf(0,8)){
    repeat(4){j->
     val a=j*PI/4
     val d=Offset(cos(a).toFloat(),sin(a).toFloat())*1.75f*u
     drawLine(Color.White,point(i,46f)-d,point(i,46f)+d,u*.45f)
    }
   }
  }
  state.pawns.forEachIndexed{side,row->
   repeat(6){j->drawCircle(colors[side].copy(alpha=.32f),2.6f*u,point(side*26,39f-j*6f))}
   row.forEachIndexed{i,n->
    val pos=when{
     n<0->Offset((if(side==0)24f else 76f)*u,(37+i*8)*u)
     n<52->point(n+side*26,46f)
     else->point(side*26,39f-(n-52)*6f)
    }
    val at=pos+Offset(if(i%2==0)-u else u,if(i<2)-u else u)
    drawCircle(Color.Black,1.95f*u,at);drawCircle(colors[side],1.55f*u,at)
   }
  }
 }
 state.pawns.forEachIndexed{i,row->Text(names[i]+" · "+row.joinToString(" / "){if(it<0)"–" else it.toString()})}
 if(state.winner>=0)Text(t("Victoire","Winner","فوز")+" · "+names[state.winner])
 else{
  Text(names[state.side]+" · "+t("Dé","Die","نرد")+" "+last)
  Button(enabled=!bot&&state.die==0,onClick={roll()}){Text(t("Lancer","Roll","ارمِ"))}
  Row(Modifier.horizontalScroll(rememberScrollState())){
   repeat(4){i->OutlinedButton(enabled=!bot&&i in state.choices(),onClick={state=state.move(i)}){Text((i+1).toString())}}
  }
 }
}
private fun label8(n:Int)=listOf("A","2","3","4","5","6","7","8","9","10","J","Q","K")[n%13]+listOf("♠","♥","♦","♣")[n/13]
@Composable fun PatiencePanel(t:TranslateTV){
 var game by remember{mutableStateOf(Patience.deal(Random.nextInt()))}
 var selection by remember{mutableStateOf<Pair<Int,Int>?>(null)}
 var invalid by remember{mutableStateOf(false)}
 val history=remember{mutableStateListOf<Patience>()}
 fun applyMove(next:Patience){
  history.add(game);game=next;selection=null;invalid=false
 }
 fun send(to:Int){
  val from=selection?:return
  runCatching{game.move(from.first,from.second,to)}.onSuccess{applyMove(it)}.onFailure{invalid=true;selection=null}
 }
 Text(t("Pioche 1 · 3 passages. Alternez les couleurs en descendant. Sélectionnez une carte puis sa destination.","Draw one · 3 passes. Descend in alternating colours. Pick a card then its destination.","اسحب واحدة · ٣ دورات. رتّب تنازلياً بلونين متناوبين. اختر ورقة ثم وجهتها."))
 Text(t("Coups","Moves","حركات")+" "+game.count+" · "+game.bases.mapIndexed{i,n->listOf("♠","♥","♦","♣")[i]+n}.joinToString(" "))
 if(game.won)Text(t("Victoire","You win","فوز"))
 if(invalid)Text(t("Coup impossible","Invalid move","حركة غير ممكنة"))
 Row(Modifier.horizontalScroll(rememberScrollState())){
  Button(enabled=game.stock.isNotEmpty()||(game.cycles<2&&game.waste.isNotEmpty()),onClick={applyMove(game.draw())}){Text(t("Pioche","Stock","سحب")+" "+game.stock.size)}
  game.waste.lastOrNull()?.let{n->FilterChip(selected=selection?.first==-1,onClick={selection=if(selection?.first==-1)null else -1 to 0},label={Text(label8(n))})}
  TextButton(enabled=selection!=null,onClick={send(-1)}){Text(t("Fondation","Foundation","الأساس"))}
 }
 game.rows.forEachIndexed{i,row->
  Row(Modifier.horizontalScroll(rememberScrollState())){
   OutlinedButton(enabled=selection!=null,onClick={send(i)}){Text("→ "+(i+1)+" · "+row.hidden)}
   row.cards.drop(row.hidden).forEachIndexed{j,card->
    val pair=i to (row.hidden+j)
    FilterChip(selected=selection==pair,onClick={if(selection==null)selection=pair else if(selection==pair)selection=null else if(selection?.first==i)selection=pair else send(i)},label={Text(label8(card))})
   }
  }
 }
 TextButton(enabled=history.isNotEmpty(),onClick={game=history.removeAt(history.lastIndex);selection=null;invalid=false}){Text(t("Annuler le coup","Undo","تراجع"))}
}