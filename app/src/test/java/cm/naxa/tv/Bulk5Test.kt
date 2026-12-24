package cm.naxa.tv
import org.junit.Test
import org.junit.Assert.*
class Bulk5Test{
 @Test fun lease(){
  assertTrue(validLease(10,5,20,30))
  assertFalse(validLease(20,5,20,30))
  assertFalse(validLease(20,5,30,20))
  assertFalse(validLease(4,5,30,30))
 }
 @Test fun standingsAfterCorrection(){
  val players=listOf("A","B","C")
  val result=mutableMapOf(("A" to "B") to 1,("B" to "C") to 0)
  assertEquals(Standing("A",1,3),standings(players,result).first())
  result["A" to "B"]=-1
  assertEquals(Standing("B",2,4),standings(players,result).first())
  result.clear()
  assertTrue(standings(players,result).all{it.played==0 && it.points==0})
 }
 @Test(expected=IllegalArgumentException::class) fun repeated(){
  standings(listOf("A","B"),mapOf(("A" to "B") to 1,("B" to "A") to 0))
 }
}