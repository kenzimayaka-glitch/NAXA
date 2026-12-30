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
    private val reply by lazy { check(url.host=="services.invalid"); val body=JSONObject(sink.toString("UTF-8"))
        check(body.length()==4 && body.getString("action")=="sample_review" && body.getBoolean("consent") && body.getString("app_code")=="naxa-services" && body.has("org"))
        attempts++
        200 to JSONObject().put("status","pilot_result").put("requiresHumanDecision",true)
         .put("order",JSONArray(if(attempts==1) servicesSignals.reversed() else List(5){"stock_review"}))
    }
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


    private fun demo(lang:String){
        URL.setURLStreamHandlerFactory { scheme -> if(scheme!="https") null else object:URLStreamHandler(){
            override fun openConnection(u:URL):URLConnection=Isolated(u)
        }}
        mount(lang,AppRoute.AI_INSIGHTS)
        val list=ui.onNodeWithTag("insights-list")
        fun button(id:String):SemanticsNodeInteraction{
            list.performScrollToNode(hasTestTag(id))
            return ui.onNodeWithTag(id).performScrollTo()
        }
        button("pilot-open").performClick()
        ui.onNodeWithTag("pilot-cancel").performClick()
        check(attempts==0)
        fun allow(){
            button("pilot-open").performClick()
            ui.onNodeWithTag("pilot-agree").performClick()
        }
        allow()
        ui.waitUntil(7000){ui.onAllNodesWithTag("pilot-local").fetchSemanticsNodes().isNotEmpty()}
        check(attempts==1)
        button("pilot-local").performClick()
        allow()
        val fallback=when(lang){"ar"->"غير متاح";"en"->"Pilot unavailable";else->"Pilote indisponible"}
        ui.waitUntil(7000){ui.onAllNodesWithText(fallback,substring=true).fetchSemanticsNodes().isNotEmpty()}
        button("pilot-status").assertTextContains(fallback,substring=true)
        check(attempts==2)
        android.util.Log.i("NsDepth","PASS $lang AI_INSIGHTS cancel zero, consent once, valid, reset, duplicate rejected locally")
    }
    @Test fun french()=demo("fr")
    @Test fun english()=demo("en")
    @Test fun arabic()=demo("ar")
}
