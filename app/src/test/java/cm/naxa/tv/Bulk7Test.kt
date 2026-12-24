package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
import kotlin.random.Random
class Bulk7Test{
 @Test fun feeding(){
  val game=Oware(listOf(1,0,0,0,0,1,0,0,0,0,0,0),listOf(23,23))
  assertEquals(listOf(5),game.moves())
  assertTrue(runCatching{game.sow(0)}.isFailure)
 }
 @Test fun noStarvation(){
  val g=Oware(listOf(1,0,0,0,0,1,1,0,0,0,0,0),listOf(23,22)).sow(5)
  assertEquals(2,g.pits[6]);assertEquals(23,g.score.first())
 }
 @Test fun noStarvationAtBlockage(){
  val g=Oware(listOf(0,0,0,0,0,1,1,0,0,0,0,0),listOf(23,23)).sow(5)
  assertTrue(g.ended)
  assertEquals(listOf(23,25),g.score)
  assertEquals(0,g.pits.sum())
 }
 @Test fun seeds(){
  repeat(32){seed->
   var game=Oware();val rand=Random(seed)
   var count=0
   while(!game.ended){
    assertTrue(++count<3000)
    game=game.sow(if(game.side==0)game.moves().random(rand) else game.bot())
    assertEquals(48,game.pits.sum()+game.score.sum())
   }
  }
 }
 @Test fun fleets(){
  repeat(30){seed->
   val r=Random(seed)
   var g=Naval(List(2){fleet(r)})
   for(board in g.boards){
    assertEquals(listOf(5,4,3,3,2),board.map{it.size})
    assertEquals(17,board.flatten().distinct().size)
    assertTrue(board.flatten().all{it in 0..99})
   }
   val cells=g.boards[1].flatten()
   for((i,n) in cells.withIndex()){
    g=g.fire(n);if(!g.finished)g=g.fire(i)
   }
   assertEquals(5,g.sunk(0));assertTrue(g.finished)
   assertTrue(runCatching{g.fire(99)}.isFailure)
  }
 }
 @Test fun eight(){
  val g=Eights(listOf(listOf(7,20),listOf(2)),emptyList(),listOf(5),0)
  assertEquals(3,g.play(7,3).suit)
  assertTrue(runCatching{g.play(2)}.isFailure)
 }
 @Test fun deck(){
  repeat(64){seed->
   val r=Random(seed)
   var g=Eights.deal(r)
   var turn=0
   while(!g.finished){
    assertTrue(++turn<2000)
    g=g.auto(r)
    assertEquals((0..51).toList(),(g.pile+g.table+g.hands.flatten()).sorted())
   }
  }
 }
}