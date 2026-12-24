package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
class Bulk6Test {
 @Test fun reminderWindow(){
  val p=Plan("1","reminder","A",500000,600000,"scheduled","")
  assertFalse(p.due(199999));assertTrue(p.due(200000));assertTrue(p.due(500000));assertFalse(p.due(600000))
  assertFalse(p.copy(state="withdrawn").due(500000))
  assertFalse(p.copy(kind="record").due(500000))
 }
 @Test fun solo(){
  for(seed in listOf(1,2,100,501)){
   val g=puzzle(seed)
   assertEquals(81,g.size);assertTrue(0 in g);assertEquals(1,sudokuCount(g));assertEquals(g,puzzle(seed))
  }
 }
 @Test fun duplicate(){assertEquals(0,sudokuCount(List(81){1}))}
}