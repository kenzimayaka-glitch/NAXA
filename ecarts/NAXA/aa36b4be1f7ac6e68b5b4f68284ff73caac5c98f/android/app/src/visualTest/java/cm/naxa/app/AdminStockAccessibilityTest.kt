package cm.naxa.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the same stock pulse used by Mon réseau, with fabricated aggregate counts only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35],qualifiers="fr-rCM-w360dp-h780dp-normal-port-xhdpi")
class AdminStockAccessibilityTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private fun data(rate: Int?) = AdminDashboardSummary(
        pharmaciesTotal = 10, stockTimestamped = if(rate == 0) 0 else if(rate == null || rate !in 0..100) null else 6,
        stockNeedsUpdate = 4, neighborhoodsCovered = 2, stockProgressPercent = rate,
        inactivePharmacies = null, promoterAlerts = null, alertsTotal = null, lastStockUpdate = null
    )
    @Test fun stockValueAndUnavailableStateAtDoubleFontScale() {
        val snapshot = mutableStateOf(data(60))
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NaxaTheme { Surface(Modifier.fillMaxWidth()) { FinanceStockPulse(snapshot.value) } }
            }
        }
        ui.onNodeWithText("60 %").assertIsDisplayed()
        ui.runOnIdle { snapshot.value = data(null) }
        ui.onNodeWithText("Taux indisponible").assertIsDisplayed()
        ui.onAllNodesWithText("60 %").assertCountEquals(0)
        ui.runOnIdle { snapshot.value = data(0) }
        ui.onNodeWithText("0 %").assertIsDisplayed()
        ui.onAllNodesWithText("Taux indisponible").assertCountEquals(0)
    }
}
