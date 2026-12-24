package cm.naxa.tv
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

fun lineWinner(board:String):Char?{
 require(board.length==9)
 return listOf("012","345","678","036","147","258","048","246").firstNotNullOfOrNull{line->
  val symbol=board[line.first().digitToInt()]
  symbol.takeIf{it!=' ' && line.all{index->board[index.digitToInt()]==symbol}}
 }
}
fun move(board:String,i:Int):String{
 require(lineWinner(board)==null && board[i]==' ')
 return board.replaceRange(i,i+1,if(board.count{it==' '}%2==1)"X" else "O")
}
data class Pairs(val cards:List<Int>,val found:Set<Int> = emptySet(),val open:List<Int> = emptyList(),val turns:Int=0){
 fun choose(i:Int):Pairs {
  require(open.size<2 && i in cards.indices && i !in found && i !in open)
  if(open.isEmpty())return copy(open=listOf(i))
  val pair=open+i
  return if(cards[open.first()]==cards[i])copy(found=found+pair,open=emptyList(),turns=turns+1)
  else copy(open=pair,turns=turns+1)
 }
}
@Composable fun Arcade(t:(String,String,String)->String){
 var game by remember{mutableIntStateOf(0)}
 if(game==0){
  TextButton(onClick={game=1}){Text(t("Morpion · duel local","Three in a row · local","ثلاثة في صف"))}
  TextButton(onClick={game=2}){Text(t("Mémoire · solo","Memory · solo","الذاكرة"))}
  return
 }
 var board by remember{mutableStateOf(" ".repeat(9))}
 var pairs by remember{mutableStateOf(Pairs(List(12){it%6+1}.shuffled()))}
 val win=lineWinner(board)
 val finished=if(game==1)win!=null||' ' !in board else pairs.found.size==12
 LaunchedEffect(pairs){if(pairs.open.size==2){delay(950);pairs=pairs.copy(open=emptyList())}}
 if(game==1){
  Text(when{
   win!=null->t("Victoire","Winner","الفائز")+" · "+win
   finished->t("Égalité","Draw","تعادل")
   else->t("Au tour de","Turn","الدور")+" "+if(board.count{it==' '}%2==1)"X" else "O"
  })
 }else Text((if(finished)t("Terminé","Complete","انتهى") else t("Essais","Turns","محاولات"))+" · "+pairs.turns)
 repeat(if(game==1)3 else 4){row->Row{
  repeat(3){col->
   val i=row*3+col
   val up=i in pairs.found || i in pairs.open
   val label=if(game==1)board[i].toString().ifBlank{(i+1).toString()} else if(up)pairs.cards[i].toString() else "?"
   OutlinedButton(onClick={if(game==1)board=move(board,i) else pairs=pairs.choose(i)},
    enabled=!finished && (if(game==1)board[i]==' ' else !up && pairs.open.size<2),
    modifier=Modifier.padding(2.dp).size(70.dp),contentPadding=PaddingValues(0.dp)){Text(label)}
  }
 }}
 TextButton(onClick={game=0}){Text(t("Retour aux jeux","Back to games","العودة للألعاب"))}
}