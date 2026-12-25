package cm.naxa.rh

import org.junit.Assert.assertEquals
import org.junit.Test

class DirectoryStateTest {
    private val scope = DirectoryScope("org", "member", "site")
    private val request = DirectoryRequest(scope, sessionGeneration = 1, requestId = 1)
    private val entry = DirectoryEntry("id", "Synthetic")
    private val page = DirectoryResponse.Page(DirectoryPage(scope, listOf(entry)))

    @Test fun malformedPagesNeverExposePartialRows() {
        for (invalid in listOf(entry.copy(id = " "), entry.copy(displayName = " "), entry.copy(id = " id "))) {
            val response = DirectoryResponse.Page(DirectoryPage(scope, listOf(entry, invalid)))
            assertEquals(DirectoryState.Unavailable, projectDirectory(request, request, response))
        }
    }

    @Test fun missingSiteCannotValidateEvenMatchingReply() {
        val incomplete = request.copy(scope = scope.copy(site = " "))
        val response = DirectoryResponse.Page(DirectoryPage(incomplete.scope, listOf(entry)))
        assertEquals(DirectoryState.Unavailable, projectDirectory(incomplete, incomplete, response))
    }

    @Test fun noSessionCannotRenderFormerDirectory() =
        assertEquals(DirectoryState.NotConnected, projectDirectory(null, request, page))

    @Test fun siteAndActorSwitchDiscardLateData() {
        for (newScope in listOf(scope.copy(site = "other"), scope.copy(member = "other"), scope.copy(organization = "other"))) {
            assertEquals(DirectoryState.Loading, projectDirectory(request.copy(scope = newScope), request, page))
            assertEquals(DirectoryState.Loading, projectDirectory(request.copy(scope = newScope), request, DirectoryResponse.Denied))
        }
    }

    @Test fun renewedSessionAndNewRequestDiscardOldSuccessAndRefusal() {
        for (newRequest in listOf(request.copy(sessionGeneration = 2), request.copy(requestId = 2))) {
            assertEquals(DirectoryState.Loading, projectDirectory(newRequest, request, page))
            assertEquals(DirectoryState.Loading, projectDirectory(newRequest, request, DirectoryResponse.Denied))
        }
    }

    @Test fun mismatchedResponseCannotRender() =
        assertEquals(DirectoryState.Unavailable, projectDirectory(request, request,
            DirectoryResponse.Page(DirectoryPage(scope.copy(site = "other"), listOf(entry)))))

    @Test fun authorizedSameScopeDisplaysOnlyReturnedRows() =
        assertEquals(DirectoryState.Ready(listOf(entry)), projectDirectory(request, request, page))

    @Test fun legitimateEmptyAndDeniedAndUnavailableStayDistinct() {
        assertEquals(DirectoryState.Empty, projectDirectory(request, request, DirectoryResponse.Page(DirectoryPage(scope, emptyList()))))
        assertEquals(DirectoryState.Denied, projectDirectory(request, request, DirectoryResponse.Denied))
        assertEquals(DirectoryState.Unavailable, projectDirectory(request, request, DirectoryResponse.Unavailable))
        assertEquals(DirectoryState.Loading, projectDirectory(request, request, null))
    }
}
