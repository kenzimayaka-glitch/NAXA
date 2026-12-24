package cm.naxa.kiosko
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals

class NativeStockScreenTest {
 @get:Rule val rule=createComposeRule()
 @Test fun sameEventAfterUnconfirmedReadAndReceiptThenConfirmed(){
  val product="00000000-0000-4000-8000-000000000001"
  val supplier="00000000-0000-4000-8000-000000000002"
  val calls=mutableListOf<NativeStockCommand>()
  rule.setContent{MaterialTheme{
   NativeStockScreen(true,{NativeBusinessRecords(listOf(mapOf("product_id" to product,"name" to "Article QA","stock" to "5","version" to "7")),false) to NativeBusinessRecords(listOf(mapOf("supplier_id" to supplier,"name" to "Fournisseur QA")),false)},{ c->
    calls+=c
    NativeStockReadback(c.productId,8,if(calls.size==1)7 else 8)
   },{})
  }}
  rule.onNodeWithText("Article QA · Stock 5").performScrollTo().performClick()
  rule.onNodeWithText("Fournisseur QA").performScrollTo().performClick()
  rule.onNodeWithText("Quantité").performScrollTo().performTextInput("3")
  rule.onNodeWithText("Montant unitaire FCFA").performScrollTo().performTextInput("100")
  rule.onNodeWithText("Enregistrer le mouvement").performScrollTo().performClick()
  rule.onNodeWithText("Mouvement non confirmé. Reprenez la même demande.").performScrollTo().assertIsDisplayed()
  rule.onNodeWithText("Reprendre la même demande").performScrollTo().performClick()
  rule.onNodeWithText("Mouvement confirmé · Stock : 8").performScrollTo().assertIsDisplayed()
  rule.runOnIdle{
   assertEquals(2,calls.size)
   assertEquals(calls[0],calls[1])
  }
 }
}
