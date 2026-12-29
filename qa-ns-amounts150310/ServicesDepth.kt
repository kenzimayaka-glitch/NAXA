package cm.naxa.naxaservices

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

    private fun mount(d:AppRoute, lang:String="fr",activity:String="coiffure") {
        check(BuildConfig.AUTH_FUNCTION_URL.isBlank())
        val ctx=ui.activity
        val config=android.content.res.Configuration(ctx.resources.configuration).apply{setLocale(Locale.forLanguageTag(lang))}
        val local=workspaceContext(ctx,config)
        val api=AuthApi(local)
        val prefs=NaxaServicesPreferences(local)
        val user=AuthAccount(member,"QA",role.value,org,"Atelier","multi_site_network",lang,listOf(a),
            listOf(AuthSite(a,"","Nord","","")),activity)
        val s=AuthSession("","",3600L,false,user,"synthetic")
        target.value=d
        ui.setContent {
            CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides local,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,if(lang=="ar")2f else 1f),
                LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
                androidx.activity.compose.LocalActivityResultRegistryOwner provides ctx){
                NaxaServicesTheme(light=lang!="ar"){
                    Surface(Modifier.fillMaxSize()){
                        ErpScreen(false,target.value,api,s,repo,"QA",role.value,true,{}, {opened.value=it;target.value=it},{loggedOut.value=true},null,{},prefs,lang,{},{},activity,{},false,0,{},{})
                    }
                }
            }
        }
        ui.waitForIdle()
    }

    private fun tag(name:String)=ui.onNodeWithTag(name)
    private fun go(list:String,id:String):SemanticsNodeInteraction {
        tag(list).performScrollToNode(hasTestTag(id))
        return tag(id).performScrollTo().assertIsDisplayed()
    }
    private fun value(id:String)=tag(id).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private fun quiet(){runBlocking{check(repo.dao.observePendingOutboxCount(org).first()==0)}}
    private fun waitTag(id:String){ui.waitUntil(12000){ui.onAllNodesWithTag(id).fetchSemanticsNodes().isNotEmpty()}}
    private fun pressClose(){
        ui.onNodeWithText("Fermer").performClick()
        ui.waitForIdle()
    }
    @Test fun exactEstimate(){
        check(taxDraftEstimate("١٠٠٠","١٩٫٢٥") == Triple(1000L,"19.25",193L))
        check(taxDraftEstimate("1000","19,25") == taxDraftEstimate("1000","19.25"))
        check(taxDraftEstimate("1000","0")?.third == 0L)
        check(taxDraftEstimate(Long.MAX_VALUE.toString(),"100.0")?.third == Long.MAX_VALUE)
        for(x in listOf("",".","19,","1.2.0","1,-2","-1","+4","1e1","100.00001","12%","NaN","8..")) check(taxDraftEstimate("100",x)==null)
        for(x in listOf("","0","0000","-75","-٠١","10.1","1,000","9223372036854775808")) check(taxDraftEstimate(x,"1")==null)
        note("PASS exact boundaries and decimal separators")
    }
    @Test fun rejectedTaxDraft(){
        mount(AppRoute.TAXES,"ar")
        go("tax-list","tax-base").performTextReplacement("١٠٠٠")
        go("tax-list","tax-rate").performTextReplacement("١٢٫٫٥")
        go("tax-list","tax-save").performClick()
        go("tax-list","tax-status").assertTextEquals("تحقّق من التسمية والأساس والنسبة.")
             .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Assertive))
        go("tax-list","tax-estimate").assertTextContains("—",substring=true)
        check(value("tax-rate")=="١٢٫٫٥")
        go("tax-list","tax-rate").performTextReplacement("١٩٫٢٥")
        tag("tax-status").assertDoesNotExist()
        val txt=go("tax-list","tax-estimate").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        check(!txt.contains("—") && txt.filter{it.isDigit()}.map{it.digitToInt()}==listOf(1,9,3))
        runBlocking { check(repo.dao.observeManagementRecordsByType(org,a,"tax_estimate").first().isEmpty()) }
        quiet()
        note("PASS tax Arabic 200 assertive rejection no draft corrected preview")
    }
    @Test fun rejectSignedInvoice(){
        mount(AppRoute.BILLING,"en")
        check(!BuildConfig.BILLING_SETTLEMENT_ENABLED)
        go("bill-list","bill-person").performTextReplacement("Synthetic")
        go("bill-list","bill-label").performTextReplacement("Local")
        go("bill-list","bill-total").performTextReplacement("-500")
        go("bill-list","bill-save").performClick()
        go("bill-list","bill-error").assertTextEquals("Check the customer, description and amounts.")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Assertive))
        check(value("bill-total")=="-500")
        go("bill-list","bill-total").performTextReplacement("500")
        tag("bill-error").assertDoesNotExist()
        runBlocking { check(repo.dao.observeManagementRecords(org,a).first().isEmpty()) }
        quiet()
        note("PASS bill EN signed rejected no mutation settlement off")
    }
}
