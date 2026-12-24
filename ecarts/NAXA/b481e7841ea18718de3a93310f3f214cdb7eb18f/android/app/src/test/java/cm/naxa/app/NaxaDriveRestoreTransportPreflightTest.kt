package cm.naxa.app

import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import org.junit.Assert.*
import org.junit.Test

class NaxaDriveRestoreTransportPreflightTest {
    private fun client(body: String, seen: MutableList<URL>) = NaxaBackupDriveClient(
        "f21d9ad2-9c94-48ed-96bf-27cdb7891788",
        connection = { url ->
            seen += url
            assertEquals("www.googleapis.com", url.host)
            val payload = when {
                url.query == "alt=media" -> body
                seen.size == 1 -> """{"files":[{"id":"fixture-folder"}]}"""
                seen.size == 2 -> """{"files":[{"id":"fixture-file","name":"fixture.naxabackup","size":"4"}]}"""
                else -> error("Unexpected request")
            }
            object : HttpURLConnection(url) {
                override fun connect() = Unit
                override fun disconnect() = Unit
                override fun usingProxy() = false
                override fun getResponseCode() = 200
                override fun getInputStream() = ByteArrayInputStream(payload.toByteArray())
            }
        },
        pause = { fail("Unexpected retry") },
    )

    @Test fun newClientFindsAndDownloadsTheExactListedFixtureBytes() {
        val seen = mutableListOf<URL>()
        assertArrayEquals("test".toByteArray(), client("test", seen).get("fixture-token", "fixture-file"))
        assertEquals(3, seen.size)
        assertTrue(seen.last().path.endsWith("/fixture-file"))
    }

    @Test fun unlistedArchiveNeverTriggersFileDownload() {
        val seen = mutableListOf<URL>()
        assertTrue(runCatching { client("test", seen).get("fixture-token", "unlisted-file") }.isFailure)
        assertEquals(2, seen.size)
        assertFalse(seen.any { it.query == "alt=media" })
    }

    @Test fun truncatedDownloadCannotBeRestoredAsACompleteArchive() {
        val seen = mutableListOf<URL>()
        assertTrue(runCatching { client("bad", seen).get("fixture-token", "fixture-file") }.isFailure)
        assertEquals(3, seen.size)
    }
}
