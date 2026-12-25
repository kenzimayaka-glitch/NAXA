package cm.naxa.tv

import org.junit.Test
import org.junit.Assert.*

class StageQueueTest {
 private val offer=StageEntry("waiting",true,false,false,true)
 private val accepted=offer.copy(confirmed=true)
 @Test fun lateAcknowledgementDoesNotReplay(){
  var count=0
  val (fresh,ok)=reconcileStage("A",StageAction.REQUEST,{count++;throw java.io.IOException()},{mapOf("A" to offer)})
  assertTrue(ok)
  assertTrue(fresh.getValue("A").canAccept)
  assertEquals(1,count)
 }
 @Test fun audioConsentRequiresMatchingRoomAndMode(){
  fun check(fresh:Map<String,StageEntry>)=reconcileStage("A",StageAction.ACCEPT_AUDIO,{},{fresh}).second
  assertFalse(check(mapOf("B" to accepted)))
  assertFalse(check(mapOf("A" to accepted.copy(video=true))))
  assertFalse(check(mapOf("A" to offer)))
  assertFalse(check(mapOf("A" to accepted.copy(state="closed"))))
  assertTrue(check(mapOf("A" to accepted.copy(state="live"))))
  assertFalse(accepted.canAccept)
 }
 @Test fun withdrawalRequiresDisappearance(){
  assertFalse(reconcileStage("A",StageAction.WITHDRAW,{},{mapOf("A" to offer)}).second)
  assertTrue(reconcileStage("A",StageAction.WITHDRAW,{},{mapOf("B" to offer)}).second)
 }
 @Test(expected=java.io.IOException::class) fun readFailureIsNotAnEmptyQueue(){
  reconcileStage("A",StageAction.WITHDRAW,{},{throw java.io.IOException()})
 }
}
