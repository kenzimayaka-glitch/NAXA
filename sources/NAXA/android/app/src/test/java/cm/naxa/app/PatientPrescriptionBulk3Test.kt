package cm.naxa.app

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class PatientPrescriptionBulk3Test {
    private val owner="41c7c975-bf55-4c52-92ff-daa252cc262d"
    private val pharmacy="8fff324a-70e5-4898-baa4-37563c072996"
    private val row="8807c044-da82-4b6d-8959-e2ac6ff4b174"
    private val root="https://fixture.invalid".toHttpUrl()
    private val pdf="%PDF-1.7\nfixture".toByteArray()
    private fun client(seen:MutableList<Request>, codes:List<Int>)=OkHttpClient.Builder().addInterceptor { chain ->
        val request=chain.request()
        seen.add(request)
        val n=seen.size
        val status=codes[n-1]
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            .code(status).message("fixture")
            .body((if(n==1) "{}" else "\""+row+"\"").toResponseBody("application/json".toMediaType()))
            .build()
    }.build()
    private fun body(request:Request)=Buffer().apply { request.body!!.writeTo(this) }.readUtf8()
    @Test fun ambiguousSubmissionIsNotRetriedOrDeleted() = runBlocking {
        val seen=mutableListOf<Request>()
        val failure=runCatching {
            submitPatientPrescription(client(seen,listOf(200,503)),root,"fixture-key","fixture-token",
                owner,pharmacy,"application/pdf",pdf,"") { true }
        }.exceptionOrNull()
        assertTrue(failure is IOException)
        assertEquals(listOf("POST","POST"),seen.map { it.method })
        assertEquals("/rest/v1/rpc/naxa_client_soumettre_ordonnance",seen.last().url.encodedPath)
    }
}
