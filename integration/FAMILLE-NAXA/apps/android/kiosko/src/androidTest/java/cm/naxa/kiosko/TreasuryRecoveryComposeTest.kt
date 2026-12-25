package cm.naxa.kiosko

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TreasuryRecoveryComposeTest {
 @get:Rule val compose=createComposeRule()

 private fun waitText(text:String)=compose.waitUntil(10000){
  compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
 }
 private fun click(text:String){waitText(text);compose.onNodeWithText(text).performScrollTo().assertIsEnabled().performClick()}
 private class Port(private val firstSendFails:Boolean, private val firstRefreshFails:Boolean, val startsOpen:Boolean=false):TreasuryScreenPort {
  var calls=mutableListOf<String>()
  var staged:TreasuryCommand?=null
  var stageCount=0
  var accepted:TreasuryReceipt?=null
  var recorded=false
  var badRefresh=false
  var failRestore=false
  var inconsistent=false
  var restores=0
  override suspend fun read():NativeTreasurySnapshot {
   if(recorded&&firstRefreshFails&&!badRefresh){badRefresh=true;throw IOException("fixture read failure")}
   if(recorded&&inconsistent)return NativeTreasurySnapshot(900L,200L,300L,8L,true)
   return NativeTreasurySnapshot(100L,200L,300L,if(recorded)8L else 7L,accepted?.open?:startsOpen)
  }
  override suspend fun restore():TreasuryCommand? {
   restores++
   if(failRestore)throw IOException("recovery not available")
   return staged
  }
  override suspend fun stage(command:TreasuryCommand){stageCount++;staged=command}
  lateinit var scope:TreasuryScope
  override suspend fun send(event:String):TreasuryReceipt{
   val command=checkNotNull(staged)
   if(command.eventId!=event)error("Unexpected request ID")
   calls.add(event)
   if(firstSendFails&&calls.size==1)throw IOException("fixture outcome unknown")
   staged=null
   recorded=true
   val close=command.kind=="close"
   return TreasuryReceipt(scope.orgId,scope.appId,scope.siteId,scope.userId,event,command.kind,command.network,command.amount,command.version,command.version+1,"recorded_unverified",100L,200L,300L,!close,if(close)command.amount else null,if(close)command.amount-100L else null,command.varianceReason).also{accepted=it}
  }
 }
 private fun open(port:Port){
  val ids=List(4){UUID.randomUUID().toString()}
  val scope=TreasuryScope(ids[0],ids[1],ids[2],ids[3])
  port.scope=scope
  compose.setContent{MaterialTheme{TreasuryContent(scope,port,true)}}
  if(!port.startsOpen)click("Ouvrir")
 }
 @Test fun confirmedReceiptRemainsConfirmedWhenBalanceRefreshFails(){
  val port=Port(firstSendFails=false,firstRefreshFails=true)
  open(port)
  waitText("Opération déclarative enregistrée. Soldes indisponibles : actualisez.")
  compose.onNodeWithText("Reprendre la même demande").assertDoesNotExist()
  compose.onNodeWithText("Espèces : 100 FCFA").assertDoesNotExist()
  click("Actualiser")
  waitText("Caisse ouverte")
  compose.runOnIdle{assertEquals(1,port.calls.size);assertEquals(1,port.stageCount)}
 }
 @Test fun uncertainWriteCanBeRetriedWithSameIdWithoutVisibleBalances(){
  val port=Port(firstSendFails=true,firstRefreshFails=false)
  open(port)
  waitText("Réponse non confirmée : reprendre la même demande")
  compose.onNodeWithText("Espèces : 100 FCFA").assertDoesNotExist()
  click("Reprendre la même demande")
  waitText("Opération déclarative enregistrée")
  compose.runOnIdle{assertEquals(1,port.stageCount);assertEquals(2,port.calls.size);assertEquals(port.calls[0],port.calls[1])}
 }
 @Test fun closingReceiptDisplaysOnlyTheVerifiedCountAndVariance(){
  val port=Port(firstSendFails=false,firstRefreshFails=false,startsOpen=true)
  open(port)
  waitText("Caisse ouverte")
  compose.onNodeWithText("Dernier reçu déclaratif").assertDoesNotExist()
  compose.onNodeWithText("Montant FCFA").performScrollTo().performTextInput("90")
  click("Espèces manquantes")
  click("Clôturer (montant compté)")
  waitText("Dernier reçu déclaratif")
  waitText("Espèces comptées : 90 FCFA")
  waitText("Écart déclaré : -10 FCFA")
  compose.runOnIdle{assertEquals("cash_missing",port.accepted?.varianceReason);assertEquals(1,port.calls.size)}
 }

 @Test fun retryAfterInterruptedRestoreReadsTheJournalBeforeEnablingWrites(){
  val port=Port(false,false,true).also{ it.failRestore=true }
  open(port)
  waitText("Accès ou récupération indisponible")
  compose.onNodeWithText("Espèces : 100 FCFA").assertDoesNotExist()
  val event=UUID.randomUUID().toString()
  compose.runOnIdle{
   port.staged=TreasuryCommand(event,"close",null,100L,7L)
   port.failRestore=false
  }
  click("Actualiser")
  waitText("Demande précédente à confirmer")
  compose.onNodeWithText("Clôturer (montant compté)").assertDoesNotExist()
  click("Reprendre la même demande")
  waitText("Caisse fermée")
  compose.runOnIdle{
   assertEquals(listOf(event),port.calls)
   assertEquals(2,port.restores)
   assertEquals(0,port.stageCount)
  }
 }
 @Test fun contradictoryBalanceNeverReplacesConfirmedReceipt(){
  val port=Port(false,false).also{it.inconsistent=true}
  open(port)
  waitText("Opération déclarative enregistrée. Soldes indisponibles : actualisez.")
  compose.onNodeWithText("Espèces : 900 FCFA").assertDoesNotExist()
  compose.runOnIdle{port.inconsistent=false}
  click("Actualiser")
  waitText("Caisse ouverte")
  compose.runOnIdle{assertEquals(1,port.calls.size)}
 }

 @Test fun closureAndPdfStayBoundToTheActiveSite(){
  fun site()=UUID.randomUUID().toString()
  val a=TreasuryScope(site(),site(),site(),site())
  val port=Port(false,false,true).also{it.scope=a}
  val selected=androidx.compose.runtime.mutableStateOf(a)
  val exported=mutableListOf<TreasuryReceipt>()
  compose.setContent{MaterialTheme{TreasuryContent(selected.value,port,true,onExport={exported.add(it)})}}
  waitText("Caisse ouverte")
  compose.onNodeWithText("Montant FCFA").performScrollTo().performTextInput("100")
  click("Clôturer (montant compté)")
  waitText("Caisse fermée")
  click("Enregistrer le reçu en PDF")
  val receipt=exported.single()
  val bytes=java.io.ByteArrayOutputStream()
  writeTreasuryReceiptPdf(receipt,bytes)
  org.junit.Assert.assertTrue(bytes.size()>500)
  assertEquals(a.siteId,receipt.siteId)
  assertEquals(1,port.stageCount)
  compose.runOnIdle{
   port.failRestore=true
   selected.value=a.copy(siteId=site())
   port.scope=selected.value
  }
  waitText("Accès ou récupération indisponible")
  compose.onNodeWithText("Enregistrer le reçu en PDF").assertDoesNotExist()
  compose.onNodeWithText("Référence : "+receipt.eventId).assertDoesNotExist()
  compose.runOnIdle{assertEquals(1,port.calls.size);assertEquals(1,exported.size)}
 }
 @Test fun receiptExportSuspendedUntilSuccessfulRecovery(){
  val port=Port(false,false,true)
  val a=List(4){UUID.randomUUID().toString()}.let{TreasuryScope(it[0],it[1],it[2],it[3])}
  port.scope=a
  compose.setContent{MaterialTheme{TreasuryContent(a,port,true,onExport={error("unexpected export")})}}
  waitText("Caisse ouverte")
  compose.onNodeWithText("Montant FCFA").performScrollTo().performTextInput("100")
  click("Clôturer (montant compté)")
  waitText("Caisse fermée")
  compose.runOnIdle{port.inconsistent=true}
  click("Actualiser")
  waitText("Accès ou récupération indisponible")
  compose.onNodeWithText("Enregistrer le reçu en PDF").assertIsNotEnabled()
  compose.runOnIdle{port.inconsistent=false}
  click("Actualiser")
  waitText("Caisse fermée")
  compose.onNodeWithText("Enregistrer le reçu en PDF").assertIsEnabled()
 }
}
