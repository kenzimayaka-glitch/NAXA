package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
import kotlin.random.Random
class Bulk8Test{
 @Test fun entry(){
  assertEquals(1,Race().roll(2).side)
  val start=Race().roll(6).move(0)
  assertEquals(0,start.pawns[0][0])
  assertEquals(1,start.roll(6).move(0).roll(6).side)
 }
 @Test fun capture(){
  fun play(n:Int)=Race(listOf(listOf(n,57,57,57),listOf(n+27,-1,-1,-1))).roll(1).move(0)
  assertEquals(-1,play(4).pawns[1][0])
  assertEquals(34,play(7).pawns[1][0])
 }
 @Test fun finish(){
  val race=Race(listOf(listOf(56,57,57,57),List(4){-1}))
  assertEquals(-1,race.roll(2).winner)
  assertEquals(0,race.roll(1).move(0).winner)
 }
 @Test fun fullRounds(){
  repeat(40){seed->
   val rng=Random(seed);var g=Race();var i=0
   while(g.winner<0){
    assertTrue(i++<3000)
    g=g.roll(rng.nextInt(1,7))
    if(g.die!=0)g=g.move(g.choices().random(rng))
   }
  }
 }
 @Test fun decks(){
  repeat(30){seed->
   var g=Patience.deal(seed)
   assertEquals((0..51).toList(),(g.rows.flatMap{it.cards}+g.stock).sorted())
   assertTrue(runCatching{g.move(6,0,1)}.isFailure)
   repeat(74){g=g.draw()}
   assertTrue(runCatching{g.draw()}.isFailure)
  }
 }
 @Test fun revealAndWin(){
  val rows=MutableList(7){StackRow(emptyList(),0)}
  rows[0]=StackRow(listOf(2,17),1);rows[1]=StackRow(listOf(5),0)
  val g=Patience(rows,emptyList())
  assertEquals(0,g.move(0,1,1).rows[0].hidden)
  assertTrue(runCatching{g.move(0,1,2)}.isFailure)
  assertTrue(Patience(rows,emptyList(),listOf(51),listOf(13,13,13,12)).move(-1,0,-1).won)
 }
}