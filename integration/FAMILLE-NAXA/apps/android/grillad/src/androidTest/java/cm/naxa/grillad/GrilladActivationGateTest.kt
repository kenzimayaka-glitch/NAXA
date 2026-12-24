package cm.naxa.grillad

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GrilladActivationGateTest {
    @get:Rule val compose = createComposeRule()

    @Test fun missingAndRejectedProofNeverOpenCredentialSetup() {
        var reads = 0
        var completeCalls = 0
        var confirmed = 0
        val fixture = object : GrilladActivationTransport {
            override suspend fun begin(fields: Map<String, String>): GrilladActivationProof {
                assertEquals("GR-FIXTURE", fields["identifier"])
                reads++
                return GrilladActivationProof(ok = false)
            }

            override suspend fun complete(ticket: String, fields: Map<String, String>): GrilladActivationCompletion {
                completeCalls++
                return GrilladActivationCompletion(ok = false)
            }
        }
        compose.setContent {
            MaterialTheme {
                GrilladActivationSetup(fixture, initialIdentifier = "GR-FIXTURE", onActivated = { confirmed++ }, onCancel = {})
            }
        }
        val next = compose.onNodeWithText("Continuer")
        next.performScrollTo().performClick()
        compose.onNodeWithText("Vérifiez votre identifiant et le code à six chiffres.").assertExists()
        compose.runOnIdle { assertEquals(0, reads) }
        compose.onNode(hasText("Code temporaire") and hasSetTextAction()).performScrollTo().performTextInput("123456")
        next.performScrollTo().performClick()
        compose.onNodeWithText("Accès provisoire non confirmé. Vérifiez ou demandez un nouveau code.").assertExists()
        compose.onNodeWithText("Personnalisez vos accès").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, reads)
            assertEquals(0, completeCalls)
            assertEquals(0, confirmed)
        }
    }
}
