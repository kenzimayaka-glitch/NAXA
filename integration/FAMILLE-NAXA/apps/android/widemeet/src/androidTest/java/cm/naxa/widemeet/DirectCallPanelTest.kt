package cm.naxa.widemeet

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DirectCallPanelTest {
    private val me="11111111-1111-4111-8111-111111111111"
    private val peer="22222222-2222-4222-8222-222222222222"
    private val id="33333333-3333-4333-8333-333333333333"
    private fun sample(direction:String,state:String)=JSONObject()
        .put("id",id).put("peer_id",peer).put("kind","audio").put("direction",direction)
        .put("state",state).put("created_at","2026-12-25T11:00:00Z").put("deadline","2026-12-25T11:01:00Z")

    @Test fun requestAndReadBackMatchAnAuthenticatedPeer()=runBlocking{
        val actions=mutableListOf<String>()
        val receipt=changeSignal(me,DirectSignal(id,peer,"audio",false,"new",""),"request"){action,data->
            actions.add(action)
            assertEquals(id,data.getString("call_id"))
            if(action=="center-call-request"){
                assertEquals(peer,data.getString("peer_id"))
                assertEquals("audio",data.getString("kind"))
                throw java.io.IOException("lost write response")
            }
            assertEquals(1,data.length())
            sample("outgoing","requested")
        }
        assertEquals(listOf("center-call-request","center-call-read"),actions)
        assertEquals(listOf("cancel"),receipt.controls)
    }

    @Test fun terminalAndForeignRequestsCannotBeActedOn()=runBlocking{
        for(state in listOf("cancelled","expired","ended","declined")){
            val signal=directSignal(sample("outgoing",state),me)
            assertTrue(signal.controls.isEmpty())
            var madeRequest=false
            val failure=runCatching { changeSignal(me,signal,"accept"){_,_->madeRequest=true;JSONObject()} }
            assertTrue(failure.isFailure)
            assertFalse(madeRequest)
        }
        assertTrue(runCatching { directSignal(sample("incoming","requested").put("peer_id",me),me) }.isFailure)
        assertTrue(runCatching { directSignal(sample("incoming","requested").put("kind","screen"),me) }.isFailure)
    }

    @Test fun acceptedInviteIsOnlyASignalAndMismatchesAreRejected()=runBlocking{
        val invitation=directSignal(sample("incoming","requested"),me)
        assertEquals(listOf("accept","decline"),invitation.controls)
        val receipt=changeSignal(me,invitation,"accept"){_,_->sample("incoming","accepted")}
        assertEquals(listOf("end"),receipt.controls)
        assertTrue(runCatching { changeSignal(me,invitation,"accept"){_,_->sample("incoming","requested")} }.isFailure)
        assertTrue(runCatching { changeSignal(me,invitation,"accept"){_,_->sample("outgoing","accepted")} }.isFailure)
        assertTrue(runCatching { changeSignal(me,invitation,"accept"){_,_->sample("incoming","accepted").put("kind","video")} }.isFailure)
        assertTrue(runCatching { changeSignal(me,invitation,"accept"){_,_->sample("incoming","accepted").put("id",peer)} }.isFailure)
    }
}
