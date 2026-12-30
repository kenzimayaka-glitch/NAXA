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


    private fun search(lang:String) {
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

                    ErpScreen(false,AppRoute.MENU,api,session,repo,
                      "Fiction","promoter",lang!="ar",{},{next=it},{error("logout")},null,{},prefs,lang,{}, {},null,{},false,0,{},{})
                }
            }
        }
        ui.waitForIdle()
        val field=ui.onNodeWithTag("ns-module-search")
        field.assertIsDisplayed()
        fun width()=field.fetchSemanticsNode().boundsInRoot.width
        val before=width()
        ui.mainClock.autoAdvance=false
        field.performSemanticsAction(SemanticsActions.RequestFocus)
        ui.mainClock.advanceTimeBy(96)
        val mid=width()
        ui.mainClock.advanceTimeBy(270)
        val end=width()
        ui.mainClock.autoAdvance=true
        android.util.Log.i("NsDepth","$lang width=$before,$mid,$end dpScreen="+config.screenWidthDp)
        if(lang=="ar") check(before==mid && mid==end)
        else check(before<mid && mid<end)
        val query=when(lang){"en"->"Inventory";"ar"->"المخزون";else->"Stocks"}
        field.performTextInput(query)
        field.performImeAction()
        ui.waitForIdle()
        field.assertIsNotFocused().assertTextContains(query)
        check(width()==end)
        val stock=hasTestTag("ns-module-STOCK")
        ui.onNodeWithTag("ns-module-menu").performScrollToNode(stock)
        ui.onNode(stock).assertIsDisplayed().performClick()
        ui.runOnIdle {check(next==AppRoute.STOCK)}
        android.util.Log.i("NsDepth","PASS $lang IME retained + STOCK")
    }
    @Test fun frenchSearch()=search("fr")
    @Test fun englishSearch()=search("en")
    @Test fun arabicSearch()=search("ar")
}
