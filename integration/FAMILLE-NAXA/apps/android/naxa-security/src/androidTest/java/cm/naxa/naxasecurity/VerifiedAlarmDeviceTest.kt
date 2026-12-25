package cm.naxa.naxasecurity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import org.junit.Rule
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID

class VerifiedAlarmDeviceTest {
 @get:Rule val ui=createComposeRule()
 private val site=SecurityNativeSite("north","org","Nord")
 private val other=SecurityNativeSite("south","foreign","Sud")
 private val id="12345678-alarm"
 private val actor=SecurityNativeSession("test","agent",System.currentTimeMillis()+300000,listOf(site,other))
 private val scope=SecurityNativeState().apply{session=actor;select(this@VerifiedAlarmDeviceTest.site)}
 private fun item(state:String,where:SecurityNativeSite=site)=JSONObject().put("id",id).put("site_id",where.id)
  .put("organization_id",where.organization).put("triage_state",state).put("source_state","intrusion")
 private fun action(label:String)=ui.onNodeWithText(label).performScrollTo().performClick()
 private var sends=0
 private fun start(after:()->JSONObject){
  ui.setContent{MaterialTheme{CompositionLocalProvider(LocalSecurityNative provides scope){
   Column(Modifier.verticalScroll(rememberScrollState())){
    SecurityNativeAlarm("B3.07",
     read={_,_,target->if(target==null)listOf(item("new"),item("new",other)) else listOf(after())},
     write={_,_,event,target,op,why->
      sends++;check(why=="Incident P1"&&target==id)
      item("escalated").put("alarm_id",id).put("operation",op).put("actor_id",actor.user)
       .put("event_id",event).put("physical_action",false)
     })
   }
  }}}
  action("Actualiser les alarmes")
  action("Sélectionner 12345678")
  ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("Incident P1")
  action("Escalader en interne")
 }
 @Test fun onlyConfirmedScopeCanEscalate(){
  start{item("escalated")}
  ui.onNodeWithText("Escalade interne vérifiée").assertExists()
  ui.runOnIdle{scope.select(other)}
  ui.onNodeWithText("Escalade interne vérifiée").assertDoesNotExist()
  ui.onNodeWithText("Sélectionner 12345678").assertDoesNotExist()
 }
 @Test fun foreignReadBackCannotConfirm(){
  start{item("escalated",other)}
  ui.onNodeWithText("Suivi non confirmé",substring=true).assertExists()
  ui.onNodeWithText("Escalade interne vérifiée").assertDoesNotExist()
 }
 @Test fun interruptionForcesReadOnlyRecovery(){
  start{throw java.io.IOException()}
  ui.onNodeWithText("Suivi non confirmé",substring=true).assertExists()
  action("Actualiser les alarmes")
  ui.runOnIdle{check(sends==1)}
 }
 @Test fun companyReportsRejectDuplicateSitesAndCrossTenantRows(){
  fun report(vararg sites:String)=JSONObject().put("organization_id","org").put("generated_at","2026-12-25")
   .put("sites",JSONArray().apply{sites.forEach{put(JSONObject().put("organization_id","org").put("site_id",it))}})
  validateSecurityReport(report("north"),actor,site,true)
  check(runCatching{validateSecurityReport(report("north","south"),actor,site,true)}.isFailure)
  check(runCatching{validateSecurityReport(report("north","north"),actor,site,true)}.isFailure)
  check(runCatching{validateSecurityReport(report("north").put("site_id","north"),actor,site,false)}.isFailure)
 }
}
