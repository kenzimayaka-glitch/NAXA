package cm.naxa.kiosko

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
class TreasuryClosureReadbackTest {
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
  override suspend fun read():NativeTreasurySnapshot {
   if(recorded&&firstRefreshFails&&!badRefresh){badRefresh=true;throw IOException("fixture read failure")}
   return NativeTreasurySnapshot(100L,200L,300L,if(recorded)8L else 7L,accepted?.open?:startsOpen)
  }
  override suspend fun restore()=staged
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
 private fun open(port:Port, onExport:(TreasuryReceipt)->Unit){
  val ids=List(4){UUID.randomUUID().toString()}
  val scope=TreasuryScope(ids[0],ids[1],ids[2],ids[3])
  port.scope=scope
  compose.setContent{MaterialTheme{TreasuryContent(scope,port,true,onExport=onExport)}}
  if(!port.startsOpen)click("Ouvrir")
 }
 @Test fun verifiedClosureRefreshesBalanceAndExportsSameReceiptExactlyOnce(){
  val port=Port(false,false,true)
  val exports=mutableListOf<TreasuryReceipt>()
  open(port){exports.add(it)}
  waitText("Caisse ouverte")
  compose.onNodeWithText("Enregistrer le reçu en PDF").assertDoesNotExist()
  compose.onNodeWithText("Montant FCFA").performScrollTo().performTextInput("90")
  click("Espèces manquantes")
  click("Clôturer (montant compté)")
  waitText("Caisse fermée")
  waitText("Espèces comptées : 90 FCFA")
  waitText("Écart déclaré : -10 FCFA")
  click("Enregistrer le reçu en PDF")
  compose.runOnIdle{
    val receipt=checkNotNull(port.accepted)
    assertEquals(listOf(receipt),exports)
    assertEquals("cash_missing",receipt.varianceReason)
    assertEquals(1,port.stageCount)
    assertEquals(1,port.calls.size)
  }
 }
}
