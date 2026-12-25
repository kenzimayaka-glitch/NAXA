package cm.naxa.loyable

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.json.JSONObject
import org.junit.Test
import org.junit.Rule

class LandlordQrRevocationTest {
 @get:Rule val ui=createComposeRule()
 @Test fun gateRevokesWithoutServingStoredSticker(){
  val active=NativeSession("m","org","owner",System.currentTimeMillis()+120000,"synthetic",null,"d",false,true)
  val s=mutableStateOf(active)
  ui.setContent {
   MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())){
    LandlordQrSession(s.value,"fr"){action ->
     check(action=="landlord_qr_status")
     JSONObject().put("code","12345678-1234-1234-1234-123456789abc").put("funding_mode","naxa")
    }
   }}
  }
  ui.waitUntil(15000){ui.onAllNodesWithText("Partager le lien").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithText("Partager le lien").assertExists()
  ui.runOnIdle{s.value=active.copy(role="tenant")}
  ui.onNodeWithText("Renouveler le QR").assertDoesNotExist()
  ui.onNodeWithText("Reconnectez-vous avec un compte bailleur actif.").assertExists()
  ui.onNodeWithText("Partager le lien").assertDoesNotExist()
 }
}
