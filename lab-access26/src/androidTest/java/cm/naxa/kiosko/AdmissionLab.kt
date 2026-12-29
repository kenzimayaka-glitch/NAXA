package cm.naxa.kiosko

import android.os.Build
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import java.security.*
import java.security.spec.ECGenParameterSpec
import java.util.UUID
import java.util.concurrent.*

/** Offline policy experiment. The trust input is a synthetic verdict, never an Android attestation. */
@RunWith(AndroidJUnit4::class)
class AdmissionLab {
    private val sdk = Build.VERSION.SDK_INT
    private fun announce(text:String) {
        val b=android.os.Bundle()
        b.putString("lab","API$sdk $text")
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendStatus(2,b)
    }
    @Test fun advice() {
        check(AccessAid.next(ProviderException("not for display")) == DeviceNext.UNKNOWN)
        check(AccessAid.remoteStatus(400)==AccessAid.remoteStatus(403))
        check(AccessAid.remoteStatus(429)==RemoteIssue.BUSY)
        check(AccessAid.remoteStatus(503)==RemoteIssue.UNAVAILABLE)
        check(AccessAid.remoteStatus(408)==RemoteIssue.UNAVAILABLE)
        check(AccessAid.remoteStatus(307)==RemoteIssue.UNCONFIRMED)
        if(sdk>=33) {
            val p=AccessAid.Platform33
            check(p.policy(true,android.security.KeyStoreException.RETRY_WHEN_CONNECTIVITY_AVAILABLE)==DeviceNext.NETWORK)
            check(p.policy(true,android.security.KeyStoreException.RETRY_WITH_EXPONENTIAL_BACKOFF)==DeviceNext.WAIT)
            check(p.policy(true,android.security.KeyStoreException.RETRY_AFTER_NEXT_REBOOT)==DeviceNext.RESTART)
            check(p.policy(true,android.security.KeyStoreException.RETRY_NEVER)==DeviceNext.ASSISTANCE)
            check(p.policy(false,android.security.KeyStoreException.RETRY_WITH_EXPONENTIAL_BACKOFF)==DeviceNext.ASSISTANCE)
            check(p.policy(true,-1)==DeviceNext.UNKNOWN)
        }
        announce("guidance typed="+(sdk>=33))
    }
    @Test fun activation() {
        val name=UUID.randomUUID().toString()
        check(AccessAid.confirmedName(name,true,name)==name)
        for(echo in listOf(null,"",name+"X",123))check(runCatching{AccessAid.confirmedName(name,true,echo)}.isFailure)
        check(runCatching{AccessAid.confirmedName(name,false,name)}.isFailure)
        check(AccessAid.canCorrectName(true,100,300099,300100))
        check(!AccessAid.canCorrectName(true,100,300100,300100))
        check(!AccessAid.canCorrectName(true,100,99,300100))
        check(!AccessAid.canCorrectName(true,100,101,300101))
        check(!AccessAid.canCorrectName(false,100,101,300100))
        announce("alias echo, rollback, expiry, uncertain completion denied")
    }
    private data class Context(val device:Int=1,val actor:Int=1,val site:Int=1,val version:Int=1,
        val signer:Int=1,val binary:Int=1,val session:Int=1,val purpose:Int=1)
    private enum class Trust { KNOWN, UNKNOWN, OUTAGE, BAD_CHAIN, REVOKED, LEGACY, DOWNGRADE }
    private val random=SecureRandom()
    private val pair=KeyPairGenerator.getInstance("EC").run { initialize(ECGenParameterSpec("secp256r1"));generateKeyPair() }
    private fun sign(data:ByteArray)=Signature.getInstance("SHA256withECDSA").run {initSign(pair.private);update(data);sign()}
    // All flags below are lab-side. No external input, no real auth, no network, no token.
    private inner class SyntheticAuthority {
        private val exact=Context()
        private val nonce=ByteArray(32).also{random.nextBytes(it)}
        private val used=java.util.concurrent.atomic.AtomicBoolean(false)
        private val live=java.util.concurrent.atomic.AtomicBoolean(false)
        private val revoked=java.util.concurrent.atomic.AtomicBoolean(false)
        var trust=Trust.KNOWN
        var allowed=true
        var identity=true
        var enabled=false
        fun revoke(){revoked.set(true);live.set(false)}
        fun proof()=sign(nonce)
        fun checkOnce(signature:ByteArray,c:Context=exact,age:Long=0):Boolean {
            if(!used.compareAndSet(false,true))return false
            if(!enabled||!allowed||!identity||c!=exact||age !in 0L until 90_000L||trust!=Trust.KNOWN||revoked.get())return false
            if(!runCatching { Signature.getInstance("SHA256withECDSA").run {
                initVerify(pair.public);update(nonce);verify(signature)
            } }.getOrDefault(false))return false
            live.set(true)
            return stillValid(c)
        }
        fun stillValid(c:Context,seconds:Long=0)=seconds in 0L until 600L && live.get()&&!revoked.get()&&enabled&&allowed&&identity&&trust==Trust.KNOWN&&c==exact
    }
    private fun active()=SyntheticAuthority().apply{enabled=true}
    @Test fun refusalMatrix() {
        val off=SyntheticAuthority()
        check(!off.checkOnce(off.proof()))
        for(reason in Trust.values().drop(1)){
            val a=active();a.trust=reason
            check(!a.checkOnce(a.proof()))
        }
        val c=Context()
        for(wrong in listOf(c.copy(device=2),c.copy(actor=2),c.copy(site=2),c.copy(version=2),c.copy(signer=2),
            c.copy(binary=2),c.copy(session=2),c.copy(purpose=2))){
            val a=active();val p=a.proof()
            check(!a.checkOnce(p,wrong)&&!a.checkOnce(p))
        }
        for(age in listOf(-1L,90000L,Long.MAX_VALUE)){
            val a=active()
            check(!a.checkOnce(a.proof(),age=age))
        }
        val a=active()
        check(!a.checkOnce(active().proof())&&!a.checkOnce(a.proof()))
        val b=active();val sig=b.proof();sig[sig.lastIndex]=(sig.last().toInt() xor 1).toByte()
        check(!b.checkOnce(sig))
        val d=active();d.allowed=false;check(!d.checkOnce(d.proof()))
        val e=active();e.identity=false;check(!e.checkOnce(e.proof()))
        val f=active();f.revoke();check(!f.checkOnce(f.proof()))
        val g=active();check(g.checkOnce(g.proof(),age=89999));g.allowed=false;check(!g.stillValid(c))
        announce("synthetic exact context, expiry, outage, alteration, replay, rights and revocation")
    }
    @Test fun concurrentProof() {
        val a=active();val sig=a.proof()
        val start=CountDownLatch(1)
        val pool=Executors.newFixedThreadPool(8)
        try{
            val results=List(8){pool.submit(Callable{start.await();a.checkOnce(sig)})}
            start.countDown()
            check(results.count{it.get(10,TimeUnit.SECONDS)}==1)
            check(!a.stillValid(Context(session=3)))
            check(!a.stillValid(Context(),600))
            check(a.stillValid(Context(),599))
            a.revoke()
            check(!a.stillValid(Context()))
            announce("synthetic concurrent=8 consumed=1 revoked=true")
        }finally{pool.shutdownNow()}
    }
    @Test fun skew() {
        val epoch=1800000000000L
        val expiry=epoch+90000
        for(wallDelta in listOf(-84000L,0L,84000L)){
            val wall=epoch+wallDelta
            if(wallDelta<0)check(expiry-wall==174000L)
            val rtt=300L
            val upper=epoch+1000+rtt
            check(expiry-upper in 1L..90000L)
            check(expiry-(upper+88700L)==0L)
        }
        announce("synthetic skew=-84/0/+84s lifetime=90s")
    }
    @Test fun platformChallenge() {
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        val alias="lab-"+UUID.randomUUID()
        check(!store.containsAlias(alias))
        val nonce=ByteArray(32).also{random.nextBytes(it)}
        var stage="init"
        var result="unknown"
        val start=SystemClock.elapsedRealtimeNanos()
        try{
            val k=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC,"AndroidKeyStore")
            k.initialize(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256).setAttestationChallenge(nonce).build())
            stage="generate"
            val key=k.generateKeyPair()
            stage="read"
            val certs=store.getCertificateChain(alias)
            check(key.private.encoded==null && certs.first().publicKey.encoded.contentEquals(key.public.encoded))
            result="localOnly_chain"+certs.size
        }catch(e:GeneralSecurityException){result="unavailable_"+AccessAid.next(e).name}
         catch(e:ProviderException){result="unavailable_"+AccessAid.next(e).name}
        finally{
            if(store.containsAlias(alias))store.deleteEntry(alias)
            check(!store.containsAlias(alias))
        }
        val ms=(SystemClock.elapsedRealtimeNanos()-start)/1000000
        announce("platform stage=$stage result=$result elapsedMs=$ms cleared=true trusted=false")
    }
}
