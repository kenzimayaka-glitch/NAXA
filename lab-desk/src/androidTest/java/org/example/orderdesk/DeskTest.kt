package org.example.orderdesk

import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import org.json.JSONArray
import org.junit.Test

/** Offline fixture. It cannot open a socket or interact with a service. */
class DeskTest {
    @Test fun respondToLab() {
        val input=InstrumentationRegistry.getArguments()
        val vault=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias="anonymous-orders-test"
        val flags=Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        val result=when (input.getString("step")) {
            "new" -> {
                check(!vault.containsAlias(alias))
                val pair=KeyPairGenerator.getInstance("EC","AndroidKeyStore").run {
                    initialize(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN)
                        .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                        .setDigests(KeyProperties.DIGEST_SHA256).build())
                    generateKeyPair()
                }
                check(pair.private.encoded==null)
                Base64.encodeToString(pair.public.encoded,flags)
            }
            "prove" -> {
                val bytes=Base64.decode(checkNotNull(input.getString("challenge")),flags)
                check(bytes.size in 100..2048)
                val message=JSONArray(String(bytes,Charsets.UTF_8))
                check(message.length()==7 && message.getString(0)=="lab.invalid/counter/v1")
                val args=message.getJSONArray(6)
                if(message.getString(1)=="OPERATE"){
                    val req=args.getJSONArray(1)
                    val priced=args.getJSONArray(2)
                    check(req.getString(0)==priced.getString(0))
                    when(req.getString(0)){
                        "HOME","LIST" -> check(req.length()==1)
                        "STATE" -> check(req.getString(1)==priced.getString(1))
                        "QUOTE" -> check(req.getString(1)=="A" && req.getInt(2)==3 && priced.getInt(3)==1050)
                        "ORDER" -> check(req.getString(1)==priced.getString(1) && req.getString(2)=="A" &&
                            req.getInt(3)==3 && priced.getString(2)=="A" && priced.getInt(3)==3 &&
                            priced.getInt(4)==1050 && priced.getString(5)=="XAF")
                        "NOTE" -> check(req.getString(1)==priced.getString(1) && req.getString(2)=="OM" &&
                            req.getInt(3)==450 && priced.getString(2)=="OM" && priced.getString(3)=="deposit" &&
                            priced.getInt(4)==450 && priced.getString(5)=="XAF")
                        else -> error("unlisted")
                    }
                } else check(message.getString(1)=="BIND" && args.length()==3)
                val signature=Signature.getInstance("SHA256withECDSA").run {
                    initSign(vault.getKey(alias,null) as java.security.PrivateKey)
                    update(bytes)
                    sign()
                }
                Base64.encodeToString(signature,flags)
            }
            "dispose" -> {
                vault.deleteEntry(alias)
                check(!vault.containsAlias(alias))
                "erased"
            }
            else -> error("unknown")
        }
        InstrumentationRegistry.getInstrumentation().sendStatus(2,Bundle().apply{putString("desk_proof",result)})
    }
}
