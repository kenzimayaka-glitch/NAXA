package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
class QuizTest{
 @Test fun decks(){
  repeat(100){seed->
   val deck=puzzles(seed)
   assertEquals(deck,puzzles(seed))
   assertEquals(10,deck.size)
   deck.forEach{q->assertEquals(4,q.choices.distinct().size);assertTrue(q.answer in q.choices)}
  }
 }
}