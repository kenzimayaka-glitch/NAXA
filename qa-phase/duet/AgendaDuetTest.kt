package cm.naxa.naxaservices

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.naxaservices.auth.AuthApi
import cm.naxa.naxaservices.auth.AuthSession
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID


@RunWith(AndroidJUnit4::class)
class AgendaDuetTest {
 @Test fun recover()=runBlocking<Unit> {
  val context=ApplicationProvider.getApplicationContext<Context>()
  check(BuildConfig.AUTH_FUNCTION_URL=="https://127.0.0.1:8443/functions/v1/naxa-services-auth")
  val input=File(context.filesDir,"duet.json")
  val c=try{JSONObject(input.readText())}finally{input.delete()}
  val api=AuthApi(context)
  val s=api.login(c.getString("login"),c.getString("password"),false)
  val host=c.getBoolean("host")
  check(s.account.roleCode==if(host)"promoter" else "cashier")
  val id=c.getString("meeting")
  val site=c.getString("site")
  check(s.account.activeSiteIds.contains(site))
  fun mark(v:String){File(context.filesDir,"done-"+v).writeText("ok")}
  fun awaitPhase(v:String){
    val signal=File(context.filesDir,"go-"+v)
    repeat(600){if(signal.exists())return;Thread.sleep(250)}
    error("timeout "+v)
  }
  suspend fun read(path:String)=JSONArray(StaffRosterApi.call(s,path))
  suspend fun agenda()=read("ns_internal_meetings?select=*&site_id=eq."+site+"&id=eq."+id)
  suspend fun invites()=read("ns_internal_meeting_invitees?select=*&meeting_id=eq."+id+"&member_id=eq."+c.getString("guest"))
  suspend fun chat()=read("ns_meeting_chat?select=id,member_id,message,created_at&meeting_id=eq."+id+"&order=created_at.desc,id.desc&limit=100")
  suspend fun one():JSONObject {
    val a=agenda()
    check(a.length()==1&&a.getJSONObject(0).getString("title")=="Agenda QA")
    check(invites().length()==1)
    return a.getJSONObject(0)
  }
  suspend fun call(name:String,body:JSONObject){StaffRosterApi.call(s,"rpc/ns_"+name,body)}
  fun action()=JSONObject().put("p_id",id)
  check(agenda().length()==0)
  mark("login")
  if(!host){
   awaitPhase("lost")
   check(runCatching{agenda()}.isFailure)
   mark("lost")
  }else{
   awaitPhase("create")
   call("schedule_internal_meeting_details",action().put("p_org",s.account.organizationId).put("p_site",site)
    .put("p_post",JSONObject.NULL).put("p_title","Agenda QA").put("p_at",java.time.Instant.now().plusSeconds(60).toString())
    .put("p_members",JSONArray().put(c.getString("guest"))).put("p_agenda","QA").put("p_duration",30))
   one()
   mark("create")
  }
  if(!host){
   awaitPhase("rsvp")
   call("respond_meeting_invitation",action().put("p_revision",one().getInt("revision")).put("p_response","accepted"))
   mark("rsvp")
  }else{
   awaitPhase("open")
   call("transition_internal_meeting",action().put("p_revision",one().getInt("revision")).put("p_next","open"))
   mark("open")
  }
  if(!host){
   awaitPhase("send")
   check(one().getString("status")=="open")
   val change=MeetingChange.Interaction("chat","Message local unique",null)
   val p=checkNotNull(reserveMeetingChange(null,change){UUID.randomUUID().toString()})
   suspend fun send(key:String)=call("meeting_action",action().put("p_event",key).put("p_action","chat").put("p_value",change.value))
   check(runCatching{send(p.requestId)}.isFailure)
   mark("uncertain")
   awaitPhase("retry")
   val same=checkNotNull(reserveMeetingChange(p,change){error("new id")})
   send(same.requestId)
   mark("retry")
  }
  suspend fun visible(){
   one()
   val msgs=chat()
   check(msgs.length()==1&&msgs.getJSONObject(0).getString("message")=="Message local unique")
  }
  awaitPhase("visible");visible();mark("visible")
  awaitPhase("disabled")
  check(agenda().length()==0&&invites().length()==0&&chat().length()==0)
  mark("disabled")
  awaitPhase("back");visible();visible()
  api.logout(s.accessToken)
  mark("back")
 }
}
