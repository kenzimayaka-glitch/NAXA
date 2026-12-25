package cm.naxa.zipple

import org.junit.Assert.*
import org.junit.Test

class KitchenReceiptTest {
 @Test fun handoffRequiresAnExplicitBooleanGrant(){
  for(flag in listOf(null,false,"true",1))assertNull(stationTransition("ready","ready",flag))
  assertEquals("served",stationTransition("ready","preparing",true))
  assertEquals("ready",stationTransition("preparing","preparing",false))
  assertEquals("preparing",stationTransition("received","received",null))
  for(s in listOf("cancelled","served",""))assertNull(stationTransition("received",s,true))
 }

 @Test fun anotherCourseMayStillBeCooking(){
  assertTrue(stationConfirmed("ready","preparing",listOf("ready")))
  assertTrue(stationConfirmed("served","preparing",listOf("served")))
  assertTrue(stationConfirmed("served","served",emptyList()))
  assertFalse(stationConfirmed("ready","preparing",listOf("preparing")))
 }

 @Test fun disappearingAndDuplicateLinesAreNotReceipts(){
  assertFalse(stationConfirmed("ready","ready",emptyList()))
  assertFalse(stationConfirmed("served","ready",emptyList()))
  assertFalse(stationConfirmed("served","ready",listOf("served","served")))
  for(response in listOf(null,true,"cancelled","unknown"))
   assertFalse(stationConfirmed("ready",response,listOf("ready")))
 }
}
