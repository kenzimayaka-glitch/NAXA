package cm.naxa.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.json.JSONObject
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@LooperMode(LooperMode.Mode.PAUSED)
class DocumentDeltaR9Test {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private fun click(label:String) = ui.onNodeWithText(label).performScrollTo().performClick()
    private fun deliver(file:File) {
        ui.runOnIdle {
            val pending=requireNotNull(shadowOf(ui.activity).nextStartedActivityForResult)
            check(ui.activity.activityResultRegistry.dispatchResult(pending.requestCode, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file))))
        }
    }
    private fun awaitText(label:String) {
        ui.waitUntil(timeoutMillis=15000) {ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()}
        if(label.endsWith("?")) ui.onNodeWithText(label).assertIsDisplayed() else ui.onNodeWithText(label).performScrollTo().assertIsDisplayed()
    }
    private fun export(regime:String,expected:String) {
        val ctx=ui.activity
        val ops=NativeOperations(AuthRepository(SecureTokenStore(ctx)),NaxaProfile(userId="test-comptable",role="comptable",ageVerified=true))
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    NaxaDsfWorkbookPanel(ops,canWrite=true,online=false)
                }
            }
        }
        click(regime)
        click("Enregistrer le modèle Excel intégré")
        val file=File(ctx.cacheDir,"export-$regime.xlsx")
        deliver(file)
        awaitText("Fichier Excel enregistré sans modification.")
        val digest=MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString(""){"%02x".format(it)}
        check(digest==expected)
    }
    @Test fun androidWritesExactNormal()=export("Normal","62ab79a85e4e8fc0681c0be3a3b20dbb31304e8eeb28dd2b6e2eae43a26e220a")
    @Test fun androidWritesExactSmt()=export("SMT","ae9715e11e629ba3212f3a9215a8875d51d64488f4457bd7e06a44e085ba8204")
    @Test fun explicitConfirmationSendsOnlyHashesAndRevisionToTestAdapter() {
        val file=File(ui.activity.cacheDir,"fixture.pdf").apply{writeText("%PDF-1.7\nNAXA TEST UNIQUEMENT\n%%EOF")}
        val sha=file.inputStream().use {dsfReceiptDigest(it)}
        val workbook="b".repeat(64)
        var writes=0
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    NaxaDsfPortal(2026,"SMT",workbook,true,false){body->
                        if(body!=null){
                            check(body.length()==4 && body.getString("receiptSha256")==sha && body.getString("workbookSha256")==workbook)
                            check(body.getInt("revision")==0 && body.getBoolean("confirmed"))
                            writes++
                        }
                        JSONObject().put("official",false).put("submitted",false).put("revision",writes).put("recordedAt","2026-12-25").put("receiptSha256",if(writes>0)sha else "")
                    }
                }
            }
        }
        click("Dépôt sur le portail DGI et suivi")
        click("Choisir l’accusé de réception")
        deliver(file)
        awaitText("Associer cet accusé de réception ?")
        check(writes==0)
        ui.onNodeWithText("Associer l’accusé").performClick()
        awaitText("Accusé associé · authenticité non vérifiée")
        check(writes==1)
        click("Comparer avec le PDF associé")
        deliver(file)
        awaitText("Ce PDF correspond à celui déjà associé. Son authenticité n’a pas été vérifiée.")
        check(writes==1)
    }
}
