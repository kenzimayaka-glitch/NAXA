package cm.naxa.naxa360

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.AtomicFile
import java.io.*
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object OfflineResume {
    private const val LABEL="resume.personal.v1"
    private fun file(c:Context)=AtomicFile(File(c.noBackupFilesDir,"n360.resume"))
    private fun boot(c:Context)=Settings.Global.getInt(c.contentResolver,Settings.Global.BOOT_COUNT)
    private fun verifier(secret:String,salt:ByteArray):ByteArray {
        require(secret.length in 12..128 && secret.isNotBlank())
        val spec=PBEKeySpec(secret.toCharArray(),salt,600000,256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
    @Synchronized fun clear(context:Context) {
        file(context).delete()
    }

    @Synchronized fun enable(context:Context,scope:BookScope,origin:String,
                             passphrase:String,remaining:()->Long) {
        val salt=ByteArray(24).also { SecureRandom().nextBytes(it) }
        val hash=verifier(passphrase,salt)
        val data=ByteArrayOutputStream()
        DataOutputStream(data).use { out ->
            val started=SystemClock.elapsedRealtime()
            val ttl=remaining().coerceAtMost(900000L)
            check(ttl>0)
            out.writeUTF(origin)
            out.writeUTF(scope.id)
            out.writeInt(boot(context))
            out.writeLong(System.currentTimeMillis()+ttl)
            out.writeLong(started+ttl)
            out.write(salt)
            out.write(hash)
        }
        val sealed=BookVault.seal(LABEL,data.toByteArray())
        check(remaining()>0L)
        BookVault.replace(file(context),sealed)
    }

    internal class Handle(val book:PersonalBook,val valid:()->Boolean)
    @Synchronized fun resume(context:Context,origin:String,passphrase:String):Handle {
        val ticket=file(context)
        check(ticket.baseFile.length() in 29L..4096L)
        val raw=ticket.readFully()
        return DataInputStream(BookVault.unseal(LABEL,raw).inputStream()).use { input ->
            check(input.readUTF()==origin)
            val id=input.readUTF()
            val issuedBoot=input.readInt()
            check(issuedBoot==boot(context))
            val wall=input.readLong()
            val uptime=input.readLong()
            val salt=ByteArray(24).also { input.readFully(it) }
            val hash=ByteArray(32).also { input.readFully(it) }
            check(input.read()==-1 && MessageDigest.isEqual(hash,verifier(passphrase,salt)))
            val valid = {
                validOfflineLease(issuedBoot,boot(context),wall,uptime,System.currentTimeMillis(),SystemClock.elapsedRealtime()) &&
                    runCatching { ticket.readFully().contentEquals(raw) }.getOrDefault(false)
            }
            Handle(BookVault.load(context,id,false,valid),valid)
        }
    }
}
