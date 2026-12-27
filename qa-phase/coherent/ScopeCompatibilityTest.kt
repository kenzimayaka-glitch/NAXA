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



import cm.naxa.naxaservices.auth.AuthApiException
import cm.naxa.naxaservices.auth.ProvisionScope
@RunWith(AndroidJUnit4::class)
class ScopeCompatibilityTest {
 @Test fun verifyScopes()=runBlocking<Unit> {
  check(!BuildConfig.MEETINGS_ENABLED&&!BuildConfig.BILLING_SETTLEMENT_ENABLED)
  check(BuildConfig.AUTH_FUNCTION_URL=="https://127.0.0.1:8443/functions/v1/naxa-services-auth")
  val c=ApplicationProvider.getApplicationContext<Context>()
  val file=File(c.filesDir,"scope.json")
  val data=try{JSONObject(file.readText())}finally{file.delete()}
  val api=AuthApi(c)
  val s=api.login(data.getString("login"),data.getString("password"),false)
  val site=data.getString("site")
  val blocked=data.getString("suspended")
  val inactive=data.getString("inactive")
  val active=data.getString("active")
  val token=s.accessToken
  suspend fun denied(status:Int, op:suspend ()->Unit){
    val e=runCatching{op()}.exceptionOrNull()
    check(e is AuthApiException&&e.statusCode==status&&!e.transportFailure)
  }
  fun at(id:String)=ProvisionScope(site,id)
  check(site in s.account.activeSiteIds&&blocked !in s.account.activeSiteIds)
  val allowed=api.listWorkstations(token,site)
  check(allowed.size==1&&allowed.single().id==active)
  denied(404){api.listWorkstations(token,blocked)}
  denied(404){api.createWorkstation(token,blocked,"SECOND","Test","cashier",1)}
  denied(400){api.provisionMember(token,"Synthetic A","cashier",listOf(ProvisionScope(blocked)))}
  denied(400){api.provisionMember(token,"Synthetic B","cashier",listOf(at(inactive)))}
  denied(400){api.provisionMember(token,"Synthetic C","cashier",listOf(at(active),at(inactive)))}
  val made=api.createWorkstation(token,site,"NEXT","Poste autorisé","cashier",1)
  check(made.siteId==site&&made.id.isNotBlank()&&made.capacity==1)
  check(api.listWorkstations(token,site).map{it.id}.toSet()==setOf(active,made.id))
  val created=api.provisionMember(token,"Synthetic OK","cashier",listOf(at(made.id)))
  check(created.roleCode=="cashier"&&created.loginId.isNotBlank())
  api.logout(token)
  denied(401){api.listWorkstations(token,site)}
 }
}
