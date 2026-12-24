package cm.naxa.rh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DirectoryReadLifecycleTest {
    private val scope = DirectoryScope("org", "actor", "site")
    private val row = DirectoryEntry("synthetic", "Fixture")
    private fun page(request: DirectoryRequest) =
        DirectoryResponse.Page(DirectoryPage(request.scope, listOf(row)))

    @Test fun noGrantDoesNotCreateARequest() {
        val holder = DirectoryReadLifecycle()
        assertNull(holder.startRead())
        holder.replaceSession(scope, directoryGranted = false)
        assertEquals(DirectoryState.Denied, holder.state)
        assertNull(holder.startRead())
    }

    @Test fun refreshRemovesRowsAndIgnoresOutOfOrderAndDuplicateReplies() {
        val holder = DirectoryReadLifecycle()
        holder.replaceSession(scope, directoryGranted = true)
        val first = requireNotNull(holder.startRead())
        holder.acceptResponse(first, page(first))
        assertEquals(DirectoryState.Ready(listOf(row)), holder.state)
        val old = requireNotNull(holder.startRead())
        val latest = requireNotNull(holder.startRead())
        assertEquals(DirectoryState.Loading, holder.state)
        holder.acceptResponse(old, page(old))
        assertEquals(DirectoryState.Loading, holder.state)
        holder.acceptResponse(latest, DirectoryResponse.Unavailable)
        holder.acceptResponse(latest, page(latest))
        assertEquals(DirectoryState.Unavailable, holder.state)
    }

    @Test fun logoutAndSameActorReloginDoNotAcceptPreviousGeneration() {
        val holder = DirectoryReadLifecycle()
        holder.replaceSession(scope, directoryGranted = true)
        val beforeLogout = requireNotNull(holder.startRead())
        holder.replaceSession(null, directoryGranted = false)
        holder.acceptResponse(beforeLogout, page(beforeLogout))
        assertEquals(DirectoryState.NotConnected, holder.state)
        holder.replaceSession(scope, directoryGranted = true)
        val afterLogin = requireNotNull(holder.startRead())
        holder.acceptResponse(beforeLogout, page(beforeLogout))
        assertEquals(DirectoryState.Loading, holder.state)
        holder.acceptResponse(afterLogin, page(afterLogin))
        assertEquals(DirectoryState.Ready(listOf(row)), holder.state)
    }

    @Test fun denialRemovesReadPermissionUntilSessionIsRequalified() {
        val holder = DirectoryReadLifecycle()
        holder.replaceSession(scope, directoryGranted = true)
        val request = requireNotNull(holder.startRead())
        holder.acceptResponse(request, DirectoryResponse.Denied)
        holder.acceptResponse(request, page(request))
        assertEquals(DirectoryState.Denied, holder.state)
        assertNull(holder.startRead())
    }

    @Test fun unavailableReadCanRecoverWithoutReusingTheFailedRequest() {
        val holder = DirectoryReadLifecycle()
        holder.replaceSession(scope, directoryGranted = true)
        val failed = requireNotNull(holder.startRead())
        holder.acceptResponse(failed, DirectoryResponse.Unavailable)
        assertEquals(DirectoryState.Unavailable, holder.state)

        val retried = requireNotNull(holder.startRead())
        org.junit.Assert.assertNotEquals(failed, retried)
        holder.acceptResponse(failed, DirectoryResponse.Denied)
        assertEquals(DirectoryState.Loading, holder.state)
        holder.acceptResponse(retried, page(retried))
        assertEquals(DirectoryState.Ready(listOf(row)), holder.state)
    }

    @Test fun siteMoveDiscardsRowsAndRecoversOnlyFromTheNewSite() {
        val holder = DirectoryReadLifecycle()
        holder.replaceSession(scope, directoryGranted = true)
        val original = requireNotNull(holder.startRead())
        holder.acceptResponse(original, page(original))
        assertEquals(DirectoryState.Ready(listOf(row)), holder.state)

        val pendingOriginal = requireNotNull(holder.startRead())
        val otherSite = scope.copy(site = "other-site")
        holder.replaceSession(otherSite, directoryGranted = true)
        val pendingOther = requireNotNull(holder.startRead())
        holder.acceptResponse(pendingOriginal, page(pendingOriginal))
        assertEquals(DirectoryState.Loading, holder.state)
        holder.acceptResponse(pendingOther, page(original))
        assertEquals(DirectoryState.Unavailable, holder.state)

        val otherRow = DirectoryEntry("other-synthetic", "Other fixture")
        val retry = requireNotNull(holder.startRead())
        holder.acceptResponse(retry, DirectoryResponse.Page(DirectoryPage(otherSite, listOf(otherRow))))
        assertEquals(DirectoryState.Ready(listOf(otherRow)), holder.state)
    }

    @Test fun replacementActorWithoutGrantCannotReuseEvenASameSiteResponse() {
        val holder = DirectoryReadLifecycle()
        holder.replaceSession(scope, directoryGranted = true)
        val outgoing = requireNotNull(holder.startRead())
        val nextActor = scope.copy(member = "other-member")
        holder.replaceSession(nextActor, directoryGranted = false)
        holder.acceptResponse(outgoing, page(outgoing))
        assertEquals(DirectoryState.Denied, holder.state)
        assertNull(holder.startRead())

        holder.replaceSession(nextActor, directoryGranted = true)
        val incoming = requireNotNull(holder.startRead())
        holder.acceptResponse(incoming, page(outgoing))
        assertEquals(DirectoryState.Unavailable, holder.state)
        val retry = requireNotNull(holder.startRead())
        val other = DirectoryEntry("other-fixture", "Other authorized member")
        holder.acceptResponse(retry, DirectoryResponse.Page(DirectoryPage(nextActor, listOf(other))))
        assertEquals(DirectoryState.Ready(listOf(other)), holder.state)
    }
}
