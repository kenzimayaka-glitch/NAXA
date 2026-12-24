package cm.naxa.tv
import kotlin.random.Random

data class Race(val pawns:List<List<Int>> = List(2){List(4){-1}},val side:Int=0,val sixes:Int=0,val die:Int=0){
 val winner get()=pawns.indexOfFirst{it.all{n->n==57}}
 fun choices():List<Int> = if(die==0 || winner>=0) emptyList() else pawns[side].indices.filter{
  val n=pawns[side][it]
  if(n<0)die==6 else n+die<=57
 }
 fun roll(n:Int):Race{
  require(n in 1..6&&die==0&&winner<0)
  val state=copy(die=n)
  return if((n==6&&sixes==2)||state.choices().isEmpty())copy(side=1-side,sixes=0) else state
 }
 fun move(i:Int):Race{
  require(i in choices())
  val from=pawns[side][i]
  val next=if(from<0)0 else from+die
  val target=(next+side*26)%52
  val updated=pawns.mapIndexed{player,row->row.mapIndexed{j,n->
   when{
    player==side&&j==i->next
    player!=side&&next<52&&n in 0..51&&target%13 !in listOf(0,8)&&(n+player*26)%52==target -> -1
    else->n
   }
  }}
  return Race(updated,if(die==6)side else 1-side,if(die==6)sixes+1 else 0)
 }
}
data class StackRow(val cards:List<Int>,val hidden:Int)
data class Patience(val rows:List<StackRow>,val stock:List<Int>,val waste:List<Int> = emptyList(),
 val bases:List<Int> = List(4){0},val cycles:Int=0,val count:Int=0){
 companion object{
  fun deal(seed:Int):Patience{
   val deck=(0..51).shuffled(Random(seed))
   return Patience(List(7){i->StackRow(deck.drop(i*(i+1)/2).take(i+1),i)},deck.drop(28))
  }
 }
 val won get()=bases.sum()==52
 fun draw():Patience{
  require(stock.isNotEmpty() || (cycles<2&&waste.isNotEmpty()))
  return if(stock.isEmpty())copy(stock=waste,waste=emptyList(),cycles=cycles+1,count=count+1)
  else copy(stock=stock.drop(1),waste=waste+stock.first(),count=count+1)
 }
 // Source -1 is the waste. Destination -1 sends one card to its foundation.
 fun move(src:Int,offset:Int,dst:Int):Patience{
  require(src in -1..6&&dst in -1..6&&(src!=dst||src==-1))
  val cards=if(src<0)listOf(waste.last()) else {
   val row=rows[src]
   require(offset in row.hidden..row.cards.lastIndex)
   row.cards.drop(offset)
  }
  val head=cards.first()
  val suit=head/13
  val nextRows=rows.toMutableList()
  val nextBases=bases.toMutableList()
  if(dst<0){
   require(cards.size==1&&head%13==bases[suit])
   nextBases[suit]++
  }else{
   val dest=rows[dst]
   val last=dest.cards.lastOrNull()
   require(if(last==null) head%13==12 else last%13==head%13+1 && (last/13 in 1..2)!=(suit in 1..2))
   nextRows[dst]=dest.copy(cards=dest.cards+cards)
  }
  if(src>=0){
   val remaining=rows[src].cards.take(offset)
   nextRows[src]=StackRow(remaining,minOf(rows[src].hidden,(remaining.size-1).coerceAtLeast(0)))
  }
  return copy(rows=nextRows,bases=nextBases,waste=if(src<0)waste.dropLast(1) else waste,count=count+1)
 }
}