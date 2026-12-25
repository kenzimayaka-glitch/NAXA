package cm.naxa.campus237

import android.graphics.Bitmap
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Export fixture-only recordings from the ephemeral emulator, not real school data. */
internal fun captureCampusUnslop(name: String) {
    check(name in setOf("book-parent", "book-moderation-dark", "library-reservation", "library-unavailable"))
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    val bitmap = checkNotNull(automation.takeScreenshot())
    try {
        val descriptors = automation.executeShellCommandRw("dd of=/data/local/tmp/campus-unslop-$name.png")
        ParcelFileDescriptor.AutoCloseInputStream(descriptors[0]).use { stdout ->
            ParcelFileDescriptor.AutoCloseOutputStream(descriptors[1]).use { stdin ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stdin))
            }
            check(stdout.read() == -1)
        }
    } finally {
        bitmap.recycle()
    }
}

@Composable private fun LocalizedLibrary(locale:Locale,host:CampusLibraryHost?){
    val localized=Configuration(LocalConfiguration.current).apply{setLocale(locale)}
    CompositionLocalProvider(LocalConfiguration provides localized){CampusPhysicalLibraryScreen(host){}}
}

class CampusUnslopUiInstrumentedTest {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()

    @Test fun libraryUsesVerifiedContextWithoutDuplicateWrite() {
        val request=PhysicalLibraryReservation.Entry("request-qa","school-qa","manual-007","pupil-qa","waiting")
        val snapshot=CampusLibraryCase("session-qa",
            PhysicalLibraryReservation.Actor("library-qa","school-qa","librarian"),
            PhysicalLibraryReservation.Title("manual-007","school-qa",true),
            PhysicalLibraryReservation.Pupil("pupil-qa","school-qa",true,true),
            request,emptyList(),10L)
        var submitted=0
        val host=object:CampusLibraryHost{
            override suspend fun load()=snapshot
            override suspend fun submit(request:PhysicalLibraryReservation.Entry){check(request==snapshot.request);submitted++}
            override suspend fun read(id:String)=if(id==request.id&&submitted==1)request else null
        }
        rule.setContent { CampusTheme(dark=false) { Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            LocalizedLibrary(Locale.FRENCH,host)
        } } }
        rule.waitUntil(10_000){rule.onAllNodesWithText("manual-007").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Ouvrage à réserver").assertExists()
        rule.onNodeWithText("Rang indicatif dans la file · 1").assertExists()
        rule.onNodeWithText("Réserver cet ouvrage").performScrollTo().performClick()
        rule.waitUntil(10_000){rule.onAllNodesWithText("Réservation enregistrée").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Réserver cet ouvrage").assertIsNotEnabled()
        rule.runOnIdle{assertEquals(1,submitted)}
        captureCampusUnslop("library-reservation")
    }

    @Test fun englishReservationCanBeCheckedWithoutResubmission(){
        val request=PhysicalLibraryReservation.Entry("request-2","school","book-2","pupil","waiting")
        val snapshot=CampusLibraryCase("session",
            PhysicalLibraryReservation.Actor("librarian","school","librarian"),
            PhysicalLibraryReservation.Title(request.title,"school",true),
            PhysicalLibraryReservation.Pupil(request.pupil,"school",true,true),
            request,listOf(request.copy(id="request-1",pupil="first")),10L)
        var submitted=0
        var readable=false
        val host=object:CampusLibraryHost{
            override suspend fun load()=snapshot
            override suspend fun submit(request:PhysicalLibraryReservation.Entry){submitted++;throw java.io.IOException()}
            override suspend fun read(id:String)=if(readable && id==request.id)request else null
        }
        rule.setContent { CampusTheme(dark=true){LocalizedLibrary(Locale.ENGLISH,host)} }
        rule.waitUntil(10_000){rule.onAllNodesWithText("Estimated queue position · 2").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Reserve this book").performScrollTo().performClick()
        rule.waitUntil(10_000){rule.onAllNodesWithText("Check without resending").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Reserve this book").assertIsNotEnabled()
        rule.runOnIdle{readable=true}
        rule.onNodeWithText("Check without resending").performScrollTo().performClick()
        rule.waitUntil(10_000){rule.onAllNodesWithText("Reservation registered").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Check without resending").assertDoesNotExist()
        rule.runOnIdle{assertEquals(1,submitted)}
    }

    @Test fun libraryWithoutHostShowsNoReservationAction() {
        rule.setContent { CampusTheme(dark=true) { Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            LocalizedLibrary(Locale.FRENCH,null)
        } } }
        rule.waitUntil(10_000){rule.onAllNodesWithText("La réservation n’est pas disponible.").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Réserver cet ouvrage").assertDoesNotExist()
        rule.onNodeWithText("Fermer").assertExists()
        captureCampusUnslop("library-unavailable")
    }
}
