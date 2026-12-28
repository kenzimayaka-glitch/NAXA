package cm.naxa.naxa360

import java.time.Instant
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Test
import org.junit.Assert.*

class ServerTimeTest {
    private val raw = "Fri, 25 Dec 2026 12:00:00 GMT"
    private val date = Instant.parse("2026-12-25T12:00:00Z").toEpochMilli()
    private val actor="00000000-0000-4000-8000-000000000001"
    private val site="00000000-0000-4000-8000-000000000002"
    private var tick=500L
    private fun sample(wall: Long=date, start: Long=0L, headers:List<String> = listOf(raw),
                       age: List<String> = emptyList(), prior: ServerTime?=null) =
        ServerTime.sample(headers,age,start,prior,wall) { tick }
    private fun refused(block:()->Unit) {
        assertTrue(runCatching { block() }.exceptionOrNull() is RuntimeException)
    }
    private fun receipt()=JSONObject().put("actor",actor).put("site",site)
        .put("organization","00000000-0000-4000-8000-000000000003")
        .put("subject","agent").put("role","indicator-reader").put("edition",ORG_EDITION)
        .put("acceptedAt","2026-12-25T12:00:00.300Z").put("expiresAt",date+900300L)
        .put("indicators",JSONArray().put("score")).put("asOf","2026-12-25T12:00:00.000Z")

    private fun drift(offset:Long) {
        val proof = sample(date+offset)
        proof.checkWindow(date+90000L,120000L)
        val auth=JSONObject().put("user",JSONObject().put("id",actor)).put("expires_at",date/1000+3600)
        val (_,expiry)=verifiedIdentity(auth,proof.millis())
        tick+=140
        val anchor=sample(date+offset,500,prior=proof)
        anchor.checkIssued(date+300L)
        val org=OrganizationAccess.from(receipt(),actor,site,"fixture",expiry,anchor.millis(),anchor)
        val own=PersonalAccess.from(receipt().put("today","2026-12-25").put("role","personal-owner")
            .put("edition",PERSONAL_EDITION),actor,"fixture",expiry,anchor.millis(),anchor)
        assertSame(anchor,org.time)
        assertSame(anchor,own.time)
        assertEquals(date+900300L,org.expires)
        assertEquals(own.expiry,org.expires)
        val session=ReadSession("https://example.invalid",org.token,org.expires,time=anchor,elapsed={tick})
        val remaining=session.remaining()
        assertTrue(remaining in 898000L..900000L)
        tick+=remaining
        assertEquals(0L,session.remaining())
        refused { OrganizationAccess.from(receipt(),actor,site,"fixture",expiry,anchor.millis(),anchor) }
    }
    @Test fun behind84Seconds() = drift(-84000L)
    @Test fun ahead84Seconds() = drift(84000L)

    @Test fun rttAndWholeSecondAreDebited() {
        val anchor=sample()
        assertEquals(date+1499,anchor.millis())
        refused { anchor.checkWindow(date+1499,120000) }
        refused { anchor.checkWindow(date+121000,120000) }
        refused { anchor.checkWindow(date+86401000,86400000) }
        refused { anchor.checkIssued(date+1000) }
        refused { OrganizationAccess.from(receipt().put("acceptedAt","2026-12-25T12:00:01.000Z"),
            actor,site,"fixture",date+3600000,anchor.millis(),anchor) }
        tick=15001
        refused { sample() }
    }
    @Test fun missingDuplicateStaleMalformedOrCachedDateIsDenied() {
        refused { sample(headers=emptyList()) }
        refused { sample(headers=listOf(raw,raw)) }
        refused { sample(headers=listOf(raw.replace("Fri","Thu"))) }
        refused { sample(headers=listOf(raw.replace("GMT","UTC"))) }
        refused { sample(headers=listOf(raw.replace("25","32"))) }
        refused { sample(age=listOf("1")) }
        refused { sample(age=listOf("0","0")) }
        refused { sample(date+300001) }
        refused { sample(start=tick+1) }
    }
    @Test fun differentResponseCannotRollBackOrJump() {
        val first=sample()
        tick+=200
        refused { sample(start=500,prior=first,headers=listOf("Fri, 25 Dec 2026 11:59:59 GMT")) }
        refused { sample(start=500,prior=first,headers=listOf("Fri, 25 Dec 2026 12:01:00 GMT")) }
        tick+=10000
        refused { sample(start=tick-20,prior=first) }
    }
    @Test fun sleepConsumesProofAndRevocationWins() {
        val anchor=sample()
        fun channel()=ReadSession("https://example.invalid","fixture",date+90000,time=anchor,elapsed={tick})
        val a=channel()
        val b=channel()
        a.revoke()
        assertEquals(0L,a.remaining())
        tick+=90000
        assertEquals(0L,b.remaining())
        assertEquals(401,b.post("/unused",JSONObject()).first)
        refused { anchor.checkWindow(date+90000,120000) }
        tick+=86400001
        refused { anchor.millis() }
    }
    @Test fun elapsedRollbackPermanentlyInvalidatesAnchor() {
        val t=sample()
        tick+=200
        t.millis()
        tick--
        refused { t.millis() }
        tick+=400
        refused { t.millis() }
    }
    @Test fun offlineTicketCannotCrossRebootSleepOrExtendAfterWallRollback() {
        fun valid(boot:Int,wall:Long,elapsed:Long)=validOfflineLease(23,boot,date+900000,901000,wall,elapsed)
        assertTrue(valid(23,date,1000))
        assertFalse(valid(24,date,1000))
        assertFalse(valid(23,date-84000,1010))
        assertFalse(valid(23,date+1000,901000))
        assertFalse(valid(23,date+900000,2000))
    }

    @Test fun isolatedTlsPostBindsDateToExactSuccessfulResponse() {
        val dir=java.nio.file.Files.createTempDirectory("n360-time").toFile()
        var listener:java.net.ServerSocket?=null
        try {
            // Disposable loopback identity. No application or system keystore.
            val store=java.io.File(dir,"loop.p12")
            val pw=java.util.UUID.randomUUID().toString()
            val command=ProcessBuilder(java.io.File(System.getProperty("java.home"),"bin/keytool").path,
                "-genkeypair","-alias","loop","-keystore",store.path,"-storetype","PKCS12",
                "-storepass:env","LOOP_TEST","-keyalg","RSA","-keysize","2048","-validity","1",
                "-dname","CN=localhost","-ext","SAN=IP:127.0.0.1","-noprompt")
            command.environment()["LOOP_TEST"]=pw
            assertEquals(0,command.redirectErrorStream(true).start().waitFor())
            val ks=java.security.KeyStore.getInstance("PKCS12")
            store.inputStream().use { ks.load(it,pw.toCharArray()) }
            val km=javax.net.ssl.KeyManagerFactory.getInstance(javax.net.ssl.KeyManagerFactory.getDefaultAlgorithm())
            km.init(ks,pw.toCharArray())
            val tm=javax.net.ssl.TrustManagerFactory.getInstance(javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm())
            tm.init(ks)
            val server=javax.net.ssl.SSLContext.getInstance("TLS")
            server.init(km.keyManagers,null,null)
            val local=server.serverSocketFactory.createServerSocket(0,4,java.net.InetAddress.getByName("127.0.0.1"))
            listener=local
            local.soTimeout=10000
            val responseDate=java.time.format.DateTimeFormatter
                .ofPattern("EEE, dd MMM uuuu HH:mm:ss 'GMT'",java.util.Locale.US)
                .withZone(java.time.ZoneOffset.UTC)
            val worker=java.util.concurrent.FutureTask<Unit> {
                for (path in listOf("/denied","/redirect","/cached","/missing","/ok")) {
                    local.accept().use { socket ->
                        socket.soTimeout=8000
                        val reader=socket.getInputStream().bufferedReader(Charsets.US_ASCII)
                        check(reader.readLine()=="POST $path HTTP/1.1")
                        var contentLength=0
                        while(true) {
                            val line=checkNotNull(reader.readLine())
                            if(line.isEmpty()) break
                            if(line.startsWith("Content-Length:",true)) contentLength=line.substringAfter(':').trim().toInt()
                        }
                        check(contentLength==2 && reader.read()==123 && reader.read()==125)
                        val status=when(path) {
                            "/denied" -> "401 Unauthorized"
                            "/redirect" -> "302 Found"
                            else -> "200 OK"
                        }
                        val extra=when(path) {
                            "/redirect" -> "Location: /ok\r\n"
                            "/cached" -> "Age: 20\r\n"
                            else -> ""
                        }
                        val time=if(path=="/missing") "" else "Date: "+responseDate.format(Instant.now())+"\r\n"
                        val reply="HTTP/1.1 $status\r\n$time$extra"+"Content-Type: application/json\r\n"+
                            "Connection: close\r\nContent-Length: 2\r\n\r\n{}"
                        socket.getOutputStream().apply { write(reply.toByteArray(Charsets.US_ASCII)); flush() }
                    }
                }
            }
            Thread(worker,"local-https").apply { isDaemon=true; start() }
            val client=javax.net.ssl.SSLContext.getInstance("TLS")
            client.init(null,tm.trustManagers,null)
            val origin="https://127.0.0.1:"+local.localPort
            fun elapsed()=System.nanoTime()/1000000L
            val channel=ReadSession(origin,"fixture",System.currentTimeMillis()+60000,client.socketFactory,elapsed=::elapsed)
            var anchor:ServerTime?=null
            fun request(path:String)=channel.post(path,JSONObject()) { anchor=it }
            assertEquals(401,request("/denied").first)
            assertEquals(302,request("/redirect").first)
            refused { request("/cached") }
            refused { request("/missing") }
            assertNull(anchor)
            assertEquals(200,request("/ok").first)
            assertTrue(requireNotNull(anchor).millis()>=System.currentTimeMillis()-100L)
            worker.get(10,java.util.concurrent.TimeUnit.SECONDS)
        } finally {
            listener?.close()
            dir.deleteRecursively()
        }
    }
}
