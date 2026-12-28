package cm.naxa.campus237

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.util.Locale

class SchoolClosureTest {
    @get:Rule val ui=createComposeRule()
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private val fields=listOf("Dossier de démonstration · Non officiel","Centre A · Test","001947",
        "Session 2026","Avis version 1", "Texte de comparaison ".repeat(28), "Démarches ".repeat(58),
        "Correction ".repeat(54),"Référence synthétique · 104")
    @Test fun doualaSchoolYearBoundary(){
        val july=Instant.parse("2026-06-30T23:00:00Z").toEpochMilli()
        val october=Instant.parse("2026-09-30T23:00:00Z").toEpochMilli()
        assertFalse(schoolSummer(july-1,october))
        assertTrue(schoolSummer(july,october))
        assertTrue(schoolSummer(october-1,october))
        assertFalse(schoolSummer(october,october))
        assertFalse(schoolSummer(july,october+1))
        assertFalse(schoolSummer(july,Instant.parse("2027-08-01T00:00:00Z").toEpochMilli()))
        assertFalse(schoolSummer(-1,october))
        assertFalse(schoolSummer(july,Long.MAX_VALUE))
    }
    @Test fun officialWeatherLinkDoesNotSendContext(){
        val intent=nationalBulletinIntent()
        assertEquals(Intent.ACTION_VIEW,intent.action)
        assertEquals("https://meteocameroon.gov.cm/produits-services-meteorologie-nationale/bulletins-meteorologiques/",intent.dataString)
        assertNull(intent.extras)
        assertNull(intent.data!!.query)
        assertNull(intent.clipData)
        assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
        ui.setContent {MaterialTheme {SchoolWeather()}}
        ui.onNodeWithTag("edu-weather-link").assertIsDisplayed().assertHasClickAction()
        for(code in listOf("fr","ar","en","ff")){
            val cfg=android.content.res.Configuration(context.resources.configuration)
            cfg.setLocale(Locale.forLanguageTag(code))
            val local=context.createConfigurationContext(cfg)
            assertTrue(local.getString(R.string.edu_private_unavailable).isNotBlank())
            assertTrue(local.getString(R.string.edu_private_page,1,2).isNotBlank())
        }
    }
    @Test fun pdfPagesStayPrivateAndChangeWithVerifiedFields(){
        val original=fields.toList()
        fun temp()=context.noBackupFilesDir.list().orEmpty().filter{it.startsWith("edu-")}.toSet()
        val before=temp()
        val first=renderExamSheet(context,fields,0)
        assertTrue(first.pages>=2)
        val last=renderExamSheet(context,fields,first.pages-1)
        assertEquals(first.pages,last.pages)
        assertFalse(first.bitmap.sameAs(last.bitmap))
        val updated=renderExamSheet(context,fields.map{if(it=="001947")"000001" else it},0)
        assertFalse(first.bitmap.sameAs(updated.bitmap))
        assertEquals(original,fields)
        assertTrue(runCatching {renderExamSheet(context,fields,first.pages)}.isFailure)
        assertEquals(before,temp())
    }
    @Test fun navigationClosesOnCorrectionAndRevocation(){
        var current by mutableStateOf<List<String>?>(fields)
        ui.setContent {MaterialTheme {Column(Modifier.verticalScroll(rememberScrollState())){
            current?.let { PrivateExamSheet(it) }
        }}}
        fun click(tag:String)=ui.onNodeWithTag(tag).performScrollTo().performClick()
        fun ready()=ui.waitUntil(9000){ui.onAllNodesWithTag("edu-private-sheet").fetchSemanticsNodes().isNotEmpty()}
        click("edu-exam-preview")
        ready()
        ui.onNodeWithTag("edu-sheet-prev").assertIsNotEnabled()
        click("edu-sheet-next")
        ready()
        ui.onNodeWithTag("edu-sheet-prev").assertIsEnabled()
        ui.runOnIdle {current=fields+"Nouvelle version"}
        ui.onNodeWithTag("edu-private-sheet").assertDoesNotExist()
        click("edu-exam-preview")
        ready()
        ui.runOnIdle {current=null}
        ui.onNodeWithTag("edu-private-sheet").assertDoesNotExist()
        ui.onNodeWithTag("edu-exam-preview").assertDoesNotExist()
    }
}
