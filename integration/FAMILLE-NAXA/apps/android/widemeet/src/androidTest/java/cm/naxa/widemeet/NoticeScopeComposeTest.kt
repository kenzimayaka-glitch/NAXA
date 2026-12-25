package cm.naxa.widemeet

import android.os.SystemClock
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.widemeet.auth.Session
import cm.naxa.widemeet.auth.Workspace
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(AndroidJUnit4::class)
class NoticeScopeComposeTest {
 @get:Rule val compose=createComposeRule()
 private fun session():Session {
  val w=UUID.randomUUID().toString()
  val now=System.currentTimeMillis()
  return Session("WIDEMEET","a".repeat(64),UUID.randomUUID().toString(),UUID.randomUUID().toString(),now+300000,now,now,SystemClock.elapsedRealtime(),false,w,listOf(Workspace(w,"enterprise","Fixture","promoteur",true)))
 }
 @Test fun oldNotificationResponseCannotOpenOrReplaceNewAccountNotices() {
  val first=session()
  val second=session()
  val active=mutableStateOf(first)
  val release=CompletableDeferred<Unit>()
  val entered=AtomicBoolean(false)
  var readsFirst=0
  var opens=0
  val delayedCompleted=AtomicBoolean(false)
  val transport:suspend (String,JSONObject,Session)->Any={action,body,actor->
   assertEquals("notices",action)
   if(body.has("read")) JSONObject().put("read",true)
   else {
    if(actor.memberId==first.memberId&&++readsFirst>1) {
     entered.set(true)
     withContext(NonCancellable){release.await();delayedCompleted.set(true)}
    }
    val title=if(actor.memberId==first.memberId) "Ancien espace" else "Nouvel espace"
    val item=JSONObject().put("k","fixture").put("kind","invitation").put("title",title).put("due","2026-12-21")
    if(actor.memberId==first.memberId&&readsFirst>1)item.put("read_at","2026-12-21")
    JSONObject().put("items",JSONArray().put(item))
   }
  }
  compose.setContent{ MaterialTheme { ScopedNoticeInbox(false,active.value,transport){opens++} } }
  fun waitFor(label:String)=compose.waitUntil(10000){compose.onAllNodesWithText(label,substring=true).fetchSemanticsNodes().isNotEmpty()}
  waitFor("Ancien espace")
  try {
   compose.onNodeWithText("Ouvrir").performClick()
   compose.waitUntil(10000){entered.get()}
   compose.runOnIdle{active.value=second}
   waitFor("Nouvel espace")
   compose.onNodeWithText("Ancien espace",substring=true).assertDoesNotExist()
  } finally { release.complete(Unit) }
  compose.waitUntil(10000){delayedCompleted.get()}
  compose.runOnIdle{assertEquals(0,opens)}
  compose.onNodeWithText("Ancien espace",substring=true).assertDoesNotExist()
  compose.onNodeWithText("Nouvel espace",substring=true).assertExists()
 }

 @Test fun oldNotificationResponseCannotOpenAfterActiveRoleChanges() {
  val first=session()
  val second=first.copy(workspaces=first.workspaces.map{it.copy(role="staff")})
  val active=mutableStateOf(first)
  val release=CompletableDeferred<Unit>()
  val entered=AtomicBoolean(false)
  var readsFirst=0
  var opens=0
  val delayedCompleted=AtomicBoolean(false)
  val transport:suspend (String,JSONObject,Session)->Any={action,body,actor->
   assertEquals("notices",action)
   if(body.has("read")) JSONObject().put("read",true)
   else {
    if(actor.workspaces.single().role=="promoteur"&&++readsFirst>1) {
     entered.set(true)
     withContext(NonCancellable){release.await();delayedCompleted.set(true)}
    }
    val title=if(actor.workspaces.single().role=="promoteur") "Ancien espace" else "Nouvel espace"
    val item=JSONObject().put("k","fixture").put("kind","invitation").put("title",title).put("due","2026-12-21")
    if(actor.workspaces.single().role=="promoteur"&&readsFirst>1)item.put("read_at","2026-12-21")
    JSONObject().put("items",JSONArray().put(item))
   }
  }
  compose.setContent{ MaterialTheme { ScopedNoticeInbox(false,active.value,transport){opens++} } }
  fun waitFor(label:String)=compose.waitUntil(10000){compose.onAllNodesWithText(label,substring=true).fetchSemanticsNodes().isNotEmpty()}
  waitFor("Ancien espace")
  try {
   compose.onNodeWithText("Ouvrir").performClick()
   compose.waitUntil(10000){entered.get()}
   compose.runOnIdle{active.value=second}
   waitFor("Nouvel espace")
   compose.onNodeWithText("Ancien espace",substring=true).assertDoesNotExist()
  } finally { release.complete(Unit) }
  compose.waitUntil(10000){delayedCompleted.get()}
  compose.runOnIdle{assertEquals(0,opens)}
  compose.onNodeWithText("Ancien espace",substring=true).assertDoesNotExist()
  compose.onNodeWithText("Nouvel espace",substring=true).assertExists()
 }

 @Test fun oldNotificationResponseCannotOpenAfterActiveWorkspaceChanges() {
  val first=session()
  val next=first.workspaces.single().copy(id=UUID.randomUUID().toString())
  val second=first.copy(activeWorkspaceId=next.id,workspaces=first.workspaces+next)
  val active=mutableStateOf(first)
  val release=CompletableDeferred<Unit>()
  val entered=AtomicBoolean(false)
  var readsFirst=0
  var opens=0
  val delayedCompleted=AtomicBoolean(false)
  val transport:suspend (String,JSONObject,Session)->Any={action,body,actor->
   assertEquals("notices",action)
   if(body.has("read")) JSONObject().put("read",true)
   else {
    if(actor.activeWorkspaceId==first.activeWorkspaceId&&++readsFirst>1) {
     entered.set(true)
     withContext(NonCancellable){release.await();delayedCompleted.set(true)}
    }
    val title=if(actor.activeWorkspaceId==first.activeWorkspaceId) "Ancien espace" else "Nouvel espace"
    val item=JSONObject().put("k","fixture").put("kind","invitation").put("title",title).put("due","2026-12-21")
    if(actor.activeWorkspaceId==first.activeWorkspaceId&&readsFirst>1)item.put("read_at","2026-12-21")
    JSONObject().put("items",JSONArray().put(item))
   }
  }
  compose.setContent{ MaterialTheme { ScopedNoticeInbox(false,active.value,transport){opens++} } }
  fun waitFor(label:String)=compose.waitUntil(10000){compose.onAllNodesWithText(label,substring=true).fetchSemanticsNodes().isNotEmpty()}
  waitFor("Ancien espace")
  try {
   compose.onNodeWithText("Ouvrir").performClick()
   compose.waitUntil(10000){entered.get()}
   compose.runOnIdle{active.value=second}
   waitFor("Nouvel espace")
   compose.onNodeWithText("Ancien espace",substring=true).assertDoesNotExist()
  } finally { release.complete(Unit) }
  compose.waitUntil(10000){delayedCompleted.get()}
  compose.runOnIdle{assertEquals(0,opens)}
  compose.onNodeWithText("Ancien espace",substring=true).assertDoesNotExist()
  compose.onNodeWithText("Nouvel espace",substring=true).assertExists()
 }

 @Test fun alreadyReadNoticeOpensAfterFreshReadWithoutRepeatWrite() {
  val actor=session()
  var writes=0
  var reads=0
  val opened=mutableListOf<String>()
  val transport:suspend (String,JSONObject,Session)->Any={action,body,actual->
   assertEquals("notices",action)
   assertEquals(actor.memberId,actual.memberId)
   if(body.has("read")){writes++;JSONObject().put("read",false)}
   else{
    reads++
    JSONObject().put("items",JSONArray().put(
     JSONObject().put("k","fixture").put("kind","invitation").put("title","Réunion lue")
       .put("due","2026-12-21").put("read_at","2026-12-21")
    ))
   }
  }
  compose.setContent{MaterialTheme{ScopedNoticeInbox(false,actor,transport){opened.add(it)}}}
  compose.waitUntil(10000){compose.onAllNodesWithText("Ouvrir").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Ouvrir").performClick()
  compose.runOnIdle{assertEquals(0,writes);assertEquals(2,reads);assertEquals(listOf("invitation"),opened)}
 }

 @Test fun localSearchIsAccentInsensitiveAndNeverMarksRead() {
   val actor=session()
   var calls=0
   val transport:suspend (String,JSONObject,Session)->Any={_,_,_->
      calls++
      JSONObject().put("items",JSONArray().put(JSONObject().put("kind","invitation").put("k","one").put("title","Réunion Douala")))
   }
   compose.setContent{MaterialTheme{ScopedNoticeInbox(false,actor,transport){error("unexpected navigation")}}}
   compose.waitUntil(10000){compose.onAllNodesWithTag("notice-search").fetchSemanticsNodes().isNotEmpty()}
   val field=compose.onNodeWithTag("notice-search")
   field.performTextInput("reunion")
   compose.onNodeWithText("Réunion Douala",substring=true).assertExists()
   field.performTextReplacement("inconnu")
   compose.onNodeWithText("Réunion Douala",substring=true).assertDoesNotExist()
   compose.onNodeWithTag("notice-reset").performClick()
   compose.onNodeWithText("Réunion Douala",substring=true).assertExists()
   compose.runOnIdle{assertEquals(1,calls)}
 }

 @Test fun meetingReminderUsesOnlyFreshMatchingReference(){
  val actor=session()
  val room=UUID.randomUUID().toString()
  val opened=mutableListOf<String>()
  var reads=0
  val transport:suspend (String,JSONObject,Session)->Any={_,_,_->
   reads++
   JSONObject().put("items",JSONArray().put(
     JSONObject().put("k","m1").put("ref",room).put("kind","meeting_reminder")
       .put("title","Réunion").put("read_at","2026-12-25")
   ))
  }
  compose.setContent{MaterialTheme{ScopedNoticeInbox(false,actor,transport,onMeeting={opened.add(it)}){error("unexpected fallback")}}}
  compose.waitUntil(10000){compose.onAllNodesWithText("Ouvrir").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Ouvrir").performClick()
  compose.runOnIdle{assertEquals(2,reads);assertEquals(listOf(room),opened)}
 }
 @Test fun changedNoticeReferenceIsNotOpened(){
  val actor=session()
  var opened=false
  val transport:suspend (String,JSONObject,Session)->Any={_,_,_->
   JSONObject().put("items",JSONArray().put(
    JSONObject().put("k","m1").put("ref",UUID.randomUUID().toString()).put("kind","invitation")
     .put("title","Réunion").put("read_at","2026-12-25")
   ))
  }
  compose.setContent{MaterialTheme{ScopedNoticeInbox(false,actor,transport,onMeeting={opened=true}){opened=true}}}
  compose.waitUntil(10000){compose.onAllNodesWithText("Ouvrir").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Ouvrir").performClick()
  compose.waitUntil(10000){compose.onAllNodesWithText("Notifications indisponibles.").fetchSemanticsNodes().isNotEmpty()}
  compose.runOnIdle{assertEquals(false,opened)}
 }
}
