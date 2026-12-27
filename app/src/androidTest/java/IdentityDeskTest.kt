package cm.naxa.btp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class IdentityDeskTest {
    @get:Rule val ui = createComposeRule()
    private val one=listOf("profile","1","Exemple","REF1","CM","XAF","Africa/Douala","S1","Zone test","D01","Création")
    private val two=listOf("profile","2","Exemple","REF1","CM","XAF","Africa/Douala","S1","Zone nord","D02","Correction")

    @Test fun preventSilentReassignment() {
        checkProjectIdentity(listOf(one,two))
        for((i,v) in mapOf(1 to "3",3 to "REF2",4 to "ZZ",5 to "YYY",6 to "Zone/Invalid",7 to "S2",8 to "Zone test",9 to "d01")) {
            assertTrue(runCatching { checkProjectIdentity(listOf(one,two.toMutableList().apply { this[i]=v })) }.isFailure)
        }
    }
    @Test fun preserveVersionAndAddress() {
        ui.setContent { Column(Modifier.verticalScroll(rememberScrollState())) {
            IdentityDesk(false,listOf(one,two)) { error("unexpected") }
        } }
        ui.onNodeWithText("S1 · Zone nord").assertExists()
        ui.onNodeWithText("S1 · Zone test").assertExists()
        ui.onNodeWithText("Corriger le nom ou l’adresse").performScrollTo().performClick()
        ui.onNodeWithTag("profileSave").assertIsNotEnabled()
    }
}
