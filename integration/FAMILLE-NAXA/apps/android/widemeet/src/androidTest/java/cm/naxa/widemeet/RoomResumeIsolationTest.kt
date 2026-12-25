package cm.naxa.widemeet

import android.os.SystemClock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.widemeet.auth.RoomGateway
import cm.naxa.widemeet.auth.Session
import cm.naxa.widemeet.auth.Workspace
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomResumeIsolationTest {
 @get:Rule val compose=createComposeRule()
 private fun waitText(text:String)=compose.waitUntil(10000){
  compose.onAllNodesWithText(text,substring=false).fetchSemanticsNodes().isNotEmpty()
 }
 private fun click(text:String){waitText(text);compose.onNodeWithText(text).performScrollTo().performClick()}

 private val workspace=Workspace(UUID.randomUUID().toString(),"enterprise","Studio","promoteur",true)
 private val actor=UUID.randomUUID().toString()
 private val now=System.currentTimeMillis()
 private val session=Session("WIDEMEET","a".repeat(64),actor,UUID.randomUUID().toString(),now+300000,now,now,SystemClock.elapsedRealtime(),false,workspace.id,listOf(workspace))
 private val gateway=RoomGateway("https://127.0.0.1/widemeet-auth")
 private fun record(id:String,version:Int,title:String)=JSONObject().put("id",id).put("title",title).put("status","scheduled")
    .put("revision",version).put("hostId",actor).put("response","accepted")

 @Test fun staleListCannotReopenAnOlderRoomAfterDisconnect(){
  val first=UUID.randomUUID().toString();val second=UUID.randomUUID().toString()
  var reads=0
  val transport:suspend(String,JSONObject,Session)->Any={action,data,_->
   when(action){
    "list"->JSONArray().put(record(first,5,"Alpha")).put(record(second,1,"Beta"))
    "contacts"->JSONArray()
    "read"->if(data.getString("room_id")==second)record(second,1,"Second room") else when(++reads){
      1->record(first,4,"Stale meeting")
      2->throw IOException("synthetic outage")
      3->record(first,9,"Alpha recovered")
      4->record(first,7,"Stale meeting")
      else->record(first,10,"Newest meeting")
    }
    else->error(action)
   }
  }
  compose.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   RoomPanelContent(true,gateway,session,workspace,request=transport)
  }}}
  click("Alpha — Scheduled")
  waitText("Reload meeting")
  compose.onNodeWithText("Stale meeting").assertDoesNotExist()
  click("Reload meeting");compose.waitUntil(10000){reads>=2}
  compose.waitForIdle()
  click("Reload meeting");waitText("Alpha recovered")
  click("Calendar");click("Beta — Scheduled");waitText("Second room")
  click("Calendar");click("Alpha — Scheduled")
  waitText("Reload meeting");compose.onNodeWithText("Stale meeting").assertDoesNotExist()
  click("Reload meeting");waitText("Newest meeting")
 }
 @Test fun workspaceChangeRefusesBeforeReading(){
  val wrong=Workspace(UUID.randomUUID().toString(),"enterprise","Other","promoteur",true)
  var reads=0
  compose.setContent{MaterialTheme{
   RoomPanelContent(true,gateway,session,wrong,request={_,_,_->reads++;JSONArray()})
  }}
  waitText("Room access revoked.")
  compose.runOnIdle{assertEquals(0,reads)}
 }
 @Test fun mediaPermissionMustMatchTheLiveCallExactlyOnce(){
  val ticket=MediaPermissionTicket()
  check(ticket.request(12));check(!ticket.request(13))
  check(!ticket.consume(13,true))
  check(ticket.request(14));check(!ticket.consume(14,false))
  check(ticket.request(14));check(ticket.consume(14,true));check(!ticket.consume(14,true))
 }
}
