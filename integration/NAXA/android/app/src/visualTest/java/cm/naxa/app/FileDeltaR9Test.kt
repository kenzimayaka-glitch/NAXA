package cm.naxa.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@LooperMode(LooperMode.Mode.PAUSED)
class FileDeltaR9Test {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val review = "Valider la relecture locale"
    private val ledger = "Montant comptable"
    private fun click(label:String) = ui.onNodeWithText(label).performScrollTo().performClick()
    private fun setup(count:Int, mismatch:Int=0, ledgerValue:String="100", conflict:Boolean=false) {
        val names=JSONArray()
        val sheets=JSONArray()
        val saved=JSONArray()
        for(i in 1..count){
            val name="Ligne témoin $i"
            names.put(name)
            sheets.put(JSONObject().put("name",name).put("changes",0).put("formulaDifferences",0).put("errors",0))
            saved.put(JSONObject().put("name",name).put("decision","applicable").put("evidence","QA-$i")
                .put("amounts",JSONObject().put("annex","100").put("ledger",if(i==1)ledgerValue else "100")))
        }
        val meta=JSONObject().put("sheets",sheets).put("formulaDifferences",0).put("cachedErrors",0)
        for(k in listOf("arithmetic","statementChecks","reconciliation"))
            meta.put(k,JSONObject().put("mismatch",if(k=="reconciliation")mismatch else 0))
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())){
                    NaxaAnnexReview("local-qa-dsf",meta,true,false,call={cmd,body ->
                        when(cmd){
                            "annexes" -> JSONObject().put("names",names).put("decisions",saved).put("revision",9).put("sealed",false)
                            "review" -> {
                                require(body!=null && body.getInt("revision")==9)
                                val submitted=body.getJSONArray("decisions")
                                require(submitted.length()==count)
                                for (i in 0 until count){
                                    val row=submitted.getJSONObject(i)
                                    require(row.getString("name")==names.getString(i))
                                    require(row.getString("evidence")=="QA-"+(i+1))
                                    require(row.getJSONObject("amounts").getString("ledger")=="100")
                                }
                                if(conflict) error("DSF_ANNEX_CONFLICT")
                                JSONObject().put("revision",10).put("locallyReviewed",true)
                            }
                            else -> error("Unexpected action")
                        }
                    },refresh={})
                }
            }
        }
        click("Examiner les annexes")
    }
    @Test fun statementGapPreventsLocalSealDespiteJustifiedRows(){
        setup(61,mismatch=1)
        ui.onNodeWithText(review).performScrollTo().assertIsNotEnabled()
    }
    @Test fun discrepancyMustBeReconciledBeforeAllRowsAreSealed(){
        setup(61,ledgerValue="101")
        ui.onNodeWithText(review).performScrollTo().assertIsNotEnabled()
        ui.onNodeWithText(ledger).performScrollTo().performTextReplacement("100")
        ui.onNodeWithText("Montants concordants").performScrollTo().assertIsDisplayed()
        click(review)
        ui.onNodeWithText("Confirmer").performClick()
        ui.onNodeWithText("Relecture locale enregistrée.").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText(review).assertDoesNotExist()
    }
    @Test fun concurrentRevisionDoesNotSealLocally(){
        setup(17,conflict=true)
        click(review)
        ui.onNodeWithText("Confirmer").performClick()
        ui.onNodeWithText("Une autre révision existe. Conservez vos corrections avant de recharger.").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText(review).performScrollTo().assertIsEnabled()
    }
}
