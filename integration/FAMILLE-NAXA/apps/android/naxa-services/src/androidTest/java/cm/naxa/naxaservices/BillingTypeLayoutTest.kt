package cm.naxa.naxaservices

import android.content.res.Configuration
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillingTypeLayoutTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun formerFixedRowLeavesInsufficientWidthForRefund() {
        screen.runOnUiThread {
            screen.activity.setContent {
                NaxaServicesTheme(light = true) {
                    Row(Modifier.width(252.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {}) { Text("Créance client (à recevoir par la PME)") }
                        OutlinedButton(onClick = {}, modifier = Modifier.testTag("old-refund")) {
                            Text("Remboursement dû au client (à payer par la PME)")
                        }
                    }
                }
            }
        }
        val bounds = screen.onNodeWithTag("old-refund").getUnclippedBoundsInRoot()
        val width = bounds.right - bounds.left
        check(width < 120.dp) { "Baseline did not reproduce the compressed label: $width" }
    }

    private fun exercise(lang: String, scale: Float, light: Boolean) {
        screen.runOnUiThread {
            screen.activity.setContent {
                val density = LocalDensity.current.density
                val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag(lang)) }
                CompositionLocalProvider(LocalConfiguration provides config, LocalDensity provides Density(density,scale)) {
                    NaxaServicesTheme(light = light) {
                        Column(Modifier.width(252.dp).verticalScroll(rememberScrollState())) {
                            var type by remember { mutableStateOf("invoice") }
                            BillingTypePicker(type) { type = it }
                        }
                    }
                }
            }
        }
        fun choice(id: String) = screen.onNodeWithTag("billing-type-$id")
        choice("invoice").assertIsSelected()
        for (item in listOf("quote","credit_note","customer_receivable","refund_due","invoice")) {
            val current = choice(item)
            current.performScrollTo().assertIsDisplayed().assertHasClickAction().performClick().assertIsSelected()
            if (item == "customer_receivable" || item == "refund_due") {
                current.assertWidthIsAtLeast(250.dp)
                current.assertHeightIsAtLeast(48.dp)
                val other = if (item == "refund_due") "customer_receivable" else "refund_due"
                choice(other).assertIsNotSelected()
            }
        }
        choice("refund_due").assertTextContains(if (lang == "en") "Refund owed" else "Remboursement dû au client", substring = true)
        choice("customer_receivable").assertTextContains(if (lang == "en") "Customer receivable" else "Créance client", substring = true)
    }

    @Test fun narrowFrenchLight() = exercise("fr",1f,true)
    @Test fun narrowFrenchDarkLarge() = exercise("fr",1.5f,false)
    @Test fun narrowEnglishLightLarge() = exercise("en",1.5f,true)
    @Test fun narrowEnglishDark() = exercise("en",1f,false)
}
