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


    private val org=UUID.randomUUID().toString()
    private val site=UUID.randomUUID().toString()
    private val member=UUID.randomUUID().toString()
    private val user=AuthAccount(member,"Test","promoter",org,"Institution","multi_site_network","fr",
        listOf(site),listOf(AuthSite(site,"A","Test","","")))
    private val s=AuthSession("lab","",600,false,user,"terminal",android.os.SystemClock.elapsedRealtime()+600000L)

    private val target=mutableStateOf(AppRoute.TEAM)
    private fun scenario(lang:String){
        check(BuildConfig.AUTH_FUNCTION_URL=="https://services.invalid/naxa-services-auth")
        val config=android.content.res.Configuration(ui.activity.resources.configuration).apply{
            setLocale(Locale.forLanguageTag(lang))
            fontScale=if(lang=="ar")2f else 1f
        }
        val local=workspaceContext(ui.activity,config)

        val db=Room.inMemoryDatabaseBuilder(ui.activity,NsServicesDatabase::class.java).build()
        val repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,member,s.deviceId))
        val api=AuthApi(ui.activity)
        val prefs=NaxaServicesPreferences(ui.activity)
        val session=s.copy(account=user.copy(defaultLocale=lang))
        val routes=listOf(AppRoute.TEAM,AppRoute.ORGANIZATION,AppRoute.NETWORK,AppRoute.SITES,AppRoute.SUBSCRIPTIONS,AppRoute.PURCHASES,AppRoute.TEAM_PERFORMANCE,AppRoute.CUSTOMER_PROMOTIONS,AppRoute.LOCAL_ACCOUNT,AppRoute.LOCAL_SITES)
        val seen=mutableSetOf<String>()
        ui.setContent{
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
             LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,config.fontScale),
             LocalLayoutDirection provides if(lang=="ar")LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
                    val dest=target.value
                    key(dest){
                      ErpScreen(dest==AppRoute.LOCAL_SITES || dest==AppRoute.LOCAL_ACCOUNT,dest,api,session,repo,
                      "Fiction","promoter",lang!="ar",{},{error("unexpected navigation")},{error("logout")},null,{},prefs,lang,{}, {},null,{},false,0,{},{})
                    }
                }
            }
        }
        val bad=mutableListOf<String>()
        for(r in routes){
            ui.runOnIdle { target.value=r }
            ui.waitForIdle()
            val lines=ui.onAllNodes(hasAnyAncestor(hasScrollAction()) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),useUnmergedTree=true)
                .fetchSemanticsNodes().filter{it.boundsInRoot.width>0 && it.boundsInRoot.height>0}
                .flatMap{it.config[SemanticsProperties.Text].map { line->line.text }}.filter{it.isNotBlank()}
            val expected=when(r){
                AppRoute.TEAM -> local.getString(R.string.team_access_admin_title)
                AppRoute.ORGANIZATION -> when(lang){"ar"->"المؤسسة ونموذج التشغيل";"en"->"Organization and operating model";else->"Organisation et modèle"}
                AppRoute.NETWORK -> when(lang){"ar"->"نظرة عامة على الشبكة";"en"->"Network overview";else->"Pilotage du réseau"}
                AppRoute.SITES -> when(lang){"ar"->"مواقع مستقلة";"en"->"Independent locations";else->"Points de vente autonomes"}
                AppRoute.PURCHASES -> when(lang){"ar"->"المشتريات";"en"->"Purchases";else->"Achats"}
                AppRoute.TEAM_PERFORMANCE -> when(lang){"ar"->"الحضور";"en"->"Attendance";else->"Présences"}
                AppRoute.SUBSCRIPTIONS -> "NAXA SERVICES"
                AppRoute.LOCAL_ACCOUNT -> "Fiction"
                AppRoute.LOCAL_SITES -> "Test"
                else -> null
            }
            val ok=(expected==null || lines.any{it.contains(expected)}) && lines.isNotEmpty() && seen.add(lines.joinToString()) &&
                listOf("دخول غير مصرح به","Accès non autorisé","Access denied").all{ui.onAllNodesWithText(it).fetchSemanticsNodes().isEmpty()} &&
                (lang!="ar" || lines.any{l->l.any{it in '\u0600'..'\u06ff'}})
            if(!ok)bad.add(r.name)
            android.util.Log.i("NsDepth","$lang $r ok=$ok "+lines.take(4).joinToString("|").take(122))
        }
        check(bad.isEmpty()){bad.toString()}
    }
    @Test fun promoteur()=scenario("fr")
    @Test fun international()=scenario("en")
    @Test fun compact()=scenario("ar")
}
