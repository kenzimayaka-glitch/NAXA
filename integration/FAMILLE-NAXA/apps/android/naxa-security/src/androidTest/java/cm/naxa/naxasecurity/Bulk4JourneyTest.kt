package cm.naxa.naxasecurity

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class Bulk4JourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private fun capture() {
        rule.waitForIdle()
        val automation=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
        val image=checkNotNull(automation.takeScreenshot())
        try {
            val streams=automation.executeShellCommandRw("dd of=/data/local/tmp/bulk4.png")
            android.os.ParcelFileDescriptor.AutoCloseInputStream(streams[0]).use { input ->
                android.os.ParcelFileDescriptor.AutoCloseOutputStream(streams[1]).use { output ->
                    check(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,output))
                }
                check(input.read()==-1)
            }
        } finally { image.recycle() }
    }
    @Test fun centerActionIsDistinctAndKeepsItsTarget(){
        val center=rule.onNodeWithTag("vigil-tab-2")
        center.assertIsDisplayed().assertIsNotSelected().assertHasClickAction()
        center.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        val icon=rule.onNodeWithTag("vigil-alert-icon",useUnmergedTree=true)
        icon.assertIsDisplayed().assertWidthIsEqualTo(32.dp).assertHeightIsEqualTo(32.dp)
        val before=center.getUnclippedBoundsInRoot()
        center.performClick()
        rule.waitForIdle()
        center.assertIsSelected()
        icon.assertIsDisplayed()
        assertEquals(before,center.getUnclippedBoundsInRoot())
        rule.onNode(hasText("Alertes") and hasClickAction()).assertIsSelected()
        rule.onNodeWithTag("vigil-tab-0").performClick()
        center.assertIsNotSelected()
        icon.assertIsDisplayed()
    }
    @Test fun journey() {
        rule.onNode(hasText("Profil") and hasClickAction()).performClick()
        val query = rule.onNodeWithTag("vigil-query")
        query.performTextInput("parametres")
        rule.onNodeWithText("Paramètres · B1.15").assertIsDisplayed()
        capture()
        query.performTextReplacement("aucun-resultat-43")
        rule.onNodeWithText("Aucun écran trouvé").assertExists()
        rule.onNodeWithTag("vigil-clear").performClick()
        rule.onNodeWithTag("vigil-clear").assertDoesNotExist()
        rule.onNodeWithText("Aucun écran trouvé").assertDoesNotExist()
    }
}
