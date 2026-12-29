package org.example.bindinglab

import android.os.Bundle
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.security.*
import java.security.spec.ECGenParameterSpec
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import java.net.*
import java.util.UUID

// Test-only peer. The remote address cannot be supplied by a caller.
private fun rpc(obj:JSONObject):JSONObject=Socket().use { s ->
    s.soTimeout=6000
    s.connect(InetSocketAddress("127.0.0.1",39483),6000)
    s.getOutputStream().apply { write((obj.toString()+"\n").toByteArray());flush() }
    JSONObject(checkNotNull(s.getInputStream().bufferedReader().readLine()))
}
private fun enc(b:ByteArray)=Base64.encodeToString(b,Base64.NO_WRAP)
private fun dec(s:String)=Base64.decode(s,Base64.NO_WRAP)
private fun hash(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it.toInt() and 255)}

internal class LocalBinding(ctx:Context) {
    private val prefs=ctx.getSharedPreferences("lab-only",Context.MODE_PRIVATE)
    private val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    private val device=checkNotNull(prefs.getString("device",UUID.randomUUID().toString()))
    private val primary="binding-"+device
    private val vault="sealed-"+device
    private fun pub()=store.getCertificate(primary).publicKey.encoded
    private fun fingerprint()=hash(pub())
    fun create():String {
        check(!store.containsAlias(primary) && !store.containsAlias(vault) && prefs.all.isEmpty())
        check(prefs.edit().putString("device",device).commit())
        // No attestation is requested. This is never a hardware assurance claim.
        val pair=KeyPairGenerator.getInstance("EC","AndroidKeyStore").run {
            initialize(KeyGenParameterSpec.Builder(primary,KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256).build())
            generateKeyPair()
        }
        check(pair.private.encoded==null && pair.public.encoded.contentEquals(pub()))
        val key=KeyGenerator.getInstance("AES","AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(vault,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
        check(key.encoded==null)
        val offer=rpc(JSONObject().put("op","offer").put("device",device).put("spki",enc(pub())))
        check(offer.getBoolean("ok") && offer.getString("state")=="untrusted")
        return device+"."+fingerprint()
    }
    private fun vaultKey()=store.getKey(vault,null) as SecretKey
    private fun scope()=("sealed-demo/v1|"+device+"|"+fingerprint()).toByteArray()
    fun seal(s:String) {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,vaultKey())
        c.updateAAD(scope())
        check(c.iv.size==12)
        val box=enc(c.iv+c.doFinal(s.toByteArray()))
        check(prefs.edit().putString("sealed",box).commit())
        check(!prefs.all.values.contains(s))
    }
    fun recover(tamper:Boolean=false):String {
        val box=dec(checkNotNull(prefs.getString("sealed",null)))
        check(box.size>28)
        if(tamper)box[box.lastIndex]=(box.last().toInt() xor 1).toByte()
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,vaultKey(),GCMParameterSpec(128,box.copyOfRange(0,12)))
        c.updateAAD(scope())
        return String(c.doFinal(box.copyOfRange(12,box.size)),Charsets.UTF_8)
    }
    fun begin(purpose:String,credential:String,other:Boolean=false):JSONObject {
        val who=if(other)UUID.randomUUID().toString() else device
        return rpc(JSONObject().put("op","start").put("purpose",purpose).put("device",who).put("credential",credential))
    }
    fun evidence(purpose:String,credential:String,alter:Boolean=false,alien:Boolean=false):JSONObject {
        val reply=begin(purpose,credential)
        check(reply.getBoolean("ok"))
        val body=reply.getString("body")
        val b=JSONObject(body)
        check(b.getString("audience")=="LIMITED-DEMO-ONLY/v1" && b.getString("purpose")==purpose)
        check(b.getString("key")==fingerprint()&&b.getString("device")==device)
        check(b.getLong("expires")-b.getLong("issued") in 1L..45000L)
        val privateKey=if(alien)KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec("secp256r1"))
        }.generateKeyPair().private else store.getKey(primary,null) as PrivateKey
        val sig=Signature.getInstance("SHA256withECDSA").run {
            initSign(privateKey)
            update((if(alter)body+" " else body).toByteArray())
            sign()
        }
        return JSONObject().put("op","finish").put("nonce",b.getString("nonce")).put("proof",enc(sig))
    }
    fun match(r:JSONObject):String {
        check(r.getBoolean("ok")&&r.getString("profile")=="possession-only"&&r.length()==4)
        return r.getString("receipt").also{check(it.matches(Regex("[0-9a-f]{64}")))}
    }
    fun checkDenied(r:JSONObject) { check(!r.getBoolean("ok")&&r.length()==1) }
    fun remove(){
        for(s in listOf(primary,vault)){store.deleteEntry(s);check(!store.containsAlias(s))}
        check(prefs.edit().clear().commit())
        check(prefs.all.isEmpty())
    }
}

@RunWith(AndroidJUnit4::class)
class BindingTest {
    @Test fun phase() {
        val i=InstrumentationRegistry.getInstrumentation()
        val args=InstrumentationRegistry.getArguments()
        val b=LocalBinding(i.targetContext)
        val marker=when(args.getString("stage")){
            "create"->b.create()
            "bind"->{
                val permit=checkNotNull(args.getString("broker"))
                val request=b.evidence("BIND",permit)
                val fresh=b.match(rpc(request))
                b.checkDenied(rpc(request))
                b.checkDenied(b.begin("BIND",permit))
                b.seal(fresh)
                hash(fresh.toByteArray())
            }
            "resume"->{
                check(runCatching { b.recover(true) }.isFailure)
                val old=b.recover()
                b.checkDenied(b.begin("RESUME",old,true))
                b.checkDenied(rpc(b.evidence("RESUME",old,alter=true)))
                b.checkDenied(rpc(b.evidence("RESUME",old,alien=true)))
                val first=b.evidence("RESUME",old)
                val stale=b.evidence("RESUME",old)
                val fresh=b.match(rpc(first))
                check(fresh!=old)
                b.checkDenied(rpc(first))
                b.checkDenied(rpc(stale))
                b.checkDenied(b.begin("RESUME",old))
                b.seal(fresh)
                hash(fresh.toByteArray())
            }
            "requests"->{
                val old=b.recover()
                for(action in listOf("BUSINESS","READ","CASH","CUSTOMER","SYNC","EXPORT","ADMIN","OFFLINE","RESET","BIND_DEVICE")){
                    b.checkDenied(b.begin(action,old))
                }
                for(action in listOf("ASK_HELP","CHECK_EQUIPMENT")){
                    val request=b.evidence(action,old)
                    val reply=rpc(request)
                    check(reply.length()==2&&reply.getString("state")=="pending-independent-review")
                    b.checkDenied(rpc(request))
                }
                "pending"
            }
            "held"->{
                val pending=b.evidence("RESUME",b.recover())
                // Lab bridge only, no credential returned.
                enc(pending.toString().toByteArray())
            }
            "denied"->{
                b.checkDenied(b.begin("RESUME",b.recover()))
                "denied"
            }
            "cleanup"->{b.remove();"removed"}
            else->error("stage")
        }
        // Read privately by the local test coordinator, never emitted to CI output.
        i.sendStatus(2,Bundle().apply{putString("binding_result",marker)})
    }
}
