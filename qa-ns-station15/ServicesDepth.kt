package cm.naxa.naxaservices

import org.json.JSONObject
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
    private val sites=mutableStateOf(listOf(a,b))
    private val role=mutableStateOf("promoter")
    private lateinit var db:NsServicesDatabase
    private lateinit var repo:NaxaServicesLocalRepository
    private fun note(value:String) { android.util.Log.i("NsDepth",value) }
    @Before fun start(){
        db=Room.inMemoryDatabaseBuilder(ui.activity.applicationContext,NsServicesDatabase::class.java).allowMainThreadQueries().build()
        repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,member,"synthetic"))
    }
    @After fun close(){db.close()}
    private val target=mutableStateOf(AppRoute.MENU)
    private val offline=mutableStateOf(false)
    private val opened=mutableStateOf<AppRoute?>(null)
    private val loggedOut=mutableStateOf(false)

    private fun tag(key:String)=ui.onNodeWithTag(key)
    private fun go(key:String):SemanticsNodeInteraction{
        tag("workspace-org-list").performScrollToNode(hasTestTag(key))
        return tag(key).performScrollTo().assertIsDisplayed()
    }
    private fun station(lang:String,labels:List<String>){
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.forLanguageTag(lang))}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val user=AuthAccount(member,"QA","promoter",org,"Salon","multi_site_network",lang,listOf(a,b),
            listOf(AuthSite(a,"","Nord","",""),AuthSite(b,"","Sud","","")),"coiffure")
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,if(lang=="ar")2f else 1f),
                LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface(Modifier.fillMaxSize()){
                        OrganizationWorkspaceContent(Modifier,AppRoute.WORKSTATIONS,repo,api,
                            AuthSession("","",3600L,false,user.copy(roleCode=role.value),"synthetic"),{})
                    }
                }
            }
        }
        val types=listOf("hair_chair","pressing_counter","pressing_workshop","reception","cashier")
        go("station-code").performTextReplacement("Draft")
        types.forEachIndexed { i,key->
            val button=go("station-type-"+key)
            val size=button.fetchSemanticsNode().size
            check(size.height>=96 && size.width>=96)
            button.performClick().assertIsSelected().assertTextContains(labels[i],substring=true)
            if(i>0) tag("station-type-"+types[i-1]).assertIsNotSelected()
        }
        note("PASS station five types "+lang)
        val list=tag("workspace-org-list")
        list.performScrollToNode(hasText("Nord"))
        ui.onNodeWithText("Nord").performScrollTo().performClick()
        ui.onNodeWithText("Sud").performClick()
        check(go("station-code").fetchSemanticsNode().config[SemanticsProperties.EditableText].text.isEmpty())
        go("station-type-hair_chair").assertIsSelected()
        ui.runOnIdle{role.value="cashier"}
        go("station-type-cashier").assertIsNotEnabled()
        go("station-name").assertIsNotEnabled()
        runBlocking{check(repo.dao.observePendingOutboxCount(org).first()==0)}
        note("PASS station site role "+lang)
    }
    @Test fun arStation(){station("ar",listOf("كرسي حلاقة","منضدة المغسلة","ورشة المغسلة","الاستقبال","الصندوق"))}
    @Test fun frStation(){station("fr",listOf("Fauteuil de coiffure","Comptoir du pressing","Atelier du pressing","Réception","Caisse"))}
    @Test fun enStation(){station("en",listOf("Salon chair","Laundry counter","Laundry workshop","Reception","Cash desk"))}
    @Test fun ffStation(){station("ff-CM",listOf("Jooɗorgal ñaawugol sukundu","Jaɓɓorgo lootugol","Nokkuure lootugol","Jaɓɓorgo","Keesu"))}
    @Test fun contractActivation()=runBlocking<Unit>{
        val api=AuthApi(ui.activity)
        val digits=(100000+java.security.SecureRandom().nextInt(900000)).toString()
        val pass="Az3"+UUID.randomUUID().toString()
        val alias="atelier"+UUID.randomUUID().toString().take(6)
        var issued=true
        suspend fun submit()=api.activateVia(" ns-000001 ",digits,pass,alias){body->
            check(body.getString("app_code")=="naxa-services" && body.getString("action")=="activate_promoter")
            check(body.getString("identifier")=="NS-000001" && body.getString("activation_code")==digits)
            check(body.getString("new_password")==pass && body.getString("personal_login")==alias)
            JSONObject().put("activated",issued).also{issued=false}
        }
        submit()
        check(runCatching {submit()}.exceptionOrNull() is AuthApiException)
        note("PASS activation payload refusal on false")
    }
}
