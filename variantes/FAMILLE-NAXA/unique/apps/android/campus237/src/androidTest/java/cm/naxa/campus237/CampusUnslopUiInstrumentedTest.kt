package cm.naxa.campus237

import android.graphics.Bitmap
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
            CampusPhysicalLibraryScreen(host){}
        } } }
        rule.waitUntil(10_000){rule.onAllNodesWithText("manual-007").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Ouvrage à réserver").assertExists()
        rule.onNodeWithText("Réserver cet ouvrage").performScrollTo().performClick()
        rule.waitUntil(10_000){rule.onAllNodesWithText("Réservation enregistrée").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Réserver cet ouvrage").assertIsNotEnabled()
        rule.runOnIdle{assertEquals(1,submitted)}
        captureCampusUnslop("library-reservation")
    }

    @Test fun libraryWithoutHostShowsNoReservationAction() {
        rule.setContent { CampusTheme(dark=true) { Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            CampusPhysicalLibraryScreen(null){}
        } } }
        rule.waitUntil(10_000){rule.onAllNodesWithText("La réservation n’est pas disponible.").fetchSemanticsNodes().size==1}
        rule.onNodeWithText("Réserver cet ouvrage").assertDoesNotExist()
        rule.onNodeWithText("Fermer").assertExists()
        captureCampusUnslop("library-unavailable")
    }
}
