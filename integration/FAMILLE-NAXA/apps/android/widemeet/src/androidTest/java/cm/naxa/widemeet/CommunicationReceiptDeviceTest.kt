package cm.naxa.widemeet

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Test
import org.junit.Assert.*
import java.io.IOException

class CommunicationReceiptDeviceTest{
 private val message=JSONObject().put("message_id","id").put("peer_id","peer").put("body","hello")
 private fun row()=JSONObject().put("id","id").put("sender_id","me").put("body","hello")
 private fun thread(vararg rows:JSONObject)=JSONObject().put("items",JSONArray(rows.toList()))

 @Test fun lostReplyAndReadFailureNeverCauseSecondSend()=runBlocking{
  val calls=mutableListOf<String>()
  var reads=0
  val remote:suspend(String,JSONObject)->JSONObject={action,payload->
   calls+=action
   if(action=="send")throw IOException()
   check(payload.getString("peer_id")=="peer")
   if(++reads==1)throw IOException()
   thread(row())
  }
  assertTrue(runCatching{confirmedPrivateMessage("me","peer",message,true,remote)}.isFailure)
  assertEquals(1,confirmedPrivateMessage("me","peer",message,false,remote).size)
  assertEquals(listOf("send","thread","thread"),calls)
 }
 @Test fun wrongRecipientSenderOrDuplicateReceiptIsNeverConfirmed()=runBlocking{
  for(receipt in listOf(thread(row(),row()),thread(row().put("sender_id","peer")),thread(row().put("id","other")),
   thread(row().put("body","other")),thread(row().put("reply_to","unknown")),thread(row(),row().put("sender_id","other")))){
   assertTrue(runCatching{confirmedPrivateMessage("me","peer",message,false){_,_->receipt}}.isFailure)
  }
  var requests=0
  assertTrue(runCatching{confirmedPrivateMessage("me","other",message,true){_,_->requests++;thread(row())}}.isFailure)
  assertEquals(0,requests)
 }
 @Test fun hiddenPresenceIsReadAgainAfterNetworkLoss()=runBlocking{
  val calls=mutableListOf<String>()
  val visible=confirmedPresence(false){action,body->
   calls+=action
   if(action=="presence-save"){check(!body.getBoolean("visible"));throw IOException()}
   JSONObject().put("visible",false)
  }
  assertFalse(visible)
  assertEquals(listOf("presence-save","presence"),calls)
  assertTrue(runCatching{confirmedPresence(false){_,_->JSONObject().put("visible",true)}}.isFailure)
 }
 @Test fun cancelledSessionCannotContinueReading()=runBlocking{
  var calls=0
  val error=runCatching{confirmedPrivateMessage("me","peer",message,true){_,_->calls++;throw CancellationException()}}.exceptionOrNull()
  assertTrue(error is CancellationException)
  assertEquals(1,calls)
 }
}
