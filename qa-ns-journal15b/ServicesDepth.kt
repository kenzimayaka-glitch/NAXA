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
    private val org=UUID.randomUUID().toString()
    private val member=UUID.randomUUID().toString()
    private val a=UUID.randomUUID().toString()
    private val b=UUID.randomUUID().toString()

    private val program=UUID.randomUUID().toString()
    private val card=UUID.randomUUID().toString()
    private fun reply()=JSONObject().put("card",card).put("brand","TEST").put("program","POINTS").put("site","S")
        .put("benefit","TEST").put("reminders",false).put("cumulative","12").put("target","10").put("used","1")
        .put("available","0").put("review","0").put("history",JSONArray().also{rows->
            for(kind in listOf("reverse","used","earn"))rows.put(JSONObject().put("kind",kind)
                .put("amount",if(kind=="used") "0" else "12000").put("stamp","2026-12-29T10:31:00.000Z"))
        })
    private fun session(lang:String)=AuthSession("synthetic","",3600,false,
        AuthAccount(member,"QA","promoter",org,"Salon","multi_site_network",lang,listOf(a,b),
        listOf(AuthSite(a,"","Nord","",""),AuthSite(b,"","Sud","","")),"coiffure",cardGrants=mapOf("$a:points" to program)))
    private fun inspect(lang:String,labels:List<String>){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        var calls=0
        val user=session(lang)
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.forLanguageTag(lang))}
        val local=workspaceContext(ctx,config)
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,if(lang=="ar")2f else 1f),
                LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.verticalScroll(rememberScrollState())){
                            ConnectedCard(user,a,program,emptyList()){body,_->
                                check(body.getString("action")=="read")
                                calls++
                                when(calls){
                                    1->reply()
                                    2->reply().put("available","1")
                                    else->reply().put("history",JSONArray())
                                }
                            }
                        }
                    }
                }
            }
        }
        fun tag(id:String)=ui.onNodeWithTag(id)
        fun read(){
            tag("card-fetch").performScrollTo().assertHeightIsAtLeast(48.dp).assertIsEnabled().performClick()
            ui.waitForIdle()
        }
        tag("card-input").performScrollTo().performTextInput(card)
        ui.activity.runOnUiThread { ui.activity.currentFocus?.let{ v->
            ui.activity.getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(v.windowToken,0)
        }}
        ui.waitForIdle()
        read()
        for(i in 0..2){
            tag("card-row-$i").performScrollTo().assertIsDisplayed().assertTextContains(labels[i])
            val texts=tag("card-row-$i").fetchSemanticsNode().config[SemanticsProperties.Text]
            check(texts.size==(if(i==1)2 else 3))
            check(texts.any{it.text.contains("XAF")}==(i!=1))
        }
        read()
        tag("card-invalid").performScrollTo().assertIsDisplayed()
        tag("card-row-0").assertDoesNotExist()
        ui.onNodeWithText(labels[3]).assertDoesNotExist()
        read()
        ui.onNodeWithText(labels[4]).performScrollTo().assertIsDisplayed()
        tag("card-invalid").assertDoesNotExist()
        check(calls==3)
        android.util.Log.i("NsDepth","PASS history $lang reversal / used / earn, inconsistent reward denied, retry empty")
    }
    @Test fun francais()=inspect("fr",listOf("Régularisation","Avantage utilisé","Opération créditée","Utiliser l’avantage","Aucune opération pour le moment"))
    @Test fun english()=inspect("en",listOf("Correction","Reward used","Credit recorded","Use reward","No activity yet"))
    @Test fun arabic()=inspect("ar",listOf("تصحيح","مكافأة مستخدمة","عملية مؤهلة","استخدام المكافأة","لا توجد عمليات بعد"))
    @Test fun historicalSdk(){
        for((event,channel) in mapOf("invoice.paid" to NotificationChannels.OPERATIONS,
            "appointment.failed" to NotificationChannels.OPERATIONS,"security.critical" to NotificationChannels.CRITICAL,
            "ai_coach" to NotificationChannels.AI_COACHING,"subscription.payment_failed" to NotificationChannels.SUBSCRIPTION,
            "information" to NotificationChannels.INFORMATION)){
            val eventMessage=RemoteMessage.Builder("synthetic").addData("event_code",event).build()
            check(historicalChannel(eventMessage)==channel)
        }
        android.util.Log.i("NsDepth","PASS FCM SDK RemoteMessage historical classification 6 events, no send")
    }
}
