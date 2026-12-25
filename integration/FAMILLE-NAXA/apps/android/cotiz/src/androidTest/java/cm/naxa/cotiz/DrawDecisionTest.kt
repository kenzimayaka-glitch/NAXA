package cm.naxa.cotiz
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.json.JSONObject
import org.json.JSONArray
import org.junit.*
import org.junit.Assert.*
import java.time.LocalDate

class DrawDecisionTest {
 @get:Rule val ui=createComposeRule()
 private fun share(id:String,n:Int)=JSONObject().put("member_id",id).put("name",id).put("part_no",n)
 private fun list(a:String="A")=JSONArray().put(share(a,1)).put(share("B",1))
 @Test fun multipleSharesCannotReplaceASecondMember(){
  assertFalse(cotizDrawRosterValid(list("B")))
  assertFalse(cotizDrawRosterValid(JSONArray().put(share("A",1)).put(share("A",2))))
  assertFalse(cotizDrawRosterValid(list().put(share("b",1))))
  assertTrue(cotizDrawRosterValid(list().put(share("A",2))))
 }
 @Test fun invalidAndFutureDates(){
  val today=LocalDate.of(2026,12,25)
  assertFalse(cotizMeetingDate("2026-02-29",today))
  assertFalse(cotizMeetingDate("2026-12-26",today))
  assertTrue(cotizMeetingDate("2024-02-29",today))
 }
 @Test fun changedRosterOrRankNeedsANewDecision(){
  val roster=mutableStateOf(list())
  val actions=mutableListOf<String>()
  ui.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){
   MeetingDrawNative(JSONObject().put("id","cycle").put("draw_record",JSONObject().put("state","frozen").put("roster",roster.value)),
    JSONObject().put("manager",true),false,{a,p->actions.add(a);assertEquals("B",p.getJSONArray("draw_order").getJSONObject(0).getString("member_id"))},{})
  }}}
  fun node(id:String)=ui.onNodeWithTag("draw-"+id).performScrollTo()
  node("rank-0").performTextInput("2")
  node("rank-1").performTextInput("1")
  node("date").performTextInput("2024-02-29")
  node("note").performTextInput("PV test")
  node("adopt").performClick()
  node("record").assertIsEnabled()
  node("rank-0").performTextReplacement("1")
  node("record").assertIsNotEnabled()
  node("rank-0").performTextReplacement("2")
  node("record").assertIsNotEnabled()
  node("adopt").performClick()
  node("record").performClick()
  ui.runOnIdle{assertEquals(listOf("b2_draw_record"),actions);roster.value=list("C")}
  node("record").assertIsNotEnabled()
  node("adopt").assertIsOff()
 }
}
