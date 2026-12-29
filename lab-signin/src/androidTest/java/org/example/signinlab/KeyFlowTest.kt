package org.example.signinlab

import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.kiosko.InstallationPossession
import java.security.KeyStore
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.util.Base64
import org.json.JSONObject
import org.junit.Test

class KeyFlowTest {
    @Test fun isolated() {
        val args=InstrumentationRegistry.getArguments()
        val alias="isolated-counter"
        val vault=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        val encoder=Base64.getUrlEncoder().withoutPadding()
        fun entry()=vault.getEntry(alias,null) as KeyStore.PrivateKeyEntry
        fun fp()=MessageDigest.getInstance("SHA-256").digest(entry().certificate.publicKey.encoded)
            .joinToString(""){"%02x".format(it.toInt() and 255)}
        val answer=when(args.getString("phase")){
            "create"->{
                check(!vault.containsAlias(alias))
                KeyPairGenerator.getInstance("EC","AndroidKeyStore").apply {
                    initialize(InstallationPossession.specification(alias))
                    generateKeyPair()
                }
                check(entry().privateKey.encoded==null)
                check((entry().certificate as java.security.cert.X509Certificate)
                    .getExtensionValue("1.3.6.1.4.1.11129.2.1.17")==null)
                fp()
            }
            "sign"->{
                val data=JSONObject(String(Base64.getUrlDecoder().decode(args.getString("message")!!),Charsets.UTF_8))
                val proof=InstallationPossession.sign(entry(),fp(),data.getString("profile"),
                    data.getString("requestHash"),data.getLong("expiresAt"),"org.example.signinlab.test",
                    20,"a".repeat(64),"b".repeat(64))
                check(proof.length()==2 && !proof.has("certificateChain"))
                encoder.encodeToString(proof.toString().toByteArray())
            }
            "delete"->{vault.deleteEntry(alias);check(!vault.containsAlias(alias));"done"}
            else->error("unhandled")
        }
        InstrumentationRegistry.getInstrumentation().sendStatus(2,Bundle().apply {putString("lab_value",answer)})
    }
}
