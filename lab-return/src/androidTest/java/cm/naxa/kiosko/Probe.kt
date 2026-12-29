package cm.naxa.kiosko

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import android.util.Log
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

// Synthetic activity. No credentials, production packages, data or network.
// A boolean simulates whether the external test authority can rotate a lease.
class Probe : ComponentActivity() {
    private val gate by viewModels<ForegroundSession<Any>>()
    private val prefs by lazy { getSharedPreferences("simulation",MODE_PRIVATE) }
    private var formCount=0
    override fun onPause(){ gate.pause();check(!gate.visible);Log.i("SessionLab","MASKED");super.onPause() }
    override fun onResume(){ super.onResume();gate.resume() }
    override fun onNewIntent(intent:android.content.Intent){
        super.onNewIntent(intent)
        if(intent.getBooleanExtra("turn",false))
            requestedOrientation=if(resources.configuration.orientation==1) 0 else 1
    }
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val cmd=intent.getStringExtra("case")
        if (saved==null && cmd=="new") {
            check(prefs.edit().putBoolean("grant",intent.getBooleanExtra("opt",false)).commit())
            gate.install(Any(),gate.epoch){}
        }
        if (gate.current==null && prefs.getBoolean("grant",false)) {
            gate.install(Any(),gate.epoch){}
            Log.i("SessionLab","ROTATE_FIXTURE")
        }
        setContent {
            val access=gate.current
            val epoch=gate.epoch
            LaunchedEffect(access,epoch){
                if(access!=null)gate.watch(access,epoch,{60_000L},{delay(120)},{false},{error("unexpected")})
            }
            if(gate.foreground) {
                if(access==null) { Text("Login"); LaunchedEffect(Unit){formCount++;Log.i("SessionLab","FORM")} }
                else if(gate.visible){
                    Text("Settings")
                    LaunchedEffect(epoch){
                        check(formCount==0)
                        check(window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                        Log.i("SessionLab","READY "+System.identityHashCode(access)+" "+resources.configuration.orientation)
                    }
                } else Text("Checking")
            }
        }
    }
}

class PolicyTest {
    private val g=ForegroundSession<Any>()
    private val lease=Any()
    private fun returnToApp(){
        g.resume();g.install(lease,g.epoch){}
        assertTrue(g.visible)
        g.pause();assertFalse(g.visible)
        g.resume();assertFalse(g.visible)
    }
    @Test fun validReturn()=runBlocking {
        returnToApp()
        val job=launch {g.watch(lease,g.epoch,{10_000L},{},{false},{fail()})}
        yield();assertTrue(g.visible);job.cancelAndJoin()
    }
    @Test fun logoutRejectsLateCheck()=runBlocking {
        returnToApp()
        g.watch(lease,g.epoch,{1000L},{g.detach()},{false},{fail()})
        assertFalse(g.visible);assertNull(g.current)
    }
    @Test fun timeoutCanRetryWithoutLosingLease()=runBlocking {
        returnToApp()
        g.watch(lease,g.epoch,{1000L},{throw java.io.IOException()},{true},{fail()})
        assertTrue(g.interrupted);assertFalse(g.visible);assertSame(lease,g.current)
        g.retry();assertFalse(g.visible);assertFalse(g.interrupted)
    }
    @Test fun denyRevoked()=runBlocking {
        returnToApp()
        g.watch(lease,g.epoch,{1000L},{error("revoked")},{false},{assertNotNull(it);g.detach()})
        assertNull(g.current);assertFalse(g.visible)
    }
    @Test fun expiredMustRenew()=runBlocking {
        returnToApp()
        g.watch(lease,g.epoch,{0L},{fail()},{false},{assertNull(it);g.detach()})
        assertFalse(g.visible);assertNull(g.current)
    }
    @Test fun staleActorAndPause() {
        returnToApp()
        val previous=g.epoch
        g.pause();g.resume();g.confirm(lease,previous);assertFalse(g.visible)
        g.detach();g.install(Any(),previous){};g.confirm(lease,g.epoch);assertFalse(g.visible)
    }
}
