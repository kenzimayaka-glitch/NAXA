package cm.naxa.naxasecurity

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class Bulk5DeviceTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Test fun capabilitiesSurviveRotation() {
        rule.onNode(hasText("Profil") and hasClickAction()).performClick()
        rule.onNodeWithTag("hardware-check").performClick()
        rule.activityRule.scenario.recreate()
        val pm = rule.activity.packageManager
        val features = listOf("android.hardware.camera.any","android.hardware.location.gps","android.hardware.nfc","android.hardware.bluetooth_le")
        features.forEachIndexed { i, feature ->
            val label = if(pm.hasSystemFeature(feature)) "Détecté" else "Non détecté"
            rule.onNodeWithTag("hardware-feature-"+i).assertTextContains(label,substring=true)
        }
        rule.onNodeWithTag("hardware-close").performClick()
        rule.onNodeWithTag("hardware-feature-0").assertDoesNotExist()
        rule.onNodeWithTag("vigil-query").assertExists()
    }
}
