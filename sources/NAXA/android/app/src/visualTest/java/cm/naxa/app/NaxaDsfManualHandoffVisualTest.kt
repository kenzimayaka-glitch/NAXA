package cm.naxa.app

import android.app.Activity
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsNotEnabled
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@LooperMode(LooperMode.Mode.PAUSED)
class NaxaDsfManualHandoffVisualTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun openWorkbook() {
        val context = compose.activity
        val ops = NativeOperations(
            AuthRepository(SecureTokenStore(context)),
            NaxaProfile(userId="test-comptable",role="comptable",ageVerified=true)
        )
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    NaxaDsfWorkbookPanel(ops, canWrite=true, online=false)
                }
            }
        }
    }

    @Test fun normalAsksAndroidToSaveTheCorrectExcelFile() = assertModel("Normal","DSF_Normal_VEROUILLE-09-03-2021.xlsx")
    @Test fun smtAsksAndroidToSaveTheCorrectExcelFile() = assertModel("SMT","DSF_SMT_VEROUILLE-09-03-2021.xlsx")

    private fun assertModel(regime:String,filename:String) {
        openWorkbook()
        compose.onNodeWithText("Importer ma DSF remplie").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText(regime).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Enregistrer le modèle Excel intégré").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle {
            val started = requireNotNull(shadowOf(compose.activity).nextStartedActivityForResult).intent
            assertEquals(Intent.ACTION_CREATE_DOCUMENT,started.action)
            assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",started.type)
            assertEquals(filename,started.getStringExtra(Intent.EXTRA_TITLE))
        }
    }

    @Test fun cancellingExcelSaveDoesNotReportSuccessAndAllowsNextRegime() {
        openWorkbook()
        compose.onNodeWithText("Normal").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer le modèle Excel intégré").performScrollTo().performClick()
        compose.runOnIdle {
            val started = requireNotNull(shadowOf(compose.activity).nextStartedActivityForResult)
            assertEquals(Intent.ACTION_CREATE_DOCUMENT, started.intent.action)
            check(compose.activity.activityResultRegistry.dispatchResult(started.requestCode, Activity.RESULT_CANCELED, null))
        }
        compose.onNodeWithText("Enregistrement annulé.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Fichier Excel enregistré sans modification.").assertDoesNotExist()
        compose.onNodeWithText("SMT").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer le modèle Excel intégré").performScrollTo().performClick()
        compose.runOnIdle {
            val started = requireNotNull(shadowOf(compose.activity).nextStartedActivityForResult).intent
            assertEquals("DSF_SMT_VEROUILLE-09-03-2021.xlsx", started.getStringExtra(Intent.EXTRA_TITLE))
        }
    }

    @Test fun manualPortalButtonOpensOnlyCanonicalPublicUrlWithoutAFileOrIdentity() {
        openWorkbook()
        compose.onNodeWithText("Ouvrir le portail officiel DGI").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle {
            val started = requireNotNull(shadowOf(compose.activity).nextStartedActivity)
            assertEquals(Intent.ACTION_VIEW,started.action)
            assertEquals("https://teledeclaration-dgi.cm/?d=DSF",started.dataString)
            assertNull(started.clipData)
            assertNull(started.extras)
        }
    }

    @Test fun partialAnnexAmountsCannotBeSavedAndPairedAmountsRemainARevisionedDraft() {
        val name = "Annexe A"
        val meta = JSONObject().put("sheets", JSONArray().put(JSONObject()
            .put("name", name).put("changes", 0).put("formulaDifferences", 0).put("errors", 0)))
        var saved: JSONObject? = null
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    NaxaAnnexReview("fixture", meta, writable=true, parentBusy=false, call={ action, body ->
                        when (action) {
                            "annexes" -> JSONObject().put("names", JSONArray().put(name))
                                .put("decisions", JSONArray()).put("revision", 7).put("sealed", false)
                            "save_annexes" -> {
                                check(saved == null)
                                saved = requireNotNull(body)
                                JSONObject().put("revision", 8).put("locallyReviewed", false)
                            }
                            else -> error("Unexpected DSF test action")
                        }
                    }, refresh={ error("A draft must not be treated as a sealed review") })
                }
            }
        }
        compose.onNodeWithText("Examiner les annexes").performScrollTo().performClick()
        compose.onNodeWithText("Applicable").performScrollTo().performClick()
        compose.onNodeWithText("Référence du justificatif").performScrollTo().performTextInput("Justificatif QA")
        compose.onNodeWithText("Montant de l’annexe").performScrollTo().performTextInput("42")
        compose.onNodeWithText("Enregistrer le brouillon").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle { assertNull(saved) }
        compose.onNodeWithText("Montant comptable").performScrollTo().performTextInput("42")
        compose.onNodeWithText("Montants concordants").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Enregistrer le brouillon").performScrollTo().performClick()
        compose.onNodeWithText("Brouillon enregistré.").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            val payload = requireNotNull(saved)
            val row = payload.getJSONArray("decisions").getJSONObject(0)
            assertEquals(7, payload.getInt("revision"))
            assertEquals(name, row.getString("name"))
            assertEquals("42", row.getJSONObject("amounts").getString("annex"))
            assertEquals("42", row.getJSONObject("amounts").getString("ledger"))
        }
    }
}
