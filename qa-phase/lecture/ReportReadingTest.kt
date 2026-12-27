package cm.naxa.naxaservices
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.naxaservices.auth.AuthAccount
import cm.naxa.naxaservices.auth.AuthSession
import java.io.File
import org.junit.Rule
import org.junit.Test

class ReportReadingTest {
 @get:Rule val screen=createAndroidComposeRule<MainActivity>()
 @Test fun reading(){
  val lang=InstrumentationRegistry.getArguments().getString("nsLang")!!
  val names=when(lang){
   "fr"->listOf("Écouter mon bilan","Pause","Reprendre","Arrêter","Voix locale ou données indisponibles.","Voici votre bilan partiel")
   "en"->listOf("Listen to my report","Pause","Resume","Stop","Local voice or data unavailable.","Here is your partial report")
   "ff-CM"->listOf("Heɗo jaŋtol am","Fowtu","Jokku","Dartin","Daande walla humpito heɓotaako.","Ɗoo ko jaŋtol maa")
   "es"->listOf("Escuchar mi informe","Pausar","Reanudar","Detener","Voz local o datos no disponibles.","Este es tu informe parcial")
   "it"->listOf("Ascolta il mio resoconto","Pausa","Riprendi","Interrompi","Voce locale o dati non disponibili.","Ecco il tuo resoconto parziale")
   "zh-CN"->listOf("收听我的日报","暂停","继续","停止","本地语音或数据不可用。","这是根据已确认数据生成的部分报告")
   else->error("lang")
  }
  check(BuildConfig.BRIEFING_ENABLED&&BuildConfig.AUTH_FUNCTION_URL=="https://127.0.0.1:8443/functions/v1/naxa-services-auth")
  val account=AuthAccount("member","Essai","cashier","org","Recette","multi_site_network",lang,listOf("site"),emptyList())
  val session=AuthSession("synthetic","unused",3600L,false,account,"qa-device")
  val activity=screen.activity
  fun mark(label:String)=File(activity.filesDir,"report-checks.txt").appendText(lang+" "+label+"\n")
  fun has(i:Int)=screen.onAllNodesWithText(names[i],substring=i==5).fetchSemanticsNodes().isNotEmpty()
  fun press(i:Int)=screen.onNode(hasClickAction() and hasText(names[i])).performScrollTo().performClick()
  val scenario=screen.activityRule.scenario
  try{
   screen.runOnUiThread{activity.setContent{Column(Modifier.verticalScroll(rememberScrollState())){DailyBriefingCard(session,"site")}}}
   screen.waitUntil(15000){has(0)}
   Thread.sleep(3500)
   press(0)
   screen.waitUntil(16000){has(5)&&(has(4)||has(1))}
   mark("PASS rendered protected personal report")
   Thread.sleep(950)
   if(has(4)){
    check(!has(1)&&!has(3)&&has(0))
    mark("PASS signal if voice unavailable")
   }else{
    check(has(1)&&has(3))
    press(1)
    screen.waitUntil(5000){has(2)}
    press(2)
    screen.waitUntil(5000){has(1)&&has(3)}
    mark("PASS pause and resume")
   }
   scenario.moveToState(Lifecycle.State.CREATED)
   Thread.sleep(1000)
   scenario.moveToState(Lifecycle.State.RESUMED)
   screen.waitUntil(10000){has(0)&&!has(1)&&!has(2)&&!has(3)&&!has(5)}
   mark("PASS no speech controls or report after background")
  }finally{screen.runOnUiThread{activity.setContent{}}}
 }
}
