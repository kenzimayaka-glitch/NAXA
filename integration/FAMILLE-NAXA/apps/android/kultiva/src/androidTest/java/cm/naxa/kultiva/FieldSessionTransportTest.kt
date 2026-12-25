package cm.naxa.kultiva

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FieldSessionTransportTest {
    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FieldApplication
    private fun id(n:Int)="80000000-0000-4000-8000-"+n.toString().padStart(12,'0')
    private val scope=FinanceScope(id(1),id(2))
    private fun connect(actor:String=id(3),token:String="android-isolated-fixture"):FieldApplication.Account {
        app.connect(scope,actor,System.currentTimeMillis()+60000,"http://127.0.0.1:17863") {token}
        return requireNotNull(app.account.value)
    }
    @After fun close(){app.disconnect()}
    @Test fun fieldWorkspaceUsesCurrentActorAndCannotReuseOldSession()=runBlocking {
        val first=connect()
        val view=first.reload()
        assertEquals(id(3),view.identity.actorId)
        assertEquals(1,view.view.herds.size)
        val other=connect(id(4))
        assertTrue(runCatching{first.reload()}.isFailure)
        assertTrue(runCatching{other.reload()}.isFailure)
        Unit
    }
    @Test fun fieldRefusesRevocationAndCrossSiteRows()=runBlocking {
        for (token in listOf("invalid","denied-role","mixed-sites","revoked-after-read")) {
            val account=connect(token=token)
            assertTrue(runCatching{account.reload()}.isFailure)
        }
        Unit
    }
}