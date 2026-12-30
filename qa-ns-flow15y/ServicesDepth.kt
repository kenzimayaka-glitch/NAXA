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
    @Test fun menuMotion(){
        mount("fr",AppRoute.MENU)
        val trigger=ui.onNodeWithTag("ns-header-actions")
        val anchor=trigger.fetchSemanticsNode().boundsInRoot
        ui.mainClock.autoAdvance=false
        trigger.performClick()
        ui.mainClock.advanceTimeBy(64)
        val item=ui.onNodeWithTag("ns-settings")
        item.assertExists()
        ui.mainClock.advanceTimeBy(340)
        item.assertIsDisplayed()
        check(anchor==trigger.fetchSemanticsNode().boundsInRoot)
        ui.mainClock.autoAdvance=true
        item.performClick()
        ui.waitForIdle()
        item.assertDoesNotExist()
        android.util.Log.i("NsDepth","PASS menu attached mid opening, stable anchor, click closes")
    }
    @Test fun reveal(){
        val busy=mutableStateOf(false)
        ui.setContent{NaxaServicesTheme(light=true){RecoveryQueueProgress(busy.value)}}
        val sk=ui.onNodeWithTag("ns-queue-placeholder")
        sk.assertDoesNotExist()
        ui.mainClock.autoAdvance=false
        ui.runOnIdle{busy.value=true}
        ui.mainClock.advanceTimeBy(80)
        val mid=sk.fetchSemanticsNode().boundsInRoot.height
        ui.mainClock.advanceTimeBy(200)
        val end=sk.fetchSemanticsNode().boundsInRoot.height
        check(mid>0 && mid<end)
        ui.runOnIdle{busy.value=false}
        ui.mainClock.advanceTimeBy(240)
        sk.assertDoesNotExist()
        ui.mainClock.autoAdvance=true
        android.util.Log.i("NsDepth","PASS queue 0,$mid,$end,0")
    }
    @Test fun billing(){
        mount("en",AppRoute.BILLING)
        val list=ui.onNodeWithTag("bill-list")
        fun at(tag:String):SemanticsNodeInteraction{
            list.performScrollToNode(hasTestTag(tag))
            return ui.onNodeWithTag(tag).performScrollTo()
        }
        for(type in listOf("credit_note","refund_due")){
            at("billing-type-"+type).performClick().assertIsSelected()
            at("bill-save").performClick()
            at("bill-error").assertIsDisplayed()
            android.util.Log.i("NsDepth","PASS $type invalid refused")
        }
    }
}
