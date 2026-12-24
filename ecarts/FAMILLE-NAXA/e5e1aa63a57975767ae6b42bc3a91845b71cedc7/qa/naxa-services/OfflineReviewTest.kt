package cm.naxa.naxaservices

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import android.content.res.Configuration
import androidx.compose.foundation.layout.safeDrawingPadding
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
class OfflineReviewTest {
    @get:Rule val screen=createAndroidComposeRule<MainActivity>()
    @Test fun renderAuthorizedSurfaces() {
        val activity=screen.activity
        val db=Room.inMemoryDatabaseBuilder(activity,NsServicesDatabase::class.java).build()
        val site=AuthSite("site","A","Akwa","","")
        val account=AuthAccount("member","Atelier","promoter","org","Atelier","single_site_multi_workstation",
            "fr",listOf(site.id),listOf(site),"pressing")
        val session=AuthSession("","",3600,false,account,"local")
        val repo=NaxaServicesLocalRepository(db,LocalQueueOwner("org","member","local"))
        val api=AuthApi(activity)
        val prefs=NaxaServicesPreferences(activity)

        data class Scenario(val route:AppRoute,val language:String,val dark:Boolean,val role:String,val profile:String,val scale:Float)
        val scenario=mutableStateOf(Scenario(AppRoute.DASHBOARD,"fr",false,"promoter","pressing",1f))
        try {
            screen.runOnUiThread {
                activity.setContent {
                    val x=scenario.value
                    key(x) {
                        val config=Configuration(activity.resources.configuration).apply {
                            setLocale(java.util.Locale.forLanguageTag(x.language))
                            fontScale=x.scale
                        }
                        val ctx=remember { workspaceContext(activity,config) }
                        val member=account.copy(defaultLocale=x.language,roleCode=x.role,activityProfile=x.profile)
                        CompositionLocalProvider(LocalConfiguration provides config,LocalContext provides ctx,
                            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                                androidx.compose.ui.platform.LocalDensity.current.density,x.scale)) {
                            check(androidx.activity.compose.LocalActivityResultRegistryOwner.current===activity)
                            NaxaServicesTheme(!x.dark) {
                                Box(Modifier.safeDrawingPadding()) {
                                    ErpScreen(true,x.route,api,session.copy(account=member),repo,member.displayName,x.role,!x.dark,
                                        {},{},{},null,{},prefs,x.language,{},{},x.profile,{},false,0,{},{})
                                }
                            }
                        }
                    }
                }
            }
            val roles="network_manager site_manager cashier receptionist hair_stylist pressing_operator stock_manager accountant workstation_manager".split(" ")
            val scenarios=mutableListOf<Scenario>()
            // Keep the historical 84-image baseline comparable; Charges has a dedicated recipe.
            for(r in (offlineLocalRoutes - AppRoute.CHARGES).sortedBy { it.name }) {
                val profile=if(r==AppRoute.WORK_ORDERS) "couture" else "pressing"
                if(!canAccessConfiguredRoute(r,"promoter",profile))continue
                for(lang in listOf("fr","en"))for(dark in listOf(false,true)) {
                    scenarios+=Scenario(r,lang,dark,"promoter",profile,1f)
                }
                scenarios+=Scenario(r,"fr",false,"promoter",profile,1.5f)
            }
            for(role in roles)scenarios+=Scenario(AppRoute.DASHBOARD,"fr",false,role,if(role=="hair_stylist")"coiffure" else "pressing",1f)
            check(scenarios.size==84)
            val measurements=StringBuilder("route,role,activity,language,dark,fontScale,tab,widthDp,heightDp\n")
            val density=activity.resources.displayMetrics.density
            for(x in scenarios) {
                screen.runOnUiThread { scenario.value=x }
                screen.waitForIdle()
                val tabs=workspaceTabs(offlineLocalRoutes.filter { canAccessConfiguredRoute(it,x.role,x.profile) }.toSet())
                check(tabs.distinct().size==5)
                for(t in tabs) {
                    val node=screen.onNodeWithTag("ns-nav-"+if(t==AppRoute.MENU)"menu" else t.name)
                    val bounds=node.assertHasClickAction().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    check(bounds.width>=48*density-.5f && bounds.height>=48*density-.5f) { "Small touch target $t on $x" }
                    measurements.appendLine(listOf(x.route,x.role,x.profile,x.language,x.dark,x.scale,t,bounds.width/density,bounds.height/density).joinToString(","))
                }
                Thread.sleep(250)
                val shot=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                val label=listOf(x.route.name,x.role,x.profile,x.language,if(x.dark)"dark" else "light",x.scale).joinToString("-")
                activity.openFileOutput("audit-$label.png",0).use {
                    check(shot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
                }
                shot.recycle()
            }
            for((route,role) in listOf(AppRoute.CASH to "receptionist",AppRoute.STOCK to "cashier",
                AppRoute.PRESSING to "accountant",AppRoute.REPORTS to "pressing_operator")) {
                screen.runOnUiThread { scenario.value=Scenario(route,"fr",false,role,"pressing",1f) }
                screen.waitForIdle()
                screen.onNodeWithText("Accès non autorisé").assertIsDisplayed()
            }
            activity.openFileOutput("targets.csv",0).use { it.write(measurements.toString().toByteArray()) }
        } finally {
            screen.runOnUiThread { activity.setContent {} }
            db.close()
        }
    }
}
