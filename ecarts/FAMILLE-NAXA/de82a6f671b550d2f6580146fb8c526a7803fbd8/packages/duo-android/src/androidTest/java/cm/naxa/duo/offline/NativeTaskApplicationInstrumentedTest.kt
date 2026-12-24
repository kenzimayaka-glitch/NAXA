package cm.naxa.duo.offline
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class NativeTaskApplicationInstrumentedTest {
 private fun id(n:Int)="00000000-0000-4000-8000-"+n.toString().padStart(12,'0')
 @Test fun applicationProviderExplicitActivationAndClear(){
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val app=context.applicationContext as DuoTaskApplication
  val appId=if(context.packageName=="cm.naxa.naxahotel")"naxa-hotel" else "campus237"
  val other=if(appId=="naxa-hotel")"campus237" else "naxa-hotel"
  val selection=NativeTaskIdentitySelection(appId,id(101),id(102))
  app.clearFamilyTaskSession()
  try{
   assertNull(app.workspaceHost(appId))
   var reads=0
   val credentials=NativeFamilyCredentialSource{ reads++; null }
   assertTrue(runCatching{app.installFamilyTaskSession(selection.copy(appId=other),"https://fixture.invalid",credentials)}.isFailure)
   assertTrue(runCatching{app.installFamilyTaskSession(selection,"http://fixture.invalid",credentials)}.isFailure)
   app.installFamilyTaskSession(selection,"https://fixture.invalid",credentials)
   val host=app.workspaceHost(appId)
   assertTrue(host is NativeTaskActionsHost)
   assertNull(host!!.session.value)
   assertNull(app.workspaceHost(other))
   runBlocking {
    host.refresh()
    assertEquals(1,reads)
    assertNull(host.session.value)
    app.installFamilyTaskSession(selection.copy(siteId=id(103)),"https://fixture.invalid",credentials)
    val replacement=checkNotNull(app.workspaceHost(appId))
    assertNotSame(host,replacement)
    host.refresh()
    assertEquals(1,reads)
    assertNull(host.session.value)
    replacement.refresh()
    assertEquals(2,reads)
    assertNull(replacement.session.value)
    app.clearFamilyTaskSession()
    replacement.refresh()
    assertEquals(2,reads)
    assertNull(app.workspaceHost(appId))
    assertNull(replacement.session.value)
   }
  }finally{app.clearFamilyTaskSession()}
 }

 @Test fun verifiedReplyMustMatchAppSiteExpiryAndExactReadGrant(){
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val appId=if(context.packageName=="cm.naxa.naxahotel")"naxa-hotel" else "campus237"
  val otherApp=if(appId=="naxa-hotel")"campus237" else "naxa-hotel"
  val grant=if(appId=="naxa-hotel")"hotel.tasks.read" else "campus.tasks.read"
  val selection=NativeTaskIdentitySelection(appId,id(101),id(102))
  fun reply()=org.json.JSONObject().put("appId",appId).put("organizationId",id(101))
   .put("siteId",id(102)).put("actorId",id(201)).put("deviceId",id(202)).put("expiresAt",200L)
   .put("permissions",org.json.JSONArray().put(grant))
  val allowed=checkNotNull(readVerifiedTaskSession(selection,reply(),100L))
  assertEquals(OutboxScope(appId,id(101),id(102),id(201),id(202)),allowed.scope)
  assertEquals(setOf(grant),allowed.permissions)
  assertNull(readVerifiedTaskSession(selection,reply().put("appId",otherApp),100L))
  assertNull(readVerifiedTaskSession(selection,reply().put("siteId",id(103)),100L))
  assertNull(readVerifiedTaskSession(selection,reply().put("organizationId",id(104)),100L))
  assertNull(readVerifiedTaskSession(selection,reply(),200L))
  assertNull(readVerifiedTaskSession(selection,reply().put("permissions",org.json.JSONArray()),100L))
  assertNull(readVerifiedTaskSession(selection,reply().put("permissions",org.json.JSONArray().put(grant).put("other.grant")),100L))
 }
}
