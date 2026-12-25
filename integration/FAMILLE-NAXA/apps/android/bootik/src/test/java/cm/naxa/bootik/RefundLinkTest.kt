package cm.naxa.bootik

import org.junit.Assert.*
import org.junit.Test

class RefundLinkTest {
 private fun id(n:Int)="00000000-0000-4000-8000-"+n.toString().padStart(12,'0')
 private fun request(site:Int=3,movement:Int=6)=refundLinkId(id(1),id(2),id(site),id(4),id(5),id(movement))

 @Test fun sameCashMovementAfterRestart(){
  val original=request()
  assertEquals(original,refundLinkId(id(1),id(2),id(3),id(4),id(5),id(6)))
  assertNotEquals(original,request(site=7))
  assertNotEquals(original,request(movement=8))
 }
 @Test fun partialRefundChecksRemainingAmount(){
  assertTrue(canLinkRefund("1600","600"))
  assertTrue(canLinkRefund("1000","1000"))
  assertFalse(canLinkRefund("1000","1001"))
  assertFalse(canLinkRefund("0","1"))
  assertFalse(canLinkRefund("1000","0"))
  assertFalse(canLinkRefund("1000","600.5"))
 }
}
