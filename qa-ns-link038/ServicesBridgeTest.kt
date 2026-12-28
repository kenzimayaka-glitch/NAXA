package cm.naxa.naxaservices
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import androidx.compose.ui.semantics.SemanticsProperties
import kotlinx.coroutines.runBlocking
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import org.junit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import androidx.compose.ui.platform.LocalConfiguration
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import androidx.compose.ui.Modifier
import android.content.res.Configuration
import java.util.Locale
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35],application=android.app.Application::class,qualifiers="fr-rFR-w360dp-h740dp")
class ServicesBridgeTest {
 @get:Rule val screen=createComposeRule()
 private val cfg by lazy {JSONObject(File(System.getenv("RUNNER_TEMP"),"bridge.json").readText())}
 private val origin get()=cfg.getString("origin")
 private val site get()=cfg.getString("site")
 private val program get()=cfg.getString("program")
 private val index get()=if(android.os.Build.VERSION.SDK_INT==26)0 else 3
 private val grant get()=cardGrants(JSONObject().put("connected_card_programs",org.json.JSONArray().put(
    JSONObject().put("site",site).put("program",program).put("code","points"))))
 private fun session(key:String):AuthSession {
    val account=AuthAccount(cfg.getString("actor"),"Test","promoter",cfg.getString("org"),"Test","team","fr",listOf(site),listOf(AuthSite(site,"S","Centre","","")),"pressing",cardGrants=grant)
    return AuthSession(cfg.getString(key),"",3600,false,account)
 }
 private inner class Client {
    private var cookie=""
    suspend fun post(data:JSONObject,token:String):JSONObject=withContext(Dispatchers.IO){
        check(origin.matches(Regex("http://127[.]0[.]0[.]1:[0-9]+")))
        val c=URL(origin+"/api/services/card").openConnection() as HttpURLConnection
        try{
            c.requestMethod="POST";c.doOutput=true;c.instanceFollowRedirects=false
            c.readTimeout=5000;c.connectTimeout=5000
            c.setRequestProperty("Content-Type","application/json")
            if(token.isNotBlank())c.setRequestProperty("Authorization","Bearer "+token)
            else {
                c.setRequestProperty("Origin",origin)
                if(cookie.isNotEmpty())c.setRequestProperty("Cookie",cookie)
            }
            c.outputStream.use{it.write(data.toString().toByteArray())}
            check(c.responseCode==200){"bridge "+data.optString("action")+" status "+c.responseCode}
            c.getHeaderField("set-cookie")?.let{cookie=it.substringBefore(';')}
            JSONObject(c.inputStream.bufferedReader().use{it.readText()})
        }finally{c.disconnect()}
    }
    var invite=""
    suspend fun web(action:String):JSONObject=post(JSONObject().put("app","naxa-services").put("invite",invite)
        .put("action",action).put("revision","2").put("accept",true).put("reminders",true),"")
    suspend fun join():String{
        val link=post(JSONObject().put("app","naxa-services").put("org",cfg.getString("org")).put("site",site)
            .put("program",program).put("action","poster"),cfg.getString("a")).getString("url")
        check(link.startsWith(origin+"/card/#"))
        invite=link.substringAfter('#')
        check(!web("preview").has("card"))
        val m=web("join")
        check(m.getLong("cumulative")==0L)
        return m.getString("card")
    }
 }
 @Test fun twoSessionsAndRejoin()=runBlocking {
    val client=Client()
    val card=client.join()
    val first=CardBridge(session("a"),site,program,Client()::post)
    val second=CardBridge(session("b"),site,program,Client()::post)
    val source="sale:"+cfg.getJSONArray("sources").getString(index)
    check(first.read("NSC1:"+card).getBoolean("reminders"))
    check(first.earn(card,source).getLong("available")==1L)
    check(second.earn(card,source).getLong("cumulative")==1L)
    check(second.redeem(card,1).getLong("used")==1L)
    val restart=CardBridge(session("a"),site,program,Client()::post)
    check(restart.redeem(card,1).getLong("available")==0L)
    check(client.web("refresh").getJSONArray("history").length()==2)
    repeat(2){client.web("stop")}
    check(!restart.read(card).getBoolean("reminders"))
    repeat(2){check(client.web("leave").getBoolean("closed"))}
    check(runCatching{second.read(card)}.exceptionOrNull()?.message?.endsWith("410")==true)
 }
 @Test fun capabilitiesAndIsolation()=runBlocking {
    val user=session("a")
    check(cardGrants(JSONObject()).isEmpty())
    val id=UUID.randomUUID().toString()
    for(who in listOf(user.copy(requirePasswordChange=true),user.copy(account=user.account.copy(cardGrants=emptyMap())),
         user.copy(account=user.account.copy(roleCode="employee")),user.copy(account=user.account.copy(activeSiteIds=emptyList())))){
        var calls=0
        check(runCatching{CardBridge(who,site,program){_,_->calls++;JSONObject()}.read(id)}.isFailure)
        check(calls==0)
    }
    for(key in listOf("other","denied"))check(runCatching{CardBridge(session(key),site,program,Client()::post).read(id)}.exceptionOrNull()?.message?.endsWith("403")==true)
    check(runCatching{CardBridge(user,site,program,Client()::post).poster()}.isFailure)
    val url="https://services.naxa.cm/card/#"+id
    val trusted=CardBridge(user,site,program){_,_->JSONObject().put("url",url)}
    check(trusted.poster()==url)
    check(cardFrame(posterBitmap(url))==null)
 }
 @Test fun contractServicesActivation()=runBlocking {
    val api=AuthApi(org.robolectric.RuntimeEnvironment.getApplication())
    val code=(java.security.SecureRandom().nextInt(900000)+100000).toString()
    val password=UUID.randomUUID().toString()+"Aa!"
    val alias="atelier"+UUID.randomUUID().toString().take(6)
    var accepted=false
    val receiver:suspend (JSONObject)->JSONObject={req->
        check(req.getString("app_code")=="naxa-services" && req.getString("action")=="activate_promoter")
        check(req.getString("identifier")=="NS-12345678" && req.getString("personal_login")==alias)
        check(req.getString("new_password")==password && req.length()==6)
        val ok=!accepted&&req.getString("activation_code")==code
        if(ok)accepted=true
        JSONObject().put("activated",ok)
    }
    suspend fun attempt(v:String)=api.activateVia(" ns-12345678 ",v,password,"\u200E"+alias,receiver)
    check(runCatching{attempt("000000")}.exceptionOrNull() is AuthApiException)
    attempt(code);check(accepted)
    check(runCatching{attempt(code)}.exceptionOrNull() is AuthApiException)
 }
 @Test fun connectedCompose(){
    val client=Client()
    val card=runBlocking{client.join()}
    val source="sale:"+cfg.getJSONArray("sources").getString(index+1)
    val ar=index==0
    val auth=session("a")
    val device=Client()
    screen.setContent {
        val config=Configuration(LocalConfiguration.current).apply{setLocale(Locale.forLanguageTag(if(ar)"ar" else "fr"))}
        CompositionLocalProvider(LocalConfiguration provides config,LocalDensity provides Density(LocalDensity.current.density,if(ar)2f else 1f),LocalLayoutDirection provides if(ar) LayoutDirection.Rtl else LayoutDirection.Ltr){
            NaxaServicesTheme(light=!ar){
                androidx.compose.foundation.layout.Column(Modifier.verticalScroll(rememberScrollState())){
                    ConnectedCard(auth,site,program,listOf(source to "TEST"),device::post)
                }
            }
        }
    }
    fun waitFor(label:String){
        screen.waitUntil(15000){screen.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()}
    }
    val read=if(ar)"تحديث البطاقة" else "Actualiser la carte"
    val confirm=if(ar)"تأكيد" else "Confirmer"
    val credit=if(ar)"تسجيل العملية · TEST" else "Créditer · TEST"
    val use=if(ar)"استخدام المكافأة" else "Utiliser l’avantage"
    screen.onNodeWithText(read).assertIsNotEnabled()
    screen.onNode(hasSetTextAction()).performScrollTo().performTextInput(card)
    screen.onNodeWithText(read).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    waitFor(credit)
    screen.onNodeWithText(credit).performScrollTo().assertHasClickAction().performClick()
    screen.onNodeWithText(confirm).performClick()
    waitFor(use)
    screen.onNodeWithText(use).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    screen.onNodeWithText(confirm).performClick()
    waitFor(if(ar)"المستخدم 1 · للمراجعة 0" else "Utilisés 1 · À régulariser 0")
    check(runBlocking{client.web("refresh").getLong("available")}==0L)
 }
}