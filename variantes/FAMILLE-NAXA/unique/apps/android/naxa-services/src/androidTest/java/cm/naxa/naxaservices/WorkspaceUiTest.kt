package cm.naxa.naxaservices

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkspaceUiTest {
    @get:Rule val screen=createAndroidComposeRule<MainActivity>()

    @Test fun renderLocalCalendarAndSwitchWithoutChangingSales() {
        val points=listOf(0L,400L,0L).mapIndexed { i,v -> PerformancePoint("2026-12-1$i",v,0L,v,null) }
        screen.runOnUiThread {
            screen.activity.setContent {
                NaxaServicesTheme(light=true) {
                    Column(Modifier.padding(20.dp)) { DailySales(points,2,false) }
                }
            }
        }
        screen.onNodeWithText("Afficher le calendrier").performClick()
        screen.onNodeWithText("2026-12-12 · 0 FCFA").assertIsDisplayed()
        screen.onNodeWithContentDescription("2026-12-10 · Sans donnée").assertExists()
        screen.onNodeWithContentDescription("2026-12-11 · 400 FCFA").performClick()
        screen.onNodeWithText("2026-12-11 · 400 FCFA").assertIsDisplayed()
        screen.onNodeWithText("Afficher la courbe").performClick()
        screen.onNodeWithText("Afficher le calendrier").assertIsDisplayed()
    }

    @Test fun switchAllTabsAndReadValues() {
        val tabs=workspaceTabs(AppRoute.values().toSet() - AppRoute.WORK_ORDERS)
        screen.runOnUiThread {
            screen.activity.setContent {
                var current by remember { mutableStateOf(tabs.first()) }
                val en=current==AppRoute.CASH
                NaxaServicesTheme(light=!en) {
                    Scaffold(bottomBar={ WorkspaceBar(tabs,current,en){ current=it } }) { pad ->
                        Column(Modifier.padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                            Text(tabTitle(current,en),style=MaterialTheme.typography.headlineLarge)
                            TargetRing(if(en) 24L else 18L,24L)
                            TicketProgress(if(en) "picked_up" else "ready")
                            SiteComparison(24000,9000,en)
                        }
                    }
                }
            }
        }
        screen.onNodeWithText("18 / 24 FCFA").assertIsDisplayed()
        tabs.forEach { tab ->
            val node=screen.onNodeWithTag(if(tab==AppRoute.MENU) "ns-nav-menu" else "ns-nav-"+tab.name)
            node.assertHasClickAction().performClick().assertIsSelected()
            if(tab==AppRoute.CASH) screen.onNodeWithText("24 / 24 FCFA").assertIsDisplayed()
        }
    }
}
