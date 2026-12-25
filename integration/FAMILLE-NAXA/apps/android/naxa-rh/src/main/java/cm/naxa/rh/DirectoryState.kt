package cm.naxa.rh

/** The server remains the authority. This client projection never grants permissions. */
internal data class DirectoryScope(val organization: String, val member: String, val site: String)
// Correlation values belong to the active client session, never to business records.
internal data class DirectoryRequest(val scope: DirectoryScope, val sessionGeneration: Long, val requestId: Long)
internal data class DirectoryEntry(val id: String, val displayName: String)
internal data class DirectoryPage(val scope: DirectoryScope, val entries: List<DirectoryEntry>)

internal sealed interface DirectoryState {
    data object NotConnected : DirectoryState
    data object Denied : DirectoryState
    data object Loading : DirectoryState
    data object Unavailable : DirectoryState
    data object Empty : DirectoryState
    data class Ready(val entries: List<DirectoryEntry>) : DirectoryState
}

internal sealed interface DirectoryResponse {
    data object Denied : DirectoryResponse
    data object Unavailable : DirectoryResponse
    data class Page(val page: DirectoryPage) : DirectoryResponse
}

internal fun projectDirectory(
    active: DirectoryRequest?,
    answered: DirectoryRequest?,
    response: DirectoryResponse?
): DirectoryState {
    if (active == null) return DirectoryState.NotConnected
    // Responses and errors from a previous session/site are discarded, never reinterpreted.
    if (active != answered) return DirectoryState.Loading
    return when (response) {
        null -> DirectoryState.Loading
        DirectoryResponse.Denied -> DirectoryState.Denied
        DirectoryResponse.Unavailable -> DirectoryState.Unavailable
        is DirectoryResponse.Page -> {
            val p = response.page
            val rows = p.entries.toList()
            if (p.scope != active.scope || p.scope.organization.isBlank() ||
                p.scope.member.isBlank() || p.scope.site.isBlank() ||
                rows.any { it.id.isBlank() || it.displayName.isBlank() } ||
                rows.distinctBy { it.id.trim() }.size != rows.size
            ) DirectoryState.Unavailable
            else if (rows.isEmpty()) DirectoryState.Empty
            else DirectoryState.Ready(rows)
        }
    }
}
