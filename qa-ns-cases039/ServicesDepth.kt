package cm.naxa.naxaservices

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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

    private fun present(d:AppRoute,expected:String) {
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.FRENCH)}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val prefs=NaxaServicesPreferences(local)
        val localOnly=d==AppRoute.LOCAL_ACCOUNT || d==AppRoute.LOCAL_SITES
        offline.value=localOnly
        target.value=d
        ui.setContent {
            val user=AuthAccount(member,"QA",role.value,org,"Atelier","multi_site_network","fr",sites.value,
                sites.value.map{AuthSite(it,"",if(it==a)"Nord" else "Sud","","")},"coiffure")
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx){
                NaxaServicesTheme(light=true){
                    Surface(Modifier.fillMaxSize()){
                        ErpScreen(offline.value,target.value,api,AuthSession("","",3600L,false,user,"synthetic"),repo,
                            "QA",user.roleCode,true,{}, {opened.value=it;target.value=it},{loggedOut.value=true},null,{},prefs,"fr",{},{},"coiffure",{},false,0,{},{})
                    }
                }
            }
        }
        ui.waitForIdle()
        ui.onNodeWithText("Accès non autorisé").assertDoesNotExist()
        ui.onNodeWithTag("ns-header-actions").assertHasClickAction()
        fun visible(title:String){
            val nodes=ui.onAllNodesWithText(title)
            check((0 until nodes.fetchSemanticsNodes().size).any{ nodes[it].isDisplayed() }){"missing title "+d.name}
        }
        if(d==AppRoute.DASHBOARD){
            val greeting=hasText("Bonjour,",substring=true) or hasText("Bonsoir,",substring=true)
            ui.onNode(greeting).assertIsDisplayed()
        }else visible(expected)
        val count=ui.onAllNodes(hasClickAction()).fetchSemanticsNodes().size
        check(count>=2)
        val img=ui.onRoot().captureToImage().asAndroidBitmap()
        check(img.width>0 && img.height>0)
        ui.activity.openFileOutput("qa-"+d.name+".png",0).use {check(img.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}
        note("DISPLAY "+d.name+" clickable="+count)
        if(d==AppRoute.DASHBOARD || d==AppRoute.APPEARANCE){
            ui.runOnIdle {offline.value=true;role.value="hair_stylist"}
            ui.waitForIdle()
            ui.onNodeWithText("Accès non autorisé").assertDoesNotExist()
            if(d==AppRoute.DASHBOARD)ui.onNode(hasText("Bonjour,",substring=true) or hasText("Bonsoir,",substring=true)).assertIsDisplayed()
            else visible(expected)
            ui.onNodeWithTag("ns-active-organization").assertIsDisplayed()
            note("PASS "+d.name+" common role offline")
            return
        }
        if(d==AppRoute.LOCAL_ACCOUNT){
            ui.onNodeWithText(expected).performScrollTo().performClick()
            check(loggedOut.value)
        }
        if(d==AppRoute.LOCAL_SITES){
            ui.runOnIdle{sites.value=emptyList()}
            ui.waitForIdle()
            visible("Aucun site affecté")
            ui.onNodeWithText("Nord").assertDoesNotExist()
            ui.onNodeWithText("Sud").assertDoesNotExist()
        }
        val restrictOffline=d in setOf(AppRoute.HELP,AppRoute.SETTINGS,AppRoute.NOTIFICATIONS,AppRoute.LIVECHAT)
        ui.runOnIdle{
            if(localOnly)offline.value=false else if(restrictOffline)offline.value=true
            else role.value=if(d==AppRoute.SERVICES || d==AppRoute.CUSTOMERS)"stock_manager" else "hair_stylist"
        }
        ui.waitForIdle()
        ui.onNodeWithText("Accès non autorisé").assertIsDisplayed()
        ui.onNodeWithText("Retour à l’accueil").assertIsEnabled().performClick()
        ui.waitForIdle()
        check(opened.value==AppRoute.DASHBOARD)
        ui.onNodeWithText("Accès non autorisé").assertDoesNotExist()
        ui.onNode(hasText("Bonjour,",substring=true) or hasText("Bonsoir,",substring=true)).assertIsDisplayed()
        note("PASS "+d.name+" denied then dashboard")
    }
    private fun fr(id:Int):String{
        val ctx=ui.activity
        return ctx.createConfigurationContext(android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.FRENCH)}).getString(id)
    }
    @Test fun caseDASHBOARD(){present(AppRoute.DASHBOARD,"")}
    @Test fun caseCASH(){present(AppRoute.CASH,fr(R.string.cash_local_title))}
    @Test fun caseTEAM(){present(AppRoute.TEAM,fr(R.string.team_access_admin_title))}
    @Test fun caseSECURITY(){present(AppRoute.SECURITY,fr(R.string.recovery_queue_title))}
    @Test fun caseSERVICES(){present(AppRoute.SERVICES,"Catalogue métier des prestations")}
    @Test fun caseCUSTOMERS(){present(AppRoute.CUSTOMERS,"Clients")}
    @Test fun caseCUSTOMER_PROMOTIONS(){present(AppRoute.CUSTOMER_PROMOTIONS,"Parrainage client et roue")}
    @Test fun caseNOTIFICATIONS(){present(AppRoute.NOTIFICATIONS,"Centre de notifications")}
    @Test fun caseSTOCK(){present(AppRoute.STOCK,"Stocks et consommables")}
    @Test fun caseREPORTS(){present(AppRoute.REPORTS,"Bilans")}
    @Test fun caseORGANIZATION(){present(AppRoute.ORGANIZATION,"Organisation et modèle d’exploitation")}
    @Test fun caseNETWORK(){present(AppRoute.NETWORK,"Pilotage du réseau")}
    @Test fun caseSITES(){present(AppRoute.SITES,"Points de vente autonomes")}
    @Test fun caseWORKSTATIONS(){present(AppRoute.WORKSTATIONS,"Emplacements et postes de travail")}
    @Test fun caseHELP(){present(AppRoute.HELP,"Assistance et briefings")}
    @Test fun caseLIVECHAT(){present(AppRoute.LIVECHAT,"Livechat et assistance")}
    @Test fun caseAPPEARANCE(){present(AppRoute.APPEARANCE,"Apparence et mode nuit")}
    @Test fun caseBILLING(){present(AppRoute.BILLING,"Facturation, crédits et remboursements")}
    @Test fun caseSUBSCRIPTIONS(){present(AppRoute.SUBSCRIPTIONS,"Abonnement NAXA SERVICES")}
    @Test fun casePURCHASES(){present(AppRoute.PURCHASES,"Achats, fournisseurs et comptabilité")}
    @Test fun caseTAXES(){present(AppRoute.TAXES,"Taxes et impôts")}
    @Test fun caseCHARGES(){present(AppRoute.CHARGES,"Charges, échéances et trésorerie")}
    @Test fun caseOBJECTIVES(){present(AppRoute.OBJECTIVES,"Pilotage et objectifs")}
    @Test fun caseTEAM_PERFORMANCE(){present(AppRoute.TEAM_PERFORMANCE,"Présences, horaires et rémunérations variables")}
    @Test fun caseSETTINGS(){present(AppRoute.SETTINGS,"Paramètres et synchronisation")}
    @Test fun caseLOCAL_ACCOUNT(){present(AppRoute.LOCAL_ACCOUNT,fr(R.string.sign_out))}
    @Test fun caseLOCAL_SITES(){present(AppRoute.LOCAL_SITES,"Nord")}
    @Test fun caseACTIVITY_SETUP(){
        val choose=mutableStateOf(false)
        val busy=mutableStateOf(false)
        var value=""
        ui.setContent { NaxaServicesTheme(light=true){
            ActivitySelectionScreen("en","coiffure",choose.value,busy.value,null,{loggedOut.value=true},{value=it})
        }}
        ui.onNodeWithText("Confirm activity").assertDoesNotExist()
        ui.onNodeWithText("Sign out").performScrollTo().performClick()
        check(loggedOut.value)
        ui.runOnIdle {choose.value=true;busy.value=true}
        ui.onNodeWithText("Saving…").assertIsNotEnabled()
        check(value=="")
        ui.runOnIdle {busy.value=false}
        ui.onNodeWithText("Confirm activity").performScrollTo().performClick()
        check(value=="coiffure")
        note("PASS ACTIVITY_SETUP refused busy and authorized")
    }
}
