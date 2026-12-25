package cm.naxa.app

import org.json.JSONObject
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.util.UUID
import kotlinx.coroutines.runBlocking

class DriveDeltaR9Test {
    @Test fun newInstallResolvesEncryptedBackupUnderSameIdentityOnly() = runBlocking {
        val owner = UUID.randomUUID().toString()
        val other = UUID.randomUUID().toString()
        val pass = UUID.randomUUID().toString()
        val original = NaxaPersonalArchive.snapshot(JSONObject().put("id",owner)
            .put("first_name","Exemple").put("role","admin").put("access_token","forbidden"),owner)
        val encrypted = NaxaPersonalArchive.seal(original,pass)
        var reads=0
        fun fresh(account:String) = NaxaBackupDriveClient(owner, connection={ url ->
            check(url.protocol=="https" && url.host=="www.googleapis.com")
            val data=when {
                url.path=="/drive/v3/about" -> """{"user":{"permissionId":"$account"}}""".toByteArray()
                url.query=="alt=media" -> {
                    check(url.path=="/drive/v3/files/test-archive")
                    reads++
                    encrypted
                }
                url.query.contains("backup-folder-v1") -> """{"files":[{"id":"test-folder"}]}""".toByteArray()
                url.query.contains("encrypted-archive-v1") -> """{"files":[{"id":"test-archive","name":"s.naxabackup","size":"${encrypted.size}"}]}""".toByteArray()
                else -> error("Unexpected operation")
            }
            object : HttpURLConnection(url) {
                override fun connect()=Unit
                override fun disconnect()=Unit
                override fun usingProxy()=false
                override fun getResponseCode()=200
                override fun getInputStream()=ByteArrayInputStream(data)
            }
        },pause={error("Unexpected retry")})
        val expected=fresh("account-one").account("pilot")
        suspend fun restore(client:NaxaBackupDriveClient,uid:String):JSONObject {
            verifyNaxaBackupIdentity(expected,{},{client.account("fresh-token")})
            val bytes=client.get("fresh-token","test-archive")
            return NaxaPersonalArchive.verifyOwner(NaxaPersonalArchive.open(bytes,pass),uid)
        }
        check(runCatching{ restore(fresh("account-two"),owner) }.exceptionOrNull() is NaxaBackupAccountMismatch)
        check(reads==0)
        val result=restore(fresh("account-one"),owner)
        check(reads==1 && result.getString("owner")==owner && result.toString().contains("Exemple"))
        check(!result.toString().contains("forbidden") && !result.toString().contains("admin"))
        check(runCatching{restore(fresh("account-one"),other)}.exceptionOrNull() is IllegalArgumentException)
    }
}
