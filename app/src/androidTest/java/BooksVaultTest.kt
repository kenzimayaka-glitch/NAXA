package cm.naxa.btp

import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import java.util.UUID
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class BooksVaultTest {
    @get:Rule val ui = createComposeRule()

    @Test fun reopenIsolateAndPurge() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val site = "sync-test-" + UUID.randomUUID()
        fun open(s:String) = Vault(ctx, partition = s).siteBooks()
        val primary = open(site)
        val other = open(site + "-other")
        val first = listOf(listOf("p1","tender","1","100","offre","Q1","F1"))
        val second = first + listOf(listOf("p2","daily","2","200","briefing"))
        try {
            primary.saveChecked(emptyList(),first)
            assertEquals(first,open(site).read())
            assertTrue(other.read().isEmpty())
            assertTrue(bookSlice(open(site).read(),"p2","tender").isEmpty())
            other.saveChecked(emptyList(),first)
            open(site).saveChecked(first,second)
            try {
                primary.saveChecked(first,first)
                fail("stale revision accepted")
            } catch (_: StaleJournal) { }
            assertEquals(second,open(site).read())
            primary.erase()
            assertTrue(open(site).read().isEmpty())
            assertEquals(first,other.read())
        } finally {
            primary.erase()
            other.erase()
        }
    }

    @Test fun loadFailureDoesNotOfferBlankForm() {
        ui.setContent {
            MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
                SiteBooks("JOB",true,{ throw IllegalStateException() }) { _,_ -> error("unexpected save") }
            } }
        }
        ui.onNodeWithTag("openSiteBooks").performScrollTo().performClick()
        ui.onNodeWithTag("book-daily").performScrollTo().performClick()
        ui.waitUntil(6000) { ui.onAllNodesWithTag("bookStatus").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Cannot read records. Entry paused.").assertExists()
        ui.onNodeWithText("Reload").assertExists()
    }
}
