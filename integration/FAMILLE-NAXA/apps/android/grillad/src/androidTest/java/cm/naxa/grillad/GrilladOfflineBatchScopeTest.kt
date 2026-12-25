package cm.naxa.grillad

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class GrilladOfflineBatchScopeTest {
 @get:Rule val ui=createComposeRule()
 private fun food(price:Any)=JSONObject().put("name","Poisson").put("id","a").put("price",price)
 @Test fun noStalePriceAmountOrUnknownItem(){
  val p=JSONObject().put("item","a").put("price",1000).put("qty",2).put("received",2000)
  val line=JSONObject().put("operation","sell").put("payload",p)
  assertTrue(grilladBatchLineCurrent(listOf(food(1000)),line,true))
  assertFalse(grilladBatchLineCurrent(emptyList(),line,true))
  assertFalse(grilladBatchLineCurrent(listOf(food(1200)),line,true))
  assertFalse(grilladBatchLineCurrent(listOf(food(1000.25)),line,true))
  assertFalse(grilladBatchLineCurrent(listOf(food(1000),food(1000)),line,true))
  assertFalse(grilladBatchLineCurrent(listOf(food(1000)),line,false))
  p.put("received",1)
  assertFalse(grilladBatchLineCurrent(listOf(food(1000)),line,true))
 }
 @Test fun removingAnItemBlocksSubmissionUntilCorrection(){
  val items=mutableStateOf(listOf(food(1000)))
  var calls=0
  ui.setContent {
   MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())){
    GrilladOfflineBatch(items.value,true,false,true){calls++}
   }}
  }
  ui.onNodeWithText("Poisson").performClick()
  ui.onNodeWithText("Quantité du lot").performTextInput("2")
  ui.onNodeWithText("Ajouter au lot").performScrollTo().performClick()
  val submit=ui.onNodeWithText("Enregistrer le brouillon local")
  submit.assertIsEnabled()
  ui.runOnIdle{items.value=emptyList()}
  submit.assertIsNotEnabled()
  ui.onNodeWithText("Retirer").performScrollTo().performClick()
  submit.assertIsNotEnabled()
  ui.runOnIdle{assertEquals(0,calls)}
 }
}
