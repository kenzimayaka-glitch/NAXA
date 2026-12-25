package cm.naxa.widemeet

import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.widemeet.auth.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LockedSessionPolicyTest {
    @Test fun onlyPreConnectionFailuresCanRetainEncryptedUnlock() {
        assertTrue(canRetryLockedSession(java.net.UnknownHostException()))
        assertTrue(canRetryLockedSession(java.net.NoRouteToHostException()))
        assertTrue(canRetryLockedSession(java.net.ConnectException()))
        assertFalse(canRetryLockedSession(java.net.SocketTimeoutException()))
        assertFalse(canRetryLockedSession(java.io.EOFException()))
        assertFalse(canRetryLockedSession(AuthRequestRejected(403)))
        assertFalse(canRetryLockedSession(IllegalArgumentException("invalid lease")))
    }

    @Test fun privateWorkspaceStillRequiresCurrentValidLease() {
        val id = "22222222-2222-4222-8222-222222222222"
        val session = Session("WIDEMEET","a".repeat(32),
            "11111111-1111-4111-8111-111111111111","33333333-3333-4333-8333-333333333333",
            70000L,10000L,10000L,250L,false,id,listOf(Workspace(id,"enterprise","Demo","staff",true)))
        assertEquals(id,activeWorkspace(session,12000L,2250L)?.id)
        assertNull(activeWorkspace(session,70000L,60250L))
        assertNull(activeWorkspace(session,12000L,100L))
        assertNull(activeWorkspace(session.copy(requirePasswordChange = true),12000L,2250L))
        assertNull(activeWorkspace(session.copy(activeWorkspaceId = session.deviceId),12000L,2250L))
    }
}
