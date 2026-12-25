package cm.naxa.grillad

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// This fixture can never request a session. No credentials, fixtures or backend.
@RunWith(AndroidJUnit4::class)
class OfflinePreAuthUiTest {
 @get:Rule val ui = createAndroidComposeRule<MainActivity>()

 @Test fun transitions() = visit(false)
 @Test fun trace() = visit(true)

 private fun visit(measure: Boolean) {
  check(BuildConfig.DEBUG && !BuildConfig.GRILLAD_LOCAL_RECIPE)
  check(BuildConfig.GRILLAD_API_URL == "https://offline-grillad-do-not-connect.supabase.co/functions/v1/grillad")
  check(BuildConfig.GRILLAD_PUBLIC_KEY == "sb_publishable_OFFLINE_UI_ONLY")
  ui.waitUntil(30000) { ui.onAllNodes(hasText("Français") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
  ui.onNodeWithText("Français").performClick()
  fun click(text: String) { ui.onNodeWithText(text).performScrollTo().assertIsDisplayed().performClick() }
  fun verify(page: String, fields: Int) {
   ui.onNodeWithTag("grillad.auth.liquid.$page").assertExists()
   SystemClock.sleep(1000)
   ui.onAllNodes(hasSetTextAction()).assertCountEquals(fields)
  }
  verify("login", 2)
  val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
  if (measure) {
   ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("dumpsys gfxinfo cm.naxa.grillad reset")).use { it.readBytes() }
  }
  click("Mot de passe oublié")
  verify("recovery", 1)
  click("← Retour à la connexion")
  verify("login", 2)
  click("Première connexion avec invitation")
  verify("invite", 5)
  click("← Retour à la connexion")
  verify("login", 2)
  if (measure) {
   val destination = InstrumentationRegistry.getInstrumentation().targetContext.filesDir.resolve("frames.txt")
   ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("dumpsys gfxinfo cm.naxa.grillad framestats")).use { stream ->
    destination.outputStream().use { stream.copyTo(it) }
   }
  }
 }
}
