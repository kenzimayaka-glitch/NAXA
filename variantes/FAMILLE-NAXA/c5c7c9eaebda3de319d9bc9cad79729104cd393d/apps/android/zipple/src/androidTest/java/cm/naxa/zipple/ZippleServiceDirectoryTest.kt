package cm.naxa.zipple

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class ZippleServiceDirectoryTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun activeDestinationGroupFollowsCurrentRoute() {
        val current = mutableStateOf(ZippleRoute.CASH)
        val links = listOf(ZippleRoute.CASH to "Caisse", ZippleRoute.ORDERS to "Commandes")
        compose.setContent {
            MaterialTheme { ServiceDirectory(links, current.value, false, {}, {}) }
        }
        compose.onNodeWithTag("open-" + ZippleRoute.CASH.id).assertIsDisplayed().assertIsSelected()
        compose.onNodeWithTag("open-" + ZippleRoute.ORDERS.id).assertDoesNotExist()
        compose.runOnIdle { current.value = ZippleRoute.ORDERS }
        compose.onNodeWithTag("open-" + ZippleRoute.ORDERS.id).assertIsDisplayed().assertIsSelected()
        compose.onNodeWithTag("open-" + ZippleRoute.CASH.id).assertDoesNotExist()
    }
    @Test fun largeTextStillExposesFullDestinationOnClickableTab() {
        val selected = mutableStateOf(ZippleRoute.CASH)
        val longLabel = "Stations de préparation et service"
        val links = listOf(ZippleRoute.CASH to "Caisse", ZippleRoute.STATIONS to longLabel)
        compose.setContent {
            val density=LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density,2f)) {
                MaterialTheme { ProfessionalBar(links, selected.value, false) { selected.value=it } }
            }
        }
        val station=compose.onNodeWithTag("primary-"+ZippleRoute.STATIONS.id)
        station.assertIsDisplayed().assert(hasContentDescription(longLabel)).performClick()
        station.assertIsSelected()
    }

    @Test fun revokedTabDisappearsBeforeAnotherSiteCanOpenIt() {
        val allowed = mutableStateOf(listOf("home", "cash", "orders"))
        val requested = mutableStateOf(ZippleRoute.CASH)
        val clicks = mutableListOf<ZippleRoute>()
        compose.setContent {
            MaterialTheme {
                val projection = zippleNavigationProjection(allowed.value, listOf("home", "cash", "orders"))
                val links = projection.primary.map { it to it.id }
                ProfessionalBar(links, zippleSafeRoute(requested.value, projection.allowed), false) {
                    clicks += it
                    requested.value = it
                }
            }
        }
        compose.onNodeWithTag("primary-cash").assertIsDisplayed().assertIsSelected()
        compose.runOnIdle { allowed.value = listOf("home", "orders") }
        compose.onNodeWithTag("primary-cash").assertDoesNotExist()
        compose.onNodeWithTag("primary-home").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithTag("primary-orders").performClick().assertIsSelected()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf(ZippleRoute.ORDERS), clicks) }
    }

    @Test fun sessionSiteAndExpiryAreCheckedIndependentlyOfTheRequestedTab() {
        val active = Session("fixture", "member", "org", "Fixture", "manager", listOf(Site("site-b", "B")), Long.MAX_VALUE)
        org.junit.Assert.assertTrue(active.permits("site-b"))
        org.junit.Assert.assertFalse(active.permits("site-a"))
        org.junit.Assert.assertFalse(active.copy(expiresAt = 0L).permits("site-b"))
    }

    @Test fun drawerActionComposesAuthorizedDestinationAndKeepsSelectionOnReopen() {
        val route=mutableStateOf(ZippleRoute.HOME)
        val drawer=mutableStateOf(false)
        val allowed=setOf(ZippleRoute.HOME, ZippleRoute.ORDERS, ZippleRoute.PROFILE)
        val links=listOf(ZippleRoute.ORDERS to "Commandes", ZippleRoute.PROFILE to "Compte")
        compose.setContent {
            MaterialTheme {
                if(drawer.value) ServiceDirectory(links, route.value, false, {
                    route.value=it
                    drawer.value=false
                }) {}
                else ZippleRouteHost(route.value, allowed, false, { route.value=ZippleRoute.HOME }) {
                    androidx.compose.material3.Text("ROUTE-"+it.id)
                }
            }
        }
        compose.onNodeWithText("ROUTE-home").assertIsDisplayed()
        compose.runOnIdle { drawer.value=true }
        compose.onNodeWithTag("area-SERVICE").performClick()
        compose.onNodeWithTag("open-orders").assertIsDisplayed().performClick()
        compose.onNodeWithText("ROUTE-orders").assertIsDisplayed()
        compose.onNodeWithText("ROUTE-home").assertDoesNotExist()
        compose.runOnIdle { drawer.value=true }
        compose.onNodeWithTag("open-orders").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithTag("open-cash").assertDoesNotExist()
    }
    @Test fun orderSupportDoesNotCarrySameOrderDraftAcrossSiteOrSession() {
        val member=Session("fixture-one","member","org","Fixture","manager",
            listOf(Site("site-a","A"),Site("site-b","B")),Long.MAX_VALUE)
        val current=mutableStateOf(member to "site-a")
        val actions=mutableListOf<String>()
        compose.setContent {
            val (session,site)=current.value
            MaterialTheme {
                ZippleNativeOrderSupport(session,site,false) { action,_ ->
                    actions += action
                    check(action=="order_support_snapshot")
                    org.json.JSONArray().put(org.json.JSONObject().put("order_id","same-fixture-id")
                        .put("number","1").put("message",site+" "+session.token))
                }
            }
        }
        compose.onNodeWithText("#1 · site-a fixture-one").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("Brouillon A")
        compose.onNodeWithText("Brouillon A").assertIsDisplayed()
        compose.runOnIdle { current.value=member to "site-b" }
        compose.onNodeWithText("#1 · site-b fixture-one").assertIsDisplayed()
        compose.onNodeWithText("#1 · site-a fixture-one").assertDoesNotExist()
        compose.onNodeWithText("Brouillon A").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("Brouillon B")
        compose.onNodeWithText("Brouillon B").assertIsDisplayed()
        compose.runOnIdle { current.value=member.copy(token="fixture-two") to "site-b" }
        compose.onNodeWithText("#1 · site-b fixture-two").assertIsDisplayed()
        compose.onNodeWithText("#1 · site-b fixture-one").assertDoesNotExist()
        compose.onNodeWithText("Brouillon B").assertDoesNotExist()
        compose.runOnIdle { org.junit.Assert.assertEquals(List(3) { "order_support_snapshot" },actions) }
    }
}
