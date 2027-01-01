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
  android.util.Log.i("Mail27","MAIL_STAGE_MAIN")
  check(BuildConfig.DEBUG && BuildConfig.TV_URL=="https://10.0.2.2:9443" && BuildConfig.TV_IDENTITY_V25)
  waitFor("list")
  android.util.Log.i("Mail27","MAIL_STAGE_FORM")
  click("mode-1")
  edit("email","pilot@example.invalid")
  edit("password",UUID.randomUUID().toString()+"Z8!")
  click("submit")
  edit("name","Pilote")
  click("guardian")
  click("submit")
  android.util.Log.i("Mail27","MAIL_STAGE_BEGIN")
  ui.waitUntil(30000){ui.onAllNodesWithTag("access-code").fetchSemanticsNodes().isNotEmpty() || ui.onAllNodesWithTag("access-error").fetchSemanticsNodes().isNotEmpty()}
  view("code").assertExists()
  val otp=URL(BuildConfig.TV_URL+"/fixture/inbox").openStream().bufferedReader().use{it.readText()}
  check(otp.matches(Regex("[0-9]{6}")))
  edit("code",(if(otp.first()=='0')"1" else "0")+otp.drop(1))
  click("submit")
  waitFor("error")
  check(Vault(ui.activity).restore().isBlank())
  android.util.Log.i("Mail27","MAIL_STAGE_CORRECT")
  edit("code",otp)
  click("submit")
  ui.waitUntil(35000){ui.onAllNodesWithTag("access-list").fetchSemanticsNodes().isEmpty()}
  ui.runOnIdle { check(Vault(ui.activity).restore().isNotBlank()) }
 }
}

class PilotWindow27 : android.app.Activity(){
 override fun onCreate(state:android.os.Bundle?){
  super.onCreate(state)
  val args=android.os.Bundle().apply{
   putString("class","cm.naxa.tv.MailPilot27")
   putString("listener","cm.naxa.tv.PilotResult27")
  }
  val started=startInstrumentation(android.content.ComponentName("cm.naxa.tv.test","androidx.test.runner.AndroidJUnitRunner"),null,args)
  android.util.Log.i("Mail27","TEST_START_"+started)
 }
}
class PilotResult27 : org.junit.runner.notification.RunListener(){
 override fun testStarted(d:org.junit.runner.Description){
  if(!HostedWindow.foreground)android.util.Log.i("Mail27","MAIL_STAGE_FOREGROUND")
  val until=android.os.SystemClock.elapsedRealtime()+24000L
  while(!HostedWindow.foreground && android.os.SystemClock.elapsedRealtime()<until)Thread.sleep(100)
  check(HostedWindow.foreground)
  android.util.Log.i("Mail27","MAIL_STAGE_VISIBLE")
 }
 override fun testFailure(f:org.junit.runner.notification.Failure){
  val pos=f.exception.stackTrace.firstOrNull{it.fileName=="MailPilot27.kt"}?.lineNumber
  android.util.Log.i("Mail27","FAIL_"+f.exception.javaClass.simpleName+"_"+pos)
 }
 override fun testRunFinished(r:org.junit.runner.Result){
  val done=r.runCount==1 && r.failureCount==0 && r.ignoreCount==0 && r.assumptionFailureCount==0
  android.util.Log.i("Mail27","TEST_DONE_"+done)
 }
}
