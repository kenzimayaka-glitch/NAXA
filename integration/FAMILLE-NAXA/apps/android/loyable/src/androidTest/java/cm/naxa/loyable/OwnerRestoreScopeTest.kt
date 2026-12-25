package cm.naxa.loyable
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.auth.api.identity.AuthorizationResult
import org.junit.runner.RunWith
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import org.json.JSONArray

@RunWith(AndroidJUnit4::class)
class OwnerRestoreScopeTest {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()
    private val org="00000000-0000-0000-0000-000000000001"
    private fun session(role:String="owner")=NativeSession("fixture-member",org,role,System.currentTimeMillis()+600000,"fixture-access",null,"fixture-device",false,true,true,true)
    private fun ok(s:String)=200 to s.toByteArray()
    private val empty="""{"files":[]}"""
    private val folder="""{"files":[{"id":"folder_1"}]}"""
    @Suppress("DEPRECATION") private fun grant(scopes:List<String>)=AuthorizationResult(null,"fixture-token",null,scopes,null,null)
    private fun show(role:String="owner",fixture:OwnerDriveInstrumentedTest.Fixture,scopes:List<String> = listOf(ownerDriveScope),backend:suspend (String,JSONObject)->JSONObject={_,_->error("No backend expected")}){
        val api=LoyableAuth(rule.activity)
        rule.setContent{MaterialTheme{Column(Modifier.verticalScroll(rememberScrollState())){OwnerBackupPanel(api,session(role),"fr",fixture.client,{grant(scopes)},{},backend)}}}
    }
    private fun waitFor(text:String){rule.waitUntil(15000){rule.onAllNodesWithText(text,substring=true).fetchSemanticsNodes().isNotEmpty()}}
    private fun archive():JSONObject {
        val records=JSONObject();listOf("units","buildings","leases","dues","payments","charges","deposits","receipts","discharges","advance_allocations","advances").forEach{records.put(it,JSONArray())}
        return JSONObject().put("format",1).put("coverage","core_ledger_only").put("organization",org).put("digest","a".repeat(64)).put("created_at","2026-11-30").put("records",records)
    }
    @Test fun encryptedDownloadPreviewAndExplicitRestore(){
        val p="fixture-password-2026"
        val media=JSONObject().put("organization",org).put("items",JSONArray().put(JSONObject().put("id","fixture")))
        val n4=JSONObject().put("organization",org).put("items",JSONArray().put(JSONObject().put("id","fixture-n4")))
        val raw=OwnerArchive.seal(archive().put("media",media).put("n4_media",n4),p)
        val listing="""{"files":[{"id":"file_1","name":"archive.lybackup","size":"${raw.size}"}]}"""
        val f=OwnerDriveInstrumentedTest.Fixture(ok(folder),ok(listing),ok(folder),ok(listing),200 to raw)
        val ops=java.util.concurrent.CopyOnWriteArrayList<String>()
        show(fixture=f){op,body->ops.add(op);when(op){
            "n6_backup_compare"->{assertEquals(org,body.getString("organization"));JSONObject().put("same",true)}
            "n6_backup_media_restore"->{assertTrue(body.getBoolean("confirmed"));JSONObject().put("restored",1).put("skipped",0)}
            "n6_backup_n4_restore"->{assertTrue(body.getBoolean("confirmed"));assertEquals(org,body.getString("organization"));JSONObject().put("restored",1).put("existing",0)}
            else->error("Unexpected backend operation")
        }}
        rule.onNodeWithText("Connecter Google Drive").performClick();waitFor("archive.lybackup")
        rule.onNodeWithText("Vérifier cette archive").assertIsNotEnabled()
        rule.onNode(hasSetTextAction() and hasText("Phrase secrète")).performScrollTo().performTextInput(p)
        rule.onNodeWithText("Vérifier cette archive").performScrollTo().performClick();waitFor("Empreinte identique")
        rule.onNodeWithText("Restaurer",substring=false).assertIsNotEnabled()
        assertEquals(listOf("n6_backup_compare"),ops.toList())
        rule.onNodeWithText("Confirmer la restauration des pièces manquantes").performScrollTo().performClick()
        rule.onNodeWithText("Restaurer",substring=false).performScrollTo().performClick();waitFor("Restaurées / ignorées")
        assertEquals(listOf("n6_backup_compare","n6_backup_media_restore"),ops.toList())
        rule.onNodeWithText("Restaurer les justificatifs N4").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Confirmer la récupération des justificatifs").performScrollTo().performClick()
        rule.onNodeWithText("Restaurer les justificatifs N4").performScrollTo().performClick();waitFor("Justificatifs restaurés / existants")
        assertEquals(listOf("n6_backup_compare","n6_backup_media_restore","n6_backup_n4_restore"),ops.toList())
    }
    @Test fun wrongOrganisationNeverSendsDigest(){
        val p="fixture-password-2026"
        val media=JSONObject().put("organization",org).put("items",JSONArray().put(JSONObject().put("id","fixture")))
        val n4=JSONObject().put("organization",org).put("items",JSONArray().put(JSONObject().put("id","fixture-n4")))
        val raw=OwnerArchive.seal(archive().put("organization","00000000-0000-0000-0000-000000000002").put("media",media).put("n4_media",n4),p)
        val listing="""{"files":[{"id":"file_1","name":"archive.lybackup","size":"${raw.size}"}]}"""
        val f=OwnerDriveInstrumentedTest.Fixture(ok(folder),ok(listing),ok(folder),ok(listing),200 to raw)
        val ops=java.util.concurrent.CopyOnWriteArrayList<String>()
        show(fixture=f){op,_->ops.add(op);JSONObject().put("same",true)}
        rule.onNodeWithText("Connecter Google Drive").performClick();waitFor("archive.lybackup")
        rule.onNodeWithText("Vérifier cette archive").assertIsNotEnabled()
        rule.onNode(hasSetTextAction() and hasText("Phrase secrète")).performScrollTo().performTextInput(p)
        rule.onNodeWithText("Vérifier cette archive").performScrollTo().performClick();waitFor("Opération non confirmée.")
        assertTrue(ops.isEmpty())
        rule.onNodeWithText("Restaurer",substring=false).assertDoesNotExist()
    }
}
