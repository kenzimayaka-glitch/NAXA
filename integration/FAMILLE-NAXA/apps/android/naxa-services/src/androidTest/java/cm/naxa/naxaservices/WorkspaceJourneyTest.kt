package cm.naxa.naxaservices

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import kotlinx.coroutines.flow.first
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.naxaservices.auth.*
import cm.naxa.naxaservices.data.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** No accounts, external writes, or customer records. Uses the actual offline workspace. */
@RunWith(AndroidJUnit4::class)
class WorkspaceJourneyTest {
    @get:Rule val screen=createAndroidComposeRule<MainActivity>()
    @Test fun offlinePressingWorkspace() {
        val activity=screen.activity
        val db=Room.inMemoryDatabaseBuilder(activity,NsServicesDatabase::class.java).build()
        val site=AuthSite("site","A","Akwa","","")
        val account=AuthAccount("member","Atelier","promoter","org","Atelier","single_site_multi_workstation",
            "fr",listOf(site.id),listOf(site),"pressing")
        val session=AuthSession("","",3600,false,account,"local")
        val repo=NaxaServicesLocalRepository(db,LocalQueueOwner("org","member","local"))
        val api=AuthApi(activity)
        val prefs=NaxaServicesPreferences(activity)
        val night=mutableStateOf(false)
        val language=mutableStateOf("fr")
        val capture=InstrumentationRegistry.getArguments().getString("nsCapture")=="true"
        fun frame(name:String) {
            if(!capture) return
            screen.waitForIdle()
            Thread.sleep(600)
            val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            activity.openFileOutput("workspace-$name.png",0).use {
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
            }
            bitmap.recycle()
        }
        try {
            screen.runOnUiThread {
                activity.setContent {
                    var route by remember { mutableStateOf(AppRoute.DASHBOARD) }
                    val light = !night.value
                    val lang=language.value
                    val config=remember(lang) { Configuration(activity.resources.configuration).apply {
                        setLocale(java.util.Locale.forLanguageTag(lang))
                    } }
                    val context=remember(config) { workspaceContext(activity,config) }
                    CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides context) {
                    NaxaServicesTheme(light) {
                        Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
                            ErpScreen(true,route,api,session.copy(account=account.copy(defaultLocale=lang)),repo,account.displayName,account.roleCode,light,
                                {night.value=light},{route=it},{},null,{},prefs,lang,{},{},account.activityProfile,
                                {},false,0,{},{})
                        }
                    }
                    }
                }
            }
            screen.onNodeWithTag("ns-nav-DASHBOARD").assertIsSelected()
            screen.onNodeWithTag("ns-header-drawer").assertIsDisplayed().assertHasClickAction()
            screen.onNodeWithTag("ns-header-actions").assertIsDisplayed().performClick()
            screen.onNodeWithTag("ns-header-theme").assertIsDisplayed().performClick()
            screen.runOnIdle { check(night.value) }
            screen.onNodeWithTag("ns-nav-DASHBOARD").assertIsSelected()
            screen.onNodeWithTag("ns-header-actions").performClick()
            screen.onNodeWithTag("ns-header-theme").performClick()
            screen.runOnIdle { check(!night.value) }
            frame("home")
            for(name in listOf("AGENDA","PRESSING","CASH","menu")) {
                screen.onNodeWithTag("ns-nav-"+name).performClick().assertIsSelected()
                frame(name)
                if(name=="AGENDA" || name=="PRESSING") {
                    val trigger=if(name=="AGENDA") "ns-new-booking" else "ns-new-ticket"
                    screen.onNodeWithTag(trigger).performScrollTo().performClick()
                    screen.onNodeWithText("Fermer").assertIsDisplayed()
                    screen.onNodeWithText("Nom du client",useUnmergedTree=true).assertIsDisplayed()
                    frame(name+"-sheet")
                    screen.onNodeWithText("Fermer").performClick()
                    screen.waitForIdle()
                }
            }
            screen.onNodeWithTag("ns-module-menu").assertIsDisplayed()
            screen.onNodeWithTag("ns-nav-DASHBOARD").performClick()
            screen.onNodeWithTag("ns-header-drawer").performClick()
            screen.waitForIdle()
            frame("drawer")
            screen.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
            screen.waitForIdle()
            screen.runOnUiThread { night.value=true }
            frame("dark")
            screen.runOnUiThread { language.value="en" }
            screen.onNodeWithTag("ns-nav-CASH").performClick()
            screen.onNodeWithText("Offline").assertIsDisplayed()
            frame("cash-en")
            screen.runOnUiThread { language.value="fr"; night.value=false }
            screen.onNodeWithTag("ns-nav-PRESSING").performClick()
            val start=System.currentTimeMillis()+3600000L
            kotlinx.coroutines.runBlocking {
                suspend fun book()=repo.createAppointment("org","site",null,"Client test","Retrait","member",start,start+1800000L,0L,"member")
                book()
                check(runCatching { book() }.exceptionOrNull() is IllegalArgumentException)
                check(repo.dao.observeAppointments("org","site").first().size==1)
                val ticket=repo.createPressingOrder("org","site",null,"Client test","","Deux chemises",3000L,0L,start,"member")
                suspend fun readTicket()=checkNotNull(repo.dao.findPressingOrder(ticket.id,"org","site"))
                check(repo.dao.findPressingOrder(ticket.id,"org","other")==null)
                check(repo.dao.findPressingOrder(ticket.id,"other","site")==null)
                screen.waitUntil(10000) { screen.onAllNodesWithTag("ns-lookup").fetchSemanticsNodes().isNotEmpty() }
                val ticketList = screen.onNodeWithTag("ns-ticket-list")
                ticketList.performScrollToNode(hasText(ticket.ticketNumber))
                screen.onNodeWithText(ticket.ticketNumber).assertIsDisplayed()
                screen.onNodeWithTag("ns-ticket").assertExists()
                ticketList.performScrollToNode(hasTestTag("ns-lookup"))
                val lookup = screen.onNodeWithTag("ns-lookup")
                val onlyReady = screen.onNodeWithTag("ns-lookup-filter")
                lookup.performScrollTo().performTextReplacement("absent")
                screen.onNodeWithTag("ns-ticket").assertDoesNotExist()
                ticketList.performScrollToNode(hasText("Aucun ticket pour cette recherche."))
                screen.onNodeWithText("Aucun ticket pour cette recherche.").assertIsDisplayed()
                ticketList.performScrollToNode(hasTestTag("ns-lookup"))
                lookup.performTextReplacement("test client")
                ticketList.performScrollToNode(hasText(ticket.ticketNumber))
                screen.onNodeWithText(ticket.ticketNumber).assertIsDisplayed()
                screen.onNodeWithTag("ns-ticket").assertExists()
                ticketList.performScrollToNode(hasTestTag("ns-lookup"))
                lookup.performTextClearance()
                lookup.performImeAction()
                screen.waitForIdle()
                onlyReady.performScrollTo().performClick().assertIsOn()
                screen.onNodeWithTag("ns-ticket").assertDoesNotExist()
                ticketList.performScrollToNode(hasText("Aucun ticket pour cette recherche."))
                screen.onNodeWithText("Aucun ticket pour cette recherche.").assertIsDisplayed()
                ticketList.performScrollToNode(hasTestTag("ns-lookup"))
                onlyReady.performClick().assertIsOff()
                ticketList.performScrollToNode(hasText(ticket.ticketNumber))
                screen.onNodeWithText(ticket.ticketNumber).assertIsDisplayed()
                screen.onNodeWithTag("ns-ticket").assertExists()
                frame("received")
                repo.advancePressingOrder(ticket,"member","Lavage")
                check(runCatching { repo.advancePressingOrder(ticket,"member","Lavage") }.exceptionOrNull() is IllegalArgumentException)
                check(readTicket().status=="in_progress")
                frame("processing")
                repo.advancePressingOrder(readTicket(),"member","Repassage terminé")
                check(readTicket().status=="ready")
                ticketList.performScrollToNode(hasTestTag("ns-lookup-filter"))
                onlyReady.performScrollTo().performClick().assertIsOn()
                ticketList.performScrollToNode(hasText(ticket.ticketNumber))
                screen.onNodeWithText(ticket.ticketNumber).assertIsDisplayed()
                screen.onNodeWithTag("ns-ticket").assertExists()
                ticketList.performScrollToNode(hasTestTag("ns-lookup-filter"))
                onlyReady.performScrollTo().performClick().assertIsOff()
                frame("ready")
                repo.advancePressingOrder(readTicket(),"member","Remise au comptoir")
                check(readTicket().status=="picked_up")
                check(repo.dao.observePressingStatusEvents(ticket.id,"org","site").first().size==3)
                frame("pickup")
                val register=repo.openCashSession("org","site","C1","Akwa",0L,"member")
                val sale=repo.recordSale("org","site",register.id,"Deux chemises",3000L,"mobile_money","member").first
                check(repo.dao.findSale("org","site",sale.id)==sale)
                check(repo.dao.findSale("org","other",sale.id)==null)
                check(repo.dao.findSale("other","site",sale.id)==null)
                check(paymentEvidence(sale.status,sale.paymentMethod,false).contains("déclaré reçu"))
                check(repo.dao.confirmedCashSalesTotal("org","site",register.id)==0L)
                val record=cashReceiptRecord(sale)
                check(record.reference==sale.saleNumber && record.amountXaf==3000L)
                for(en in listOf(false,true)) {
                    val file=java.io.File(activity.filesDir,if(en) "test-en.pdf" else "test-fr.pdf")
                    try {
                        file.writeBytes(receiptPdfBytes(record,"Atelier · TEST",en))
                        android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(file,android.os.ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                            check(pdf.pageCount==1)
                            pdf.openPage(0).use { page -> check(page.width==595 && page.height==842) }
                        }
                    } finally { if(!capture) file.delete() }
                }
                val legacy=sale.copy(id="legacy",saleNumber="LEGACY",status="pending")
                repo.dao.insertSale(legacy)
                repo.cancelPendingMobileMoneySale("org","site",legacy.id,"Annulation de test","member")
                check(repo.dao.findSale("org","site",legacy.id)?.status=="cancelled")
                check(runCatching { repo.cancelPendingMobileMoneySale("org","site",legacy.id,"Deuxième geste","member") }.exceptionOrNull() is IllegalArgumentException)
            }
            screen.onNodeWithTag("ns-nav-CASH").performClick()
            frame("register")
            screen.onNodeWithTag("ns-nav-AGENDA").performClick()
            frame("booked")
            screen.onNodeWithTag("ns-nav-menu").performClick()
            screen.onNodeWithTag("ns-module-menu").performScrollToNode(hasTestTag("ns-module-CUSTOMERS"))
            screen.onNodeWithTag("ns-module-CUSTOMERS").performClick()
            val nameField=screen.onNodeWithTag("ns-customer-name")
            nameField.performScrollTo().performTextReplacement("Brouillon local")
            screen.onNodeWithTag("ns-nav-DASHBOARD").performClick()
            screen.onNodeWithTag("ns-nav-menu").performClick()
            nameField.performScrollTo().assertTextContains("Brouillon local")
            frame("draft")
            screen.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
            screen.waitForIdle()
            screen.onNodeWithTag("ns-module-menu").assertIsDisplayed()
            frame("return")
        } finally {
            screen.runOnUiThread { activity.setContent {} }
            db.close()
        }
    }
}
