package cm.naxa.naxaservices

import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import com.google.firebase.messaging.RemoteMessage
import cm.naxa.core.notifications.NotificationChannels
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import java.util.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.runner.RunWith

import java.net.*
import java.io.*
import javax.net.ssl.HttpsURLConnection
import java.security.cert.Certificate
@Volatile private var attempts=0
private class Isolated(url:URL): HttpsURLConnection(url) {
    private val sink=ByteArrayOutputStream()
    private val reply by lazy { check(url.host=="services.invalid"); when(JSONObject(sink.toString("UTF-8")).getString("action")){
        "list_workstations"->200 to JSONObject().put("workstations",JSONArray())
        "create_workstation"->{attempts++;409 to JSONObject().put("error","conflict")}
        else ->error("unexpected")
    } }
    override fun getOutputStream():OutputStream=sink
    override fun getResponseCode()=reply.first
    override fun getInputStream():InputStream=reply.second.toString().byteInputStream()
    override fun getErrorStream()=inputStream
    override fun getHeaderFields():Map<String,List<String>> = mapOf("Date" to listOf(
        java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC).format(java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME)))
    override fun getHeaderField(name:String?):String?=null
    override fun connect(){}
    override fun disconnect(){}
    override fun usingProxy()=false
    override fun getCipherSuite()="lab"
    override fun getLocalCertificates():Array<Certificate>?=null
    override fun getServerCertificates():Array<Certificate> = emptyArray()
}

@RunWith(AndroidJUnit4::class)
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()


    private fun mount(lang:String,route:AppRoute) {
        check(BuildConfig.AUTH_FUNCTION_URL=="https://services.invalid/naxa-services-auth")
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang))
            fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)


        val api=AuthApi(ui.activity)
        val prefs=NaxaServicesPreferences(ui.activity)
        val org=UUID.randomUUID().toString()
        val site=UUID.randomUUID().toString()
        val member=UUID.randomUUID().toString()
        val user=AuthAccount(member,"Test","promoter",org,"Institution","multi_site_network",lang,
            listOf(site),listOf(AuthSite(site,"A","Test","","")))
        val session=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)
        val db=Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java).build()
        val repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,member,session.deviceId))
        var next:AppRoute?=null
        ui.setContent{
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
             LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
             LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){

                    ErpScreen(false,route,api,session,repo,
                      "Fiction","promoter",lang!="ar",{},{next=it},{error("logout")},null,{},prefs,lang,{}, {},null,{},false,0,{},{})
                }
            }
        }
        ui.waitForIdle()

    }

    @Test fun conflict(){
        URL.setURLStreamHandlerFactory { scheme ->
          if(scheme!="https") null else object:URLStreamHandler(){
            override fun openConnection(u:URL):URLConnection=Isolated(u)
          }
        }
        mount("en",AppRoute.WORKSTATIONS)
        val list=ui.onNodeWithTag("workspace-org-list")
        fun at(tag:String):SemanticsNodeInteraction {
          list.performScrollToNode(hasTestTag(tag))
          return ui.onNodeWithTag(tag).performScrollTo()
        }
        at("station-code").performTextInput("C1")
        at("station-name").performTextInput("Studio")
        ui.runOnUiThread{ui.activity.currentFocus?.clearFocus()}
        list.performScrollToNode(hasText("Add workstation"))
        ui.onNodeWithText("Add workstation").performScrollTo().performClick()
        ui.waitUntil(6000){attempts==1}
        ui.waitForIdle()
        at("station-error").assertTextContains("Workstation conflict",substring=true)
        at("station-name").assertTextContains("Studio")
        at("station-code").assertTextContains("C1").performTextReplacement("C2")
        list.performScrollToNode(hasText("Add workstation"))
        ui.onNodeWithText("Add workstation").performScrollTo().assertIsEnabled()
        ui.onNodeWithTag("station-error").assertDoesNotExist()
        check(attempts==1)
        android.util.Log.i("NsDepth","PASS 409 explicit rejection, input retained and correction possible")
    }
    @Test fun pendingCard(){
        fun uuid()=UUID.randomUUID().toString()
        val org=uuid();val site=uuid();val prog=uuid();val card=uuid();val sale=uuid()
        val user=AuthAccount(uuid(),"Test","promoter",org,"Institution","multi_site_network","fr",listOf(site),listOf(AuthSite(site,"A","Test","","")),cardGrants=mapOf("$site:points" to prog))
        val session=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)
        var credits=0
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{setLocale(Locale.FRENCH)}
        val local=workspaceContext(ui.activity,config)
        ui.setContent{
         CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local){
          NaxaServicesTheme(light=true){Column(Modifier.verticalScroll(rememberScrollState())){
            ConnectedCard(session,site,prog,listOf("sale:$sale" to "Ticket")){body,_->
              if(body.getString("action")=="earn"){check(body.getString("source")==sale);credits++}
              JSONObject().put("brand","A").put("site","B").put("program","C").put("card",card)
                .put("benefit","Test").put("reminders",false).put("used","0").put("target","10")
                .put("cumulative","0").put("available","0").put("review","0").put("history",JSONArray())
                .put("pendingApproval",credits==1)
            }
          }}
         }
        }
        ui.onNodeWithTag("card-input").performTextInput(card)
        ui.onNodeWithTag("card-fetch").performScrollTo().performClick()
        ui.onNodeWithText("Ticket",substring=true).performScrollTo().performClick()
        ui.onNodeWithText("Confirmer").performClick()
        ui.onNodeWithText("Aucun point ajouté",substring=true).performScrollTo().assertIsDisplayed()
        check(credits==1)
        android.util.Log.i("NsDepth","PASS named card pending visible, no credit claimed")
    }
}
