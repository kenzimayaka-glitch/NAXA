package cm.naxa.bootik

import org.junit.Assert.*
import org.junit.Test

class CandidateRefusalTest {
 private val a="10000000-0000-4000-8000-000000000001"
 private val b="10000000-0000-4000-8000-000000000002"

 @Test fun rejectOtherDeliveryReceiptsWithIdenticalQuantity(){
  fun check(id:String,qty:String="2.500000",reason:String="Colis percé")=
   matchesRefusalReceipt(a,"2.5","Colis percé",id,qty,reason)
  assertTrue(check(a))
  assertFalse(check(b))
  assertFalse(check(a,"2.500001"))
  assertFalse(check(a,reason="Colis absent"))
  assertFalse(check(a,"25E-1"))
 }

 @Test fun noSecondRefusalOnStaleReceiptOrLostRefresh(){
  assertTrue(canReportBootikRefusal(true,"3.000000",null,emptyList()))
  assertFalse(canReportBootikRefusal(true,"3.000000",a,emptyList()))
  assertFalse(canReportBootikRefusal(true,"3.000000",a,listOf(b)))
  assertFalse(canReportBootikRefusal(true,"3.000000",a,listOf(a,a)))
  assertTrue(canReportBootikRefusal(true,"0.500000",a,listOf(a)))
  assertFalse(canReportBootikRefusal(false,"0.500000",a,listOf(a)))
  assertFalse(canReportBootikRefusal(true,"0",a,listOf(a)))
 }

 @Test fun splitReceiptNeverRoundsBeyondRemainingStock(){
  assertEquals("0.5",bootikRefusedQuantity("0,500000","0.500000"))
  assertNull(bootikRefusedQuantity("0,500001","0.500000"))
  for(cap in listOf("NaN","1E9","-1","0.0000001","1.0000000"))
   assertNull(bootikRefusedQuantity("0.1",cap))
 }
}
