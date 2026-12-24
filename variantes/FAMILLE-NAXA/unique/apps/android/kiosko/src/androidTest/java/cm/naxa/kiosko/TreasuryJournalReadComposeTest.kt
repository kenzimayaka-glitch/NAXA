package cm.naxa.kiosko

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TreasuryJournalReadComposeTest{
 @get:Rule val compose=createComposeRule()
 @Test fun distinguishesRegisteredCountAndVarianceWithoutExposingInternalFields(){
  compose.setContent{MaterialTheme{Column{
   TreasuryJournalReadFields(linkedMapOf("variance" to "-200","counted" to "9800","amount" to "10000","variance_reason" to "—","event_id" to "secret-id","actor" to "hidden-actor"))
  }}}
  compose.onNodeWithText("Montant enregistré (FCFA) : 10000").assertExists()
  compose.onNodeWithText("Montant compté (FCFA) : 9800").assertExists()
  compose.onNodeWithText("Écart (FCFA) : -200").assertExists()
  compose.onNodeWithText("Motif de l’écart",substring=true).assertDoesNotExist()
  compose.onNodeWithText("secret-id",substring=true).assertDoesNotExist()
  compose.onNodeWithText("hidden-actor",substring=true).assertDoesNotExist()
 }
}
