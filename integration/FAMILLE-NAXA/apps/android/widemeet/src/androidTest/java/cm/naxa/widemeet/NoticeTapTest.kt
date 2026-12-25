package cm.naxa.widemeet

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.widemeet.auth.Session
import cm.naxa.widemeet.auth.Workspace
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class NoticeTapTest {
 private fun session():Session {
  val w=UUID.randomUUID().toString()
  val now=System.currentTimeMillis()
  return Session("WIDEMEET","a".repeat(64),UUID.randomUUID().toString(),UUID.randomUUID().toString(),now+300000,now,now,SystemClock.elapsedRealtime(),false,w,listOf(Workspace(w,"enterprise","Fixture","promoteur",true)))
 }

 private val notification=UUID.randomUUID().toString()
 private val room=UUID.randomUUID().toString()
 private fun row(id:String=notification,ref:String=room,kind:String="meeting_reminder")=
  JSONObject().put("k",id).put("kind",kind).put("ref",ref)
 private fun list(vararg items:JSONObject)=JSONObject().put("items",JSONArray().apply{items.forEach{put(it)}})

 @Test fun independentPrivatePendingIntentsCarryNoRoom() {
  val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
  val a=noticeTapIntent(context,notification)
  val b=noticeTapIntent(context,UUID.randomUUID().toString())
  assertEquals(false,a.filterEquals(b))
  assertEquals(false,context.packageManager.getActivityInfo(a.component!!,0).exported)
  assertEquals(null,a.extras)
  assertEquals(notification,noticeFromTap(context,a))
  assertEquals(null,noticeFromTap(context,a.setClass(context,MainActivity::class.java)))
  assertEquals(false,canonicalNoticeId("-".repeat(36)))
 }
 @Test fun tapOnlyOpensTheCurrentMatchingRoom()=kotlinx.coroutines.runBlocking {
  val actor=session()
  var calls=0
  val result=resolveTappedMeeting(notification,actor,{action,body,s->
   assertEquals(actor,s);assertEquals("notices",action);assertEquals(0,body.length())
   calls++
   list(row(UUID.randomUUID().toString(),UUID.randomUUID().toString()),row())
  }) { true }
  assertEquals(room,result)
  assertEquals(2,calls)
 }
 @Test fun ambiguitySubstitutionAndUnrelatedNoticesFailClosed()=kotlinx.coroutines.runBlocking {
  val actor=session()
  for(items in listOf(list(),list(row(),row()),list(row(kind="task_done")),
    list(row(ref=UUID.randomUUID().toString())),list(row(ref="bad")),list(row(kind="invitation")))) {
   var calls=0
   val result=resolveTappedMeeting(notification,actor,{_,_,_->if(calls++==0)list(row()) else items}){true}
   assertEquals(null,result)
  }
 }
 @Test fun lossOfConsentLogoutAndExpiredSessionsStopOpening()=kotlinx.coroutines.runBlocking {
  val actor=session()
  var calls=0
  val request:suspend (String,JSONObject,Session)->Any={_,_,_->calls++;list(row())}
  assertEquals(null,resolveTappedMeeting(notification,actor,request){false})
  assertEquals(null,resolveTappedMeeting(notification,actor.copy(expiresAt=0),request){true})
  assertEquals(null,resolveTappedMeeting(notification,actor.copy(requirePasswordChange=true),request){true})
  assertEquals(0,calls)
  assertEquals(null,resolveTappedMeeting(notification,actor,request){calls==0})
  assertEquals(1,calls)
 }
 @Test fun interruptedReadCannotRouteFromOldData()=kotlinx.coroutines.runBlocking {
  var calls=0
  val result=resolveTappedMeeting(notification,session(),{_,_,_->
   if(calls++==0)list(row()) else throw java.io.IOException("offline")
  }){true}
  assertEquals(null,result)
  assertEquals(2,calls)
 }

 @Test fun offlineRevocationClearsOnlyTheSelectedConsentAndStopsDeviceNotifications(){
  val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
  val store=context.getSharedPreferences("wm-push-consent",android.content.Context.MODE_PRIVATE)
  val current=UUID.randomUUID().toString()
  val other=UUID.randomUUID().toString()
  val previous=store.all["device-enabled"] as? Boolean
  try {
   store.edit().putBoolean(current,true).putBoolean(other,true).putBoolean("device-enabled",true).commit()
   repeat(2){disableLocalPush(context,current)}
   assertEquals(false,store.getBoolean(current,true))
   assertEquals(false,store.getBoolean("device-enabled",true))
   assertEquals(true,store.getBoolean(other,false))
  } finally {
   val cleanup=store.edit().remove(current).remove(other)
   if(previous==null)cleanup.remove("device-enabled") else cleanup.putBoolean("device-enabled",previous)
   cleanup.commit()
  }
 }
}
