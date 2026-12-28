package cm.naxa.naxaservices.auth

import org.junit.Test
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class ServicesLiveDateTest {
    @Test fun authDate() = probe("functions/v1/naxa-services-auth")
    @Test fun mediaRpcDate() = probe("rest/v1/rpc/ns_v1_security_media_list")
    private fun probe(path:String) {
        val c=URL("https://idupfjbkwjcavyisxteo.supabase.co/"+path).openConnection() as HttpsURLConnection
        try {
            c.useCaches=false
            c.instanceFollowRedirects=false
            c.connectTimeout=12000
            c.readTimeout=15000
            c.requestMethod="OPTIONS"
            c.setRequestProperty("Origin","https://localhost")
            c.setRequestProperty("Access-Control-Request-Method","POST")
            val start=System.nanoTime()/1000000
            check(c.responseCode in 200..299)
            c.inputStream.use { it.readBytes() }
            val end=System.nanoTime()/1000000
            val dates=c.headerFields.entries.filter{it.key.equals("Date",true)}.flatMap{it.value}
            check(c.getHeaderField("Age").let{it==null||it=="0"})
            val clock=ResponseClock.parse(dates.single(),start,end)
            check(kotlin.math.abs(clock.now(end)-System.currentTimeMillis()) < 30000)
            check(clock.sessionDeadline(90,(clock.epoch/1000)+90,end)>end)
            println("LIVE "+path+" status="+c.responseCode+" date="+dates.single()+" rtt="+(end-start))
        } finally { c.disconnect() }
    }
}
