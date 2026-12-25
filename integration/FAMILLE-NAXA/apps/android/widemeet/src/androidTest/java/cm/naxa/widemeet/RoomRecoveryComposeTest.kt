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
class RoomRecoveryComposeTest {
 @get:Rule val compose=createComposeRule()
 private fun waitText(text:String)=compose.waitUntil(10000){
  compose.onAllNodesWithText(text,substring=false).fetchSemanticsNodes().isNotEmpty()
 }
 private fun click(text:String){waitText(text);compose.onNodeWithText(text).performScrollTo().performClick()}

 @Test fun uncertainCommandDoesNotReplayAndStaleRoomIsNotDisplayed(){
  val member=UUID.randomUUID().toString()
  val space=UUID.randomUUID().toString()
  val id=UUID.randomUUID().toString()
  val now=System.currentTimeMillis()
  val workspace=Workspace(space,"enterprise","Fixture","promoteur",true)
  val session=Session("WIDEMEET","a".repeat(64),member,UUID.randomUUID().toString(),now+300000,now,now,SystemClock.elapsedRealtime(),false,space,listOf(workspace))
  val placeholder=RoomGateway("https://127.0.0.1/widemeet-auth")
  var commands=0
  var exactRead=0
  fun record(revision:Long,status:String)=JSONObject().put("id",id).put("title","Fixture meeting")
   .put("revision",revision).put("status",status).put("hostId",member).put("response","accepted")
  val transport:suspend (String,JSONObject,Session)->Any={action,body,actor->
   assertEquals(session.memberId,actor.memberId)
   when(action){
    "list"->JSONArray().put(record(17,"scheduled"))
    "contacts"->JSONArray()
    "read"->{
     assertEquals(id,body.getString("room_id"))
     if(commands==0)record(17,"scheduled")
     else when(++exactRead){
      1->record(16,"scheduled")
      2->throw IOException("fixture read denied")
      else->record(18,"ended")
     }
    }
    "command"->{assertEquals("start",body.getString("action"));commands++;throw IOException("fixture outcome unknown")}
    else->error("Unexpected action: $action")
   }
  }
  compose.setContent { MaterialTheme {
   Column(Modifier.verticalScroll(rememberScrollState())){
    RoomPanelContent(false,placeholder,session,workspace,request=transport)
   }
  } }
  click("Fixture meeting — Programmée")
  click("Ouvrir la salle")
  val reload="Relire la réunion"
  waitText(reload)
  compose.onNodeWithText("Fixture meeting",substring=false).assertDoesNotExist()
  click(reload)
  compose.runOnIdle{assertEquals(1,exactRead)}
  waitText(reload)
  compose.onNodeWithText("Fixture meeting",substring=false).assertDoesNotExist()
  click(reload)
  compose.runOnIdle{assertEquals(2,exactRead)}
  waitText(reload)
  compose.onNodeWithText("Fixture meeting",substring=false).assertDoesNotExist()
  click(reload)
  waitText("Terminée")
  compose.onNodeWithText(reload).assertDoesNotExist()
  compose.runOnIdle{assertEquals(3,exactRead);assertEquals(1,commands)}
 }

 @Test fun reminderOpensExactRoomAndForeignCommandReceiptIsRejected(){
  val actor=UUID.randomUUID().toString()
  val room=UUID.randomUUID().toString()
  val now=System.currentTimeMillis()
  val workspace=Workspace(UUID.randomUUID().toString(),"enterprise","Fixture","promoteur",true)
  val session=Session("WIDEMEET","a".repeat(64),actor,UUID.randomUUID().toString(),now+300000,now,now,SystemClock.elapsedRealtime(),false,workspace.id,listOf(workspace))
  val gateway=RoomGateway("https://127.0.0.1/widemeet-auth")
  var consumed=0
  var commands=0
  fun record(id:String,title:String,rev:Int)=JSONObject().put("id",id).put("title",title).put("revision",rev)
     .put("status","scheduled").put("hostId",actor).put("response","accepted")
  val transport:suspend (String,JSONObject,Session)->Any={action,body,_->
   when(action){
    "list"->JSONArray().put(record(room,"Rappel",5))
    "contacts"->JSONArray()
    "read"->{assertEquals(room,body.getString("room_id"));record(room,"Rappel",5)}
    "command"->{commands++;record(UUID.randomUUID().toString(),"Autre salle",6)}
    else->error(action)
   }
  }
  compose.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())){
    RoomPanelContent(false,gateway,session,workspace,requestedMeeting=room,onMeetingConsumed={consumed++},request=transport)
  } } }
  click("Ouvrir la salle")
  waitText("Relire la réunion")
  compose.onNodeWithText("Autre salle").assertDoesNotExist()
  compose.runOnIdle{assertEquals(1,consumed);assertEquals(1,commands)}
 }
}
