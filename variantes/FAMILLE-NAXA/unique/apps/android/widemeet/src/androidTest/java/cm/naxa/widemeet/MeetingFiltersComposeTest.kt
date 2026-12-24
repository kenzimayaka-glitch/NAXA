package cm.naxa.widemeet

import android.os.SystemClock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class MeetingFiltersComposeTest {
 @get:Rule val compose=createComposeRule()
 @Test fun visibleFilterLabelSelectsThenClearRestoresListWithoutRequest(){
  val member=UUID.randomUUID().toString()
  val space=UUID.randomUUID().toString()
  val now=System.currentTimeMillis()
  val workspace=Workspace(space,"enterprise","Fixture","promoteur",true)
  val session=Session("WIDEMEET","a".repeat(64),member,UUID.randomUUID().toString(),now+300000,now,now,SystemClock.elapsedRealtime(),false,space,listOf(workspace))
  var requests=0
  val transport:suspend (String,JSONObject,Session)->Any={action,_,_->
   when(action){
    "list"->{requests++;JSONArray().put(JSONObject().put("id",UUID.randomUUID().toString()).put("title","Fixture meeting").put("status","scheduled")).put(JSONObject().put("id",UUID.randomUUID().toString()).put("title","Finished fixture meeting").put("status","ended"))}
    "contacts"->JSONArray()
    else->error("Unexpected action: $action")
   }
  }
  compose.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
    RoomPanelContent(false,RoomGateway("https://127.0.0.1/widemeet-auth"),session,workspace,center="agenda",request=transport)
  }}}
  val meeting="Fixture meeting — Programmée"
  compose.waitUntil(10000){compose.onAllNodesWithText(meeting).fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Terminée").performScrollTo().performClick()
  compose.onNodeWithText("Terminée").assertIsSelected()
  compose.onNodeWithText("Finished fixture meeting — Terminée").performScrollTo().assertExists()
  compose.onNodeWithText(meeting).assertDoesNotExist()
  compose.onNodeWithText("Rechercher une réunion").performScrollTo().performTextInput("No matching meeting")
  compose.onNodeWithText("Finished fixture meeting — Terminée").assertDoesNotExist()
  compose.onNodeWithText("Effacer les filtres").performScrollTo().performClick()
  compose.onNodeWithText("Tous").assertIsSelected()
  compose.onNodeWithText(meeting).performScrollTo().assertExists()
  compose.onNodeWithText("Finished fixture meeting — Terminée").performScrollTo().assertExists()
  compose.runOnIdle{assertEquals(1,requests)}
 }
}
