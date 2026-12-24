package cm.naxa.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders the same stock pulse used by Mon réseau, with fabricated aggregate counts only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35],qualifiers="fr-rCM-w360dp-h780dp-normal-port-xhdpi")
class AdminStockDashboardVisualTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private fun data(rate: Int?) = AdminDashboardSummary(
        pharmaciesTotal = 10, stockTimestamped = if(rate == 0) 0 else if(rate == null || rate !in 0..100) null else 6,
        stockNeedsUpdate = 4, neighborhoodsCovered = 2, stockProgressPercent = rate,
        inactivePharmacies = null, promoterAlerts = null, alertsTotal = null, lastStockUpdate = null
    )
    private fun capture(name: String): Bitmap {
        ui.waitForIdle()
        val file = File(System.getProperty("proofDir"), "stock-dashboard-$name.png")
        file.parentFile!!.mkdirs()
        val image = ui.runOnUiThread {
            val root = ui.activity.window.decorView
            Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        }
        file.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG,100,it)) }
        return image
    }
    @Test fun boundedStockGaugeDrawsItsRevealWhileValueStaysReadable() {
        ui.mainClock.autoAdvance = false
        ui.setContent { NaxaTheme { Surface(Modifier.fillMaxWidth()) { FinanceStockPulse(data(60)) } } }
        ui.mainClock.advanceTimeBy(48)
        ui.onNodeWithText("60 %").assertIsDisplayed()
        val first = capture("reveal-start")
        ui.mainClock.advanceTimeBy(160)
        ui.onNodeWithText("60 %").assertIsDisplayed()
        val middle = capture("reveal-mid")
        ui.mainClock.advanceTimeBy(480)
        ui.onNodeWithText("60 %").assertIsDisplayed()
        val final = capture("reveal-end")
        try {
            assertFalse("The circle must change after initial reveal", first.sameAs(middle))
            assertFalse("The circle must continue until the final frame", middle.sameAs(final))
        } finally { first.recycle(); middle.recycle(); final.recycle() }
    }
    @Test fun zeroIsNotMissingAndInvalidRateIsUnavailable() {
        val snapshot = mutableStateOf(data(null))
        ui.setContent { NaxaTheme { Surface(Modifier.fillMaxWidth()) { FinanceStockPulse(snapshot.value) } } }
        ui.onNodeWithText("Taux indisponible").assertIsDisplayed()
        ui.onAllNodesWithText("0 %").assertCountEquals(0)
        capture("unknown").recycle()
        ui.runOnIdle { snapshot.value = data(0) }
        ui.onNodeWithText("0 %").assertIsDisplayed()
        ui.onAllNodesWithText("Taux indisponible").assertCountEquals(0)
        capture("zero").recycle()
        ui.runOnIdle { snapshot.value = data(101) }
        ui.onNodeWithText("Taux indisponible").assertIsDisplayed()
        ui.onAllNodesWithText("101 %").assertCountEquals(0)
    }
}
