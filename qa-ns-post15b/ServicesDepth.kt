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
}
