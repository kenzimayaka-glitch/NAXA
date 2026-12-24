package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
class DominoTest {
 @Test fun simulations(){
  repeat(120){seed->
    var g=Domino.start(doubleSix.shuffled(kotlin.random.Random(seed)))
    var n=0
    while(!g.done){
     assertTrue(++n<100)
     g=g.auto()
     assertTrue(g.chain.zipWithNext().all{it.first.b==it.second.a})
     assertEquals(doubleSix.toSet(),(g.hands.flatten()+g.chain+g.pile).map{if(it.a>it.b)it.flip() else it}.toSet())
     assertEquals(28,g.hands.flatten().size+g.chain.size+g.pile.size)
    }
  }
 }
 @Test(expected=IllegalArgumentException::class) fun cheating(){Domino.start(doubleSix).put(Tile(6,6),true)}
 @Test(expected=IllegalArgumentException::class) fun drawWhenPlayable(){Domino.start().draw()}
 @Test fun blocked(){
 val g=Domino(listOf(listOf(Tile(1,2)),listOf(Tile(3,4))),emptyList(),listOf(Tile(6,6)))
 assertTrue(g.draw().draw().done)
 }
}