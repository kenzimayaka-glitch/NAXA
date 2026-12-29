package cm.naxa.kiosko

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import org.json.JSONObject
import java.security.KeyFactory
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

/** A signing key, not an assertion of hardware residence or application integrity. */
internal object InstallationPossession {
    private val url = Base64.getUrlEncoder().withoutPadding()
    private val hex = Regex("[0-9a-f]{64}")
    private fun digest(bytes:ByteArray) = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }

    fun specification(alias:String): KeyGenParameterSpec =
        KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .build()

    fun localKey(key:PrivateKey) {
        check(key.encoded == null && key.algorithm == "EC")
        val info = KeyFactory.getInstance("EC","AndroidKeyStore").getKeySpec(key,KeyInfo::class.java)
        check(info.keySize == 256 && info.origin == KeyProperties.ORIGIN_GENERATED)
        check((info.purposes and KeyProperties.PURPOSE_SIGN) != 0)
    }

    fun sign(entry:KeyStore.PrivateKeyEntry, expected:String, purpose:String, nonce:String,
             expires:Long, packageName:String, version:Int, signer:String, apk:String):JSONObject {
        require(purpose in setOf("key-enroll","key-login","key-resume"))
        require(hex.matches(apk) && hex.matches(signer) && version>0)
        require(nonce.length==43 && expires>0 && packageName.matches(Regex("[a-zA-Z0-9_.]+")))
        val raw=Base64.getUrlDecoder().decode(nonce)
        require(raw.size==32 && url.encodeToString(raw)==nonce)
        val spki=entry.certificate.publicKey.encoded
        check(digest(spki)==expected)
        localKey(entry.privateKey)
        val message=listOf("INSTALLATION-POSSESSION-V1",purpose,nonce,expires.toString(),
            packageName,version.toString(),signer,apk,expected).joinToString("\n")
        val signature=Signature.getInstance("SHA256withECDSA").run {
            initSign(entry.privateKey)
            update(message.toByteArray(Charsets.UTF_8))
            sign()
        }
        return JSONObject().put("publicKey",url.encodeToString(spki))
            .put("installationSignature",url.encodeToString(signature))
    }
}
