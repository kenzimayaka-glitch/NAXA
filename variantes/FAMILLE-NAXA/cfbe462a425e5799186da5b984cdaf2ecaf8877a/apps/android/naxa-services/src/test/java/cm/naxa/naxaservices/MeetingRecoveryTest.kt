package cm.naxa.naxaservices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.util.UUID

class MeetingRecoveryTest {
    @Test fun uncertainOperationsKeepTheirOriginalRequest() {
        var ids = 0
        fun nextId() = "event-${++ids}"
        val reaction = MeetingChange.Interaction("reaction", "like", null)
        val first = requireNotNull(reserveMeetingChange(null, reaction, ::nextId))
        assertSame(first, reserveMeetingChange(first, reaction.copy(), ::nextId))
        assertNull(reserveMeetingChange(first, reaction.copy(value = "clap"), ::nextId))
        val second = requireNotNull(reserveMeetingChange(null, reaction.copy(value = "clap"), ::nextId))
        assertFalse(first.requestId == second.requestId)
        assertEquals(2, ids)
    }

    @Test fun explicitCreationRetryAfterRecreatingCacheReusesOnlyItsIdAndInstant() {
        val folder = Files.createTempDirectory("meeting-replay-test").toFile()
        try {
            fun cache(owner: String) = MeetingCreationReplayCache(owner,
                { key -> File(folder, key).takeIf(File::isFile)?.readText() },
                { key, value -> File(folder, key).writeText(value) },
            )
            val sameScope = meetingReplayScope("org", "member", "promoter", "device", "site")
            val changedSite = meetingReplayScope("org", "member", "promoter", "device", "site-2")
            val changedMember = meetingReplayScope("org", "member-2", "promoter", "device", "site")
            val privateDraft = "Sensitive title and agenda must not be persisted"
            val at = Instant.parse("2026-12-20T09:00:00Z")
            val first = cache(sameScope).reserve(privateDraft, { at })
            assertFalse(File(folder, sameScope).readText().contains(privateDraft))
            val recreated = cache(sameScope)
            assertEquals(first, recreated.reserve(privateDraft, { error("Must retain original time") }) { error("Must retain original ID") })
            assertFalse(first.requestId == cache(changedSite).reserve(privateDraft, { at }).requestId)
            assertFalse(first.requestId == cache(changedMember).reserve(privateDraft, { at }).requestId)
            val changed = recreated.reserve("Intentionally changed draft", { at })
            assertFalse(first.requestId == changed.requestId)
            recreated.acknowledge(first)
            assertEquals(changed, cache(sameScope).reserve("Intentionally changed draft", { at }))
            recreated.acknowledge(changed)
            assertEquals("", File(folder, sameScope).readText())
            val later = UUID.randomUUID()
            assertEquals(later, cache(sameScope).reserve("Intentionally changed draft", { at }) { later }.requestId)
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test fun calendarRevisionsRetainUidAndDoNotInjectCalendarProperties() {
        val start = Instant.parse("2026-12-11T09:00:00Z")
        val id = "81b8dd20-69d9-46c5-aac6-d93a0bde56f9"
        val title = "Réunion; équipe, suivi\r\nATTENDEE:private " + "🟡".repeat(26)
        val scheduled = meetingCalendarFile(id, title, start, 45, 2, false, start)
        val cancelled = meetingCalendarFile(id, title, start, 45, 3, true, start)
        assertTrue(scheduled.contains("UID:$id@naxa-services\r\n"))
        assertTrue(cancelled.contains("UID:$id@naxa-services\r\n"))
        assertTrue(cancelled.contains("SEQUENCE:3\r\nSTATUS:CANCELLED\r\n"))
        assertTrue(scheduled.contains("DTEND:20261211T094500Z\r\n"))
        assertTrue(scheduled.contains("CLASS:PRIVATE\r\n"))
        assertFalse(scheduled.contains("\r\nATTENDEE:"))
        assertTrue(scheduled.split("\r\n").all { it.toByteArray(Charsets.UTF_8).size <= 75 })
        assertTrue(scheduled.replace("\r\n ", "").contains("Réunion\\; équipe\\, suivi\\nATTENDEE:private " + "🟡".repeat(26)))
    }
}
