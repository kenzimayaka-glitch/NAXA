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
import androidx.compose.material3.Text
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

@RunWith(AndroidJUnit4::class)
class ServicesDepth {
    @get:Rule val ui=createAndroidComposeRule<ComponentActivity>()
    private fun id()=UUID.randomUUID().toString()
    private val org=id()
    private val member=id()
    private val site=id()
    private val other=id()
    private val first=AuthWorkstation(id(),site,"P1","Atelier","pressing_counter",1,"active")
    private val manager="workstation_manager"
    private fun verify(lang:String,own:Boolean=false) {
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang))
            fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        var stage=0
        var selected by mutableStateOf<AuthWorkstation?>(null)
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
              LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
              LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
            Surface {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)){
                    StationPanel(if(own)null else site,false,{
                        when(stage++){
                            0 -> if(own)listOf(first) else listOf(first,first.copy(siteId=other),first.copy(status="inactive"))
                            1 -> emptyList()
                            2 -> error("PRIVATE_ERROR")
                            else -> listOf(first)
                        }
                    }, selected, if(own)null else { p -> selected=p })
                }
            }
        }}}
        val tag=if(own)"station-own" else "station-choice-0"
        fun shown(id:String){
            ui.waitUntil(6000){ui.onAllNodesWithTag(id).fetchSemanticsNodes().isNotEmpty()}
            ui.onNodeWithTag(id).performScrollTo().assertIsDisplayed()
            ui.onNodeWithText("PRIVATE_ERROR",substring=true).assertDoesNotExist()
        }
        shown(tag)
        ui.onNodeWithTag("station-choice-1").assertDoesNotExist()
        if(!own){
            ui.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp).performClick()
            ui.runOnIdle {
                check(teamScopes(manager,listOf(site),selected)==listOf(ProvisionScope(site,first.id)))
                check(teamScopes(manager,listOf(site,other),selected).isEmpty())
                check(teamScopes(manager,listOf(other),selected).isEmpty())
                check(teamScopes(manager,listOf(site),first.copy(status="inactive")).isEmpty())
                check(teamScopes("cashier",listOf(site,other),selected)==listOf(ProvisionScope(site),ProvisionScope(other)))
            }
        }
        val expected=when(lang){"fr"->"Poste choisi"; "en"->"Selected"; else->"المحطة المحددة"}
        if(!own)ui.onNodeWithText(expected,substring=true).assertExists()
        val bitmap=ui.onRoot().captureToImage().asAndroidBitmap()
        check(bitmap.height>100 && bitmap.width>100)
        File(ui.activity.filesDir,"panel.png").outputStream().use{ check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
        fun refresh()=ui.onNodeWithTag("station-refresh").performScrollTo().performClick()
        refresh()
        shown(if(own)"station-error" else "station-empty")
        ui.onNodeWithTag(tag).assertDoesNotExist()
        ui.runOnIdle{check(selected==null)}
        refresh()
        shown("station-error")
        refresh()
        shown(tag)
        ui.runOnIdle{check(stage==4 && selected==null)}
    }
    @Test fun chooseFR()=verify("fr")
    @Test fun chooseEN()=verify("en")
    @Test fun chooseAR()=verify("ar")
    @Test fun ownAR()=verify("ar",true)
    @Test fun ownFR()=verify("fr",true)
    @Test fun ownEN()=verify("en",true)

    @Test fun form(){
        val seen=java.util.concurrent.atomic.AtomicReference<JSONObject>()
        check(BuildConfig.AUTH_FUNCTION_URL=="https://services.invalid/naxa-services-auth")
        URL.setURLStreamHandlerFactory { proto -> if(proto!="https")null else object: URLStreamHandler(){
            override fun openConnection(u:URL):URLConnection {
                check(u.host=="services.invalid")
                return object:HttpURLConnection(u){
                    private val data=ByteArrayOutputStream()
                    override fun connect() {}
                    override fun disconnect() {}
                    override fun usingProxy()=false
                    override fun getOutputStream():OutputStream=data
                    override fun getResponseCode()=200
                    override fun getInputStream():InputStream {
                        val body=JSONObject(data.toString("UTF-8"))
                        val res=when(body.getString("action")){
                            "list_workstations","my_workstation" -> {
                                val row=JSONObject().put("id",first.id).put("site_id",site).put("name","Atelier")
                                    .put("code","P1").put("kind",first.kind).put("capacity",1).put("status","active")
                                if(body.getString("action")=="my_workstation"){
                                    check(!body.has("site_id") && !body.has("workstation_id"))
                                    JSONObject().put("workstation",row)
                                } else {
                                    check(body.getString("site_id")==site)
                                    JSONObject().put("exclusive_assignment_version",1).put("workstations",JSONArray().put(row))
                                }
                            }
                            "provision_member" -> {
                                check(seen.compareAndSet(null,body))
                                JSONObject().put("login_id","NS-"+id()).put("temporary_password",id())
                            }
                            else -> error("unexpected operation")
                        }
                        return res.toString().byteInputStream()
                    }
                }
            }
        }}
        val api=AuthApi(ui.activity)
        val user=AuthAccount(member,"Pilot","site_manager",org,"Atelier","multi_site_network","fr",
            listOf(site),listOf(AuthSite(site,"A","Nord","","")))
        val session=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)
        ui.setContent { NaxaServicesTheme(light=true) { TeamManagementContent(Modifier,api,session) } }
        ui.onNodeWithTag("grant-role").performScrollTo().performClick()
        ui.onNodeWithText("Responsable de poste").performClick()
        ui.waitUntil(10000){ui.onAllNodesWithTag("station-choice-0").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithTag("grant-name").performScrollTo().performTextInput("Atelier")
        ui.onNodeWithTag("grant-submit").assertIsNotEnabled()
        ui.onNodeWithTag("station-choice-0").performScrollTo().performClick()
        ui.onNodeWithTag("grant-submit").performScrollTo().assertIsEnabled().performClick()
        ui.waitUntil(10000){seen.get()!=null}
        val body=seen.get()
        check(body.getString("role_code")==manager)
        val scopes=body.getJSONArray("scopes")
        check(scopes.length()==1)
        val grant=scopes.getJSONObject(0)
        check(grant.getString("scope_type")=="workstation" && grant.getString("site_id")==site &&
            grant.getString("workstation_id")==first.id)
        runBlocking { check(api.myWorkstation("lab")==first) }
    }
    private fun gauge(lang:String,compact:Boolean){
        var actual by mutableStateOf(0L)
        var goal by mutableStateOf(0L)
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(lang))
            screenWidthDp=if(compact && lang!="ar")320 else 360
            fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
               LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
               LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr) {
               NaxaServicesTheme(light=lang!="ar"){Surface {TargetRing(actual,goal)}}
            }
        }
        val tag=if(compact)"goal-half" else "goal-ring"
        val canvas=ui.onNodeWithTag(tag)
        canvas.assertDoesNotExist()
        ui.runOnIdle { goal=100L }
        canvas.assertIsDisplayed()
        val before=canvas.captureToImage().asAndroidBitmap()
        ui.runOnIdle { actual=50L }
        ui.waitForIdle()
        val mid=canvas.captureToImage().asAndroidBitmap()
        ui.runOnIdle { actual=125L }
        ui.waitForIdle()
        val done=canvas.captureToImage().asAndroidBitmap()
        fun changed(b:android.graphics.Bitmap):Int {
            var total=0
            for(y in 0 until b.height)for(x in 0 until b.width)if(b.getPixel(x,y)!=before.getPixel(x,y))total++
            return total
        }
        check(changed(mid)>0 && changed(mid).toDouble()/changed(done) in 0.40..0.60)
        val percent=java.text.NumberFormat.getPercentInstance(config.locales[0]).apply{minimumFractionDigits=1;maximumFractionDigits=1}
        ui.onNodeWithText(percent.format(1.25)).assertIsDisplayed()
        val image=ui.onRoot().captureToImage().asAndroidBitmap()
        File(ui.activity.filesDir,"panel.png").outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
    }
    @Test fun halfAR()=gauge("ar",true)
    @Test fun halfEN()=gauge("en",true)
    @Test fun ringFR()=gauge("fr",false)
}
