package cm.naxa.rh

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HrDirectoryScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun refreshRemovesRowsBeforeReplyAndHonoursDenial() {
        val scope = DirectoryScope("tenant", "member", "site")
        val reply = kotlinx.coroutines.CompletableDeferred<DirectoryResponse>()
        val calls = java.util.concurrent.atomic.AtomicInteger()
        val binding = DirectoryBinding(scope, true) {
            if (calls.incrementAndGet() == 1) DirectoryResponse.Page(
                DirectoryPage(scope, listOf(DirectoryEntry("one", "Visible QA"))))
            else reply.await()
        }
        compose.setContent { MaterialTheme { BoundDirectory(binding) } }
        compose.waitUntil(10000) { compose.onAllNodesWithText("Visible QA").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("directory-refresh").performClick()
        compose.onNodeWithText("Visible QA").assertDoesNotExist()
        compose.onNodeWithTag("directory-search").assertDoesNotExist()
        reply.complete(DirectoryResponse.Denied)
        val denied = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .targetContext.getString(R.string.hr_denied)
        compose.waitUntil(10000) { compose.onAllNodesWithText(denied).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("directory-refresh").assertDoesNotExist()
        compose.onNodeWithTag("directory-retry").assertDoesNotExist()
        compose.runOnIdle { check(calls.get() == 2) }
    }

    @Test fun hostRejectsCrossSiteThenRetriesAndRemovesAccess() {
        val scope = DirectoryScope("tenant","member","site")
        val calls = java.util.concurrent.atomic.AtomicInteger()
        val binding = mutableStateOf<DirectoryBinding?>(DirectoryBinding(scope,true) { req ->
            val wrong = calls.incrementAndGet() == 1
            DirectoryResponse.Page(DirectoryPage(if (wrong) req.scope.copy(site="other") else req.scope,
                listOf(DirectoryEntry("qa", if (wrong) "Wrong QA" else "Current QA"))))
        })
        compose.setContent { MaterialTheme { BoundDirectory(binding.value) } }
        compose.waitUntil(10000) { compose.onAllNodesWithTag("directory-retry").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Wrong QA").assertDoesNotExist()
        compose.onNodeWithTag("directory-retry").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Current QA").fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { binding.value = DirectoryBinding(scope,false) { calls.incrementAndGet(); DirectoryResponse.Denied } }
        compose.onNodeWithText("Current QA").assertDoesNotExist()
        compose.onNodeWithTag("directory-retry").assertDoesNotExist()
        compose.runOnIdle { check(calls.get() == 2) }
    }

    @Test fun searchHandlesAccentsAndClearsWithoutChangingNames() {
        val data = DirectoryState.Ready(listOf(
            DirectoryEntry("a", "Élise Témoin"), DirectoryEntry("b", "Alice Exemple")
        ))
        compose.setContent { MaterialTheme { HrDirectoryScreen(data) } }
        compose.onNodeWithTag("directory-search").performTextInput("TEM  elis")
        compose.onNodeWithText("Élise Témoin").assertIsDisplayed()
        compose.onNodeWithText("Alice Exemple").assertDoesNotExist()
        compose.onNodeWithTag("directory-count").assertIsDisplayed()
        compose.onNodeWithTag("directory-clear").performClick()
        compose.onNodeWithTag("directory-count").assertDoesNotExist()
        compose.onNodeWithText("Alice Exemple").assertIsDisplayed()
    }

    @Test fun searchIsClearedWhenAccessIsWithdrawn() {
        val page = DirectoryState.Ready(listOf(DirectoryEntry("one","Alpha QA"), DirectoryEntry("two","Beta QA")))
        val shown = mutableStateOf<DirectoryState>(page)
        compose.setContent { MaterialTheme { HrDirectoryScreen(shown.value) } }
        compose.onNodeWithTag("directory-search").performTextInput("ALPH")
        compose.onNodeWithText("Alpha QA").assertIsDisplayed()
        compose.onNodeWithText("Beta QA").assertDoesNotExist()
        compose.runOnIdle { shown.value = DirectoryState.Denied }
        compose.onNodeWithTag("directory-search").assertDoesNotExist()
        compose.onNodeWithText("Alpha QA").assertDoesNotExist()
        compose.runOnIdle { shown.value = page }
        compose.onNodeWithText("Beta QA").assertIsDisplayed()
    }

    @Test fun withdrawingAccessImmediatelyRemovesEmployeeRows() {
        val fixture = "Synthetic QA employee"
        val shown = mutableStateOf<DirectoryState>(
            DirectoryState.Ready(listOf(DirectoryEntry("qa-only", fixture)))
        )
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                MaterialTheme { HrDirectoryScreen(shown.value) }
            }
        }
        compose.onNodeWithText(fixture).assertIsDisplayed()
        compose.runOnIdle { shown.value = DirectoryState.Denied }
        compose.onNodeWithText(fixture).assertDoesNotExist()
        val expected = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .targetContext.getString(R.string.hr_denied)
        compose.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test fun legitimateEmptyAndFailureAreDifferentMessages() {
        val shown = mutableStateOf<DirectoryState>(DirectoryState.Empty)
        val ctx = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                MaterialTheme { HrDirectoryScreen(shown.value) }
            }
        }
        compose.onNodeWithText(ctx.getString(R.string.hr_empty)).assertIsDisplayed()
        compose.runOnIdle { shown.value = DirectoryState.Unavailable }
        compose.onNodeWithText(ctx.getString(R.string.hr_empty)).assertDoesNotExist()
        compose.onNodeWithText(ctx.getString(R.string.hr_unavailable)).assertIsDisplayed()
        compose.runOnIdle {
            val reader = DirectoryReadLifecycle()
            val oldSite = DirectoryScope("org", "member", "old-site")
            val newSite = oldSite.copy(site = "new-site")
            reader.replaceSession(oldSite, directoryGranted = true)
            val obsolete = requireNotNull(reader.startRead())
            reader.replaceSession(newSite, directoryGranted = true)
            val retry = requireNotNull(reader.startRead())
            reader.acceptResponse(obsolete, DirectoryResponse.Page(DirectoryPage(oldSite,
                listOf(DirectoryEntry("old", "Stale employee fixture")))))
            reader.acceptResponse(retry, DirectoryResponse.Page(DirectoryPage(newSite,
                listOf(DirectoryEntry("new", "Current employee fixture")))))
            shown.value = reader.state
        }
        compose.onNodeWithText("Stale employee fixture").assertDoesNotExist()
        compose.onNodeWithText("Current employee fixture").assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.hr_unavailable)).assertDoesNotExist()
    }
}
