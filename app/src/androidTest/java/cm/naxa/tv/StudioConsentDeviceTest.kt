package cm.naxa.tv

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import kotlinx.coroutines.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class StudioConsentDeviceTest {
 @get:Rule val ui=createComposeRule()
 private val live=StageEntry("live",true,true,true,false)
 private inner class Fake:StageRemote,StagePeer{
  var state:StageEntry?=live
  var reply=StageReply("own","answer")
  var duringOffer:()->Unit={}
  var duringReply:()->Unit={}
  var duringApply:()->Unit={}
  val events=mutableListOf<String>()
  override suspend fun current()=state
  override suspend fun publish(data:String):String{events+="sent";return "own"}
  override suspend fun poll():StageReply{duringReply();return reply}
  override suspend fun leave(ticket:String){events+="leave-"+ticket}
  override suspend fun offer(withVideo:Boolean):String{events+="offer-"+withVideo;duringOffer();return "offer"}
  override suspend fun answer(sdp:String){events+="applied";duringApply()}
  override fun healthy()=true
  override fun transmit(){events+="on"}
  override fun stop(){events+="stop"}
 }
 private fun denied(f:Fake,video:Boolean=true){
  val result=runCatching{runBlocking{withTimeout(2000){StageConnection(f,f,video).run(1){error("unexpected transmission")}}}}
  assertTrue(result.exceptionOrNull() is IllegalStateException)
  assertFalse("on" in f.events)
  assertEquals(1,f.events.count{it=="stop"})
 }
 @Test fun explicitChoiceWithoutAutomaticStart(){
  var choice:StageAction?=null
  ui.setContent{Column{StageConsent({fr,_,_->fr},false){choice=it}}}
  assertNull(choice)
  ui.onNodeWithText("Accepter avec vidéo").performClick()
  ui.runOnIdle{assertEquals(StageAction.ACCEPT_VIDEO,choice)}
  ui.onNodeWithText("Accepter l’invitation audio").performClick()
  ui.runOnIdle{assertEquals(StageAction.ACCEPT_AUDIO,choice)}
 }
 @Test fun responseLostRequiresVideoReceiptForSameRoom(){
  var calls=0
  fun run(rows:Map<String,StageEntry>)=reconcileStage("A",StageAction.ACCEPT_VIDEO,{calls++;throw java.io.IOException()},{rows}).second
  assertFalse(run(mapOf("B" to live)))
  assertFalse(run(mapOf("A" to live.copy(video=false))))
  assertTrue(run(mapOf("A" to live)))
  assertEquals(3,calls)
 }
 @Test fun noCaptureForRevokedMutedWaitingOrChangedMode(){
  for(state in listOf(null,live.copy(muted=true),live.copy(state="waiting"),live.copy(confirmed=false),live.copy(invited=false),live.copy(video=false))){
   val f=Fake();f.state=state;denied(f);assertEquals(listOf("stop"),f.events)
  }
 }
 @Test fun latePermissionOrOfferAfterWithdrawal(){
  val f=Fake();f.duringOffer={f.state=null};denied(f)
  assertEquals(listOf("offer-true","stop"),f.events)
 }
 @Test fun anotherGuestTicketNeverApplied(){
  val f=Fake();f.reply=StageReply("other","sdp");denied(f)
  assertEquals(listOf("offer-true","sent","stop","leave-own"),f.events)
 }
 @Test fun studioMuteWhileWaitingForAnswer(){
  val f=Fake();f.duringReply={f.state=live.copy(muted=true)};denied(f)
  assertFalse("applied" in f.events)
 }
 @Test fun revokedWhileApplyingAnswer(){
  val f=Fake();f.duringApply={f.state=null};denied(f)
  assertTrue("applied" in f.events)
 }
 @Test fun eachModeStopsAndClosesExactlyOnce(){
  for(mode in listOf(false,true)){
   val f=Fake();f.state=live.copy(video=mode)
   val connection=StageConnection(f,f,mode)
   runBlocking{connection.run(1){connection.close();connection.close()}}
   assertEquals(listOf("offer-"+mode,"sent","applied","on","stop","leave-own"),f.events)
  }
 }
 @Test fun studioWithdrawsDuringTransmission(){
  val f=Fake()
  val result=runCatching{runBlocking{withTimeout(2000){StageConnection(f,f,true).run(1){f.state=null}}}}
  assertTrue(result.exceptionOrNull() is IllegalStateException)
  assertEquals(listOf("on","stop","leave-own"),f.events.takeLast(3))
 }
}
