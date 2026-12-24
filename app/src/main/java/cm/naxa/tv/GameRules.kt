package cm.naxa.tv
import kotlin.random.Random

data class Oware(val pits:List<Int> = List(12){4},val score:List<Int> = listOf(0,0),
 val side:Int=0,val previous:Set<List<Int>> = emptySet(),val ended:Boolean=false){
 fun moves():List<Int>{
  if(ended)return emptyList()
  val feed=pits.indices.none{it/6!=side && pits[it]>0}
  return pits.indices.filter{it/6==side&&pits[it]>0&&(!feed||it%6+pits[it]>=6)}
 }
 fun sow(i:Int):Oware{
  require(i in moves())
  val board=pits.toMutableList()
  val points=score.toMutableList()
  var last=i
  board[i]=0
  repeat(pits[i]){
   do{last=(last+1)%12}while(last==i)
   board[last]++
  }
  val taken=mutableListOf<Int>()
  while(last/6!=side && board[last] in 2..3){
   taken.add(last);last=(last+11)%12
  }
  if(board.indices.any{it/6!=side&&board[it]>0&&it !in taken}){
   for(k in taken){points[side]+=board[k];board[k]=0}
  }
  val seen=if(points==score)previous+setOf(pits+side) else emptySet()
  val next=Oware(board,points,1-side,seen)
  if(points.any{it>=25})return next.copy(ended=true)
  if(next.moves().isEmpty() || (board+next.side) in seen){
   board.forEachIndexed{k,n->points[k/6]+=n}
   return next.copy(pits=List(12){0},ended=true)
  }
  return next
 }
 fun bot():Int=moves().maxBy{val n=sow(it);n.score[side]-n.score[1-side]}
}

fun fleet(random:Random):List<Set<Int>>{
 val ships=mutableListOf<Set<Int>>()
 for(size in listOf(5,4,3,3,2)){
  val options=(0..99).flatMap{start->listOf(1,10).mapNotNull{step->
   val end=start+(size-1)*step
   if(end>=100 || (step==1 && start/10!=end/10))null
   else (0 until size).map{start+it*step}.toSet()
  }}.filter{ship->ships.none{it.intersect(ship).isNotEmpty()}}
  ships.add(options.random(random))
 }
 return ships
}
data class Naval(val boards:List<List<Set<Int>>>,val shots:List<Set<Int>> = listOf(emptySet(),emptySet()),val turn:Int=0){
 fun sunk(player:Int)=boards[1-player].count{shots[player].containsAll(it)}
 val finished get()=sunk(0)==5||sunk(1)==5
 fun fire(at:Int):Naval{
  require(!finished && at in 0..99 && at !in shots[turn])
  return copy(shots=shots.mapIndexed{i,s->if(i==turn)s+at else s},turn=1-turn)
 }
 fun mark(player:Int,at:Int):String{
  if(at !in shots[player])return "·"
  val ship=boards[1-player].find{at in it}?:return "○"
  return if(shots[player].containsAll(ship))"×" else "+"
 }
}

data class Eights(val hands:List<List<Int>>,val pile:List<Int>,val table:List<Int>,val suit:Int,val turn:Int=0,val passes:Int=0){
 val finished get()=hands.any{it.isEmpty()}||passes==2
 fun moves()=if(finished)emptyList() else hands[turn].filter{it%13==7||it/13==suit||it%13==table.last()%13}
 fun play(card:Int,chosen:Int=card/13):Eights{
  require(card in moves()&&chosen in 0..3 && (card%13==7||chosen==card/13))
  return copy(hands=hands.mapIndexed{i,h->if(i==turn)h-card else h},table=table+card,suit=chosen,turn=1-turn,passes=0)
 }
 fun draw(random:Random=Random.Default):Eights{
  require(!finished&&moves().isEmpty())
  if(pile.isEmpty()&&table.size>1)return copy(pile=table.dropLast(1).shuffled(random),table=table.takeLast(1)).draw(random)
  if(pile.isEmpty())return copy(turn=1-turn,passes=passes+1)
  return copy(hands=hands.mapIndexed{i,h->if(i==turn)h+pile.first() else h},pile=pile.drop(1),turn=1-turn,passes=0)
 }
 fun auto(random:Random=Random.Default):Eights{
  val card=moves().firstOrNull()?:return draw(random)
  return play(card,if(card%13==7)(0..3).maxBy{s->hands[turn].count{it/13==s}} else card/13)
 }
 fun penalty(i:Int)=hands[i].sumOf{card->if(card%13==7)50 else minOf(card%13+1,10)}
 companion object{
  fun deal(random:Random=Random.Default):Eights{
   val cards=(0..51).shuffled(random)
   return Eights(listOf(cards.take(7),cards.drop(7).take(7)),cards.drop(15),listOf(cards[14]),cards[14]/13)
  }
 }
}