package cm.naxa.app

import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import org.junit.Assert.*
import org.junit.Test

class DriveArchiveBoundaryTest {
    private fun client(body: String, seen: MutableList<URL>, listing:String) = NaxaBackupDriveClient(
        "f21d9ad2-9c94-48ed-96bf-27cdb7891788",
        connection = { url ->
            seen += url
            assertEquals("www.googleapis.com", url.host)
            val payload = when {
                url.query == "alt=media" -> body
                seen.size == 1 -> """{"files":[{"id":"fixture-folder"}]}"""
                seen.size == 2 -> listing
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


    @Test fun malformedSizesAndDuplicateVersionsCannotDownload() {
        fun entry(size:String) = """{"id":"fixture-file","name":"fixture.naxabackup","size":$size}"""
        for (rows in listOf(entry("4.99"),entry("4e0"),entry("9223372036854775809"),entry("4")+","+entry("4"))) {
            val seen=mutableListOf<URL>()
            val remote=client("test",seen,"""{"files":[$rows]}""")
            assertTrue(rows,runCatching { remote.get("fixture-token","fixture-file") }.isFailure)
            assertFalse(seen.any { it.query=="alt=media" })
        }
    }
    @Test fun invalidIdNeverContactsDrive(){
        val seen=mutableListOf<URL>()
        assertTrue(runCatching { client("test",seen,"{}").get("fixture-token","wrong/id") }.isFailure)
        assertTrue(seen.isEmpty())
    }
    @Test fun zeroReadFailsClosedInsteadOfLooping() {
        val wire=object: ByteArrayInputStream(byteArrayOf(1)) {
            var attempts=0
            override fun read(b:ByteArray,off:Int,len:Int)=if (++attempts==1) 0 else -1
        }
        assertTrue(runCatching { client("",mutableListOf(),"{}").bounded(wire,4) }.isFailure)
        assertEquals(1,wire.attempts)
    }
}
