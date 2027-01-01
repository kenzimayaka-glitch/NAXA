package cm.naxa.tv

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import java.net.URL
import java.util.UUID

class MailPilot27 {
 @get:Rule val ui=createAndroidComposeRule<MainActivity>()
 private fun view(tag:String)=ui.onNodeWithTag("access-"+tag)
 private fun waitFor(tag:String){
  ui.waitUntil(30000){ui.onAllNodesWithTag("access-"+tag).fetchSemanticsNodes().isNotEmpty()}
 }
 private fun show(tag:String) {
  view("list").performScrollToNode(hasTestTag("access-"+tag))
 }
 private fun click(tag:String){ show(tag);view(tag).assertIsEnabled().performClick() }
 private fun edit(tag:String,s:String){show(tag);view(tag).performTextReplacement(s)}
 @Test fun fromLauncher(){
  check(BuildConfig.DEBUG && BuildConfig.TV_URL=="https://127.0.0.1:9443" && BuildConfig.TV_IDENTITY_V25)
  waitFor("mode-1")
  click("mode-1")
  edit("email","pilot@example.invalid")
  edit("password",UUID.randomUUID().toString()+"Z8!")
  click("submit")
  edit("name","Pilote")
  click("guardian")
  click("submit")
  waitFor("code")
  val otp=URL(BuildConfig.TV_URL+"/fixture/inbox").openStream().bufferedReader().use{it.readText()}
  check(otp.matches(Regex("[0-9]{6}")))
  edit("code",(if(otp.first()=='0')"1" else "0")+otp.drop(1))
  click("submit")
  waitFor("error")
  check(Vault(ui.activity).restore().isBlank())
  edit("code",otp)
  click("submit")
  ui.waitUntil(30000){ui.onAllNodesWithTag("access-code").fetchSemanticsNodes().isEmpty()}
  ui.runOnIdle { check(Vault(ui.activity).restore().isNotBlank()) }
 }
}
