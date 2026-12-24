package cm.naxa.tv
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

data class Tile(val a:Int,val b:Int){
 fun flip()=Tile(b,a)
 override fun toString()="[$a | $b]"
}
val doubleSix=(0..6).flatMap{a->(a..6).map{b->Tile(a,b)}}
data class Domino(
 val hands:List<List<Tile>>,val pile:List<Tile>,val chain:List<Tile> = emptyList(),
 val turn:Int=0,val passes:Int=0
){
 val done get()=hands.any{it.isEmpty()}||passes>=2
 fun score(i:Int)=hands[i].sumOf{it.a+it.b}
 fun legal(tile:Tile,left:Boolean):Boolean{
    if(done||tile !in hands[turn])return false
    if(chain.isEmpty())return true
    val end=if(left)chain.first().a else chain.last().b
    return tile.a==end||tile.b==end
 }
 fun put(tile:Tile,left:Boolean):Domino{
    require(legal(tile,left))
    val oriented=when{
      chain.isEmpty()->tile
      left->if(tile.b==chain.first().a)tile else tile.flip()
      else->if(tile.a==chain.last().b)tile else tile.flip()
    }
    return copy(hands=hands.mapIndexed{i,h->if(i==turn)h-tile else h},
      chain=if(left)listOf(oriented)+chain else chain+oriented,turn=1-turn,passes=0)
 }
 fun moves()=hands[turn].flatMap{t->listOf(true,false).filter{legal(t,it)}.map{t to it}}
 fun draw():Domino{
    require(!done&&moves().isEmpty())
    if(pile.isEmpty())return copy(turn=1-turn,passes=passes+1)
    return copy(hands=hands.mapIndexed{i,h->if(i==turn)h+pile.first() else h},pile=pile.drop(1))
 }
 fun auto():Domino{
    val move=moves().maxByOrNull{it.first.a+it.first.b}?:return draw()
    return put(move.first,move.second)
 }
 companion object{
    fun start(deck:List<Tile> = doubleSix.shuffled()):Domino{
      require(deck.size==28&&deck.toSet()==doubleSix.toSet())
      return Domino(listOf(deck.take(7),deck.drop(7).take(7)),deck.drop(14))
    }
 }
}
@Composable fun Dominos(t:(String,String,String)->String){
 var game by remember{mutableStateOf<Domino?>(null)}
 val g=game
 if(g==null){Button(onClick={game=Domino.start()}){Text(t("Dominos · solo","Dominoes · solo","دومينو فردي"))};return}
 LaunchedEffect(g){if(!g.done && g.turn==1){delay(500);game=g.auto()}}
 Text(t("Pioche obligatoire · une manche","Draw until playable · one round","اسحب حتى تتمكن من اللعب · جولة واحدة"))
 Text(t("Adversaire","Opponent","الخصم")+"  "+g.hands[1].size+"    "+t("Pioche","Stock","المخزون")+"  "+g.pile.size)
 LazyRow{items(g.chain){Text(it.toString(),Modifier.padding(4.dp),color=MaterialTheme.colorScheme.primary)}}
 when{
  g.done->{
   val result=when{
    g.hands[0].isEmpty()->-1
    g.hands[1].isEmpty()->1
    else->g.score(0).compareTo(g.score(1))
   }
   Text(when(result){-1->t("Victoire","You win","فوز");1->t("Défaite","You lose","خسارة");else->t("Égalité","Draw","تعادل")}+" · "+g.score(0)+" / "+g.score(1))
  }
  g.turn==1->LinearProgressIndicator()
  else->{
   LazyRow{items(g.hands[0]){tile->Column(Modifier.padding(4.dp)){
    Text(tile.toString())
    TextButton(enabled=g.legal(tile,true),onClick={game=g.put(tile,true)}){Text(t("Début","Start","البداية"))}
    TextButton(enabled=g.legal(tile,false),onClick={game=g.put(tile,false)}){Text(t("Fin","End","النهاية"))}
   }}}
   if(g.moves().isEmpty())Button(onClick={game=g.draw()}){Text(if(g.pile.isEmpty())t("Passer","Pass","تمرير") else t("Piocher","Draw","اسحب"))}
  }
 }
 TextButton(onClick={game=null}){Text(t("Quitter la manche","Leave round","مغادرة الجولة"))}
}