package cm.naxa.widemeet

import android.os.SystemClock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.widemeet.auth.AuthGateway
import cm.naxa.widemeet.auth.Session
import cm.naxa.widemeet.auth.Workspace
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfessionalMailTest {
    @get:Rule val ui = createComposeRule()
    private val alice = "00000000-0000-4000-8000-000000000001"
    private val bob = "00000000-0000-4000-8000-000000000002"
    private val outsider = "00000000-0000-4000-8000-000000000003"
    private val attachment = "00000000-0000-4000-8000-000000000004"
    private val draft = WorkDraft(peer = bob, subject = "Planning", body = "Lundi\n9 h", signature = "A.")
    private fun collect(vararg rows: JSONObject) =
        JSONObject().put("items", JSONArray().also { array -> rows.forEach { array.put(it) } })
    private fun row(value: WorkDraft = draft) = JSONObject().put("sender_id", alice)
        .put("recipient_id", bob).put("id", value.id).put("created_at", "2026-12-25")
        .put("body", value.signedLetter().envelope())

    @Test fun typedEnvelopePreservesOrdinaryChatAndRejectsMalformedHeaders() {
        val letter = draft.signedLetter()
        assertEquals("[WideMeet Mail/1]\nPlanning\n\nLundi\n9 h\n\n—\nA.", letter.envelope())
        assertEquals(letter, readLetter(letter.envelope()))
        assertNull(readLetter("Chat\n" + letter.envelope()))
        assertNull(readLetter(MAIL_PREFIX + "\nSubject\nforeign\nBody"))
        assertTrue(runCatching { draft.copy(subject = "A\nB").signedLetter().envelope() }.isFailure)
        assertTrue(runCatching { draft.copy(body = "a".repeat(2000)).signedLetter().envelope() }.isFailure)
        assertTrue(mailEntries(collect(row().put("body", "Chat")), alice, bob).isEmpty())
    }

    @Test fun receiptRejectsConfusedAccountsAndDuplicates() {
        assertTrue(runCatching { mailEntries(collect(row().put("recipient_id", outsider)), alice, bob) }.isFailure)
        assertTrue(runCatching { mailEntries(collect(row(), row()), alice, bob) }.isFailure)
        assertTrue(mailEntries(collect(row()), alice, bob).single().outgoing)
        assertFalse(mailEntries(collect(row()), bob, alice).single().outgoing)
    }

    @Test fun lostReceiptIsReadBackAndVerificationNeverResends() = runBlocking {
        var sent = 0
        val transport: MailTransport = { action, data ->
            assertEquals(bob, data.getString("peer_id"))
            when (action) {
                "center-send" -> {
                    sent++
                    assertEquals(draft.id, data.getString("message_id"))
                    throw java.io.IOException("response lost")
                }
                "center-thread" -> {
                    assertEquals(MAIL_PREFIX, data.getString("query"))
                    collect(row())
                }
                else -> error("unexpected action")
            }
        }
        for (d in listOf(draft, draft.copy(pending = true))) {
            val result = submitMail(alice, d, transport) { _, _ -> false }
            assertEquals(draft.id, result.letters.single().id)
        }
        assertEquals(1, sent)
    }

    @Test fun wrongReplyOrContentCannotConfirmMail() = runBlocking {
        val pending = draft.copy(pending = true, replyTo = attachment)
        val stale: MailTransport = { _, _ -> collect(row()) }
        assertTrue(runCatching { submitMail(alice, pending, stale) { _, _ -> false } }.isFailure)
        assertTrue(runCatching { submitMail(alice, pending.copy(replyTo = null, body = "Changed"), stale) { _, _ -> false } }.isFailure)
    }

    @Test fun withdrawnFileBlocksSendingAndForwardingRequiresRecipient() = runBlocking {
        var calls = 0
        val withFile = draft.copy(file = attachment)
        val transport: MailTransport = { _, _ -> calls++; collect(row(withFile)) }
        assertTrue(runCatching { submitMail(alice, withFile, transport) { _, _ -> false } }.isFailure)
        assertEquals(0, calls)
        val transfer = forwardText(mailEntries(collect(row(withFile)), bob, alice).single())
        assertEquals("", transfer.peer)
        assertEquals("", transfer.file)
        assertNull(transfer.replyTo)
        assertNotEquals(draft.id, transfer.id)
    }

    @Test fun explicitConfirmationSendsOneInternalLetterAndReadsItBack() {
        val gateway = AuthGateway(InstrumentationRegistry.getInstrumentation().targetContext, "")
        val now = System.currentTimeMillis()
        val session = Session("WIDEMEET", "a".repeat(32), alice, outsider, now + 600000L,
            now, now, SystemClock.elapsedRealtime(), false, attachment,
            listOf(Workspace(attachment, "enterprise", "Test", "staff", true)))
        val desk = MailDesk()
        var written: JSONObject? = null
        var sends = 0
        val transport: MailTransport = { action, data ->
            when (action) {
                "center-contacts" -> collect(JSONObject().put("member_id", bob).put("display_name", "Bob"))
                "center-send" -> {
                    sends++
                    check(data.getString("peer_id") == bob)
                    written = row().put("id", data.getString("message_id")).put("body", data.getString("body"))
                    JSONObject().put("sent", true)
                }
                "center-thread" -> written?.let { collect(it) } ?: collect()
                else -> error("unexpected action")
            }
        }
        ui.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ProfessionalMail(false, gateway, session, desk, close = {}, request = transport)
                }
            }
        }
        ui.onNodeWithTag("mail-new").performScrollTo().performClick()
        ui.onNodeWithTag("mail-peer-" + bob).performScrollTo().performClick()
        ui.onNodeWithTag("mail-subject").performScrollTo().performTextInput("Planning")
        ui.onNodeWithTag("mail-body").performScrollTo().performTextInput("Monday")
        ui.onNodeWithTag("mail-submit").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(0, sends) }
        ui.onNodeWithTag("mail-confirm").performClick()
        ui.onNodeWithTag("mail-verified").assertExists()
        ui.runOnIdle {
            assertTrue(desk.drafts.isEmpty())
            assertEquals(1, sends)
            assertEquals("Monday", readLetter(checkNotNull(written).getString("body"))?.text)
        }
    }
}
