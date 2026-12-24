package cm.naxa.rh

/** Main-thread state for an authorized directory reader. Rows are never persisted. */
internal class DirectoryReadLifecycle {
    private var scope: DirectoryScope? = null
    private var generation = 0L
    private var sequence = 0L
    private var mayRead = false
    private var active: DirectoryRequest? = null
    var state: DirectoryState = DirectoryState.NotConnected
        private set

    fun replaceSession(newScope: DirectoryScope?, directoryGranted: Boolean) {
        generation += 1
        sequence = 0
        active = null
        scope = newScope
        mayRead = newScope != null && directoryGranted
        state = when {
            newScope == null -> DirectoryState.NotConnected
            !mayRead -> DirectoryState.Denied
            else -> DirectoryState.Loading
        }
    }

    fun startRead(): DirectoryRequest? {
        val current = scope ?: return null
        if (!mayRead) return null
        return DirectoryRequest(current, generation, ++sequence).also {
            active = it
            state = DirectoryState.Loading
        }
    }

    fun acceptResponse(request: DirectoryRequest, response: DirectoryResponse) {
        val current = active ?: return
        if (current != request || !mayRead) return
        active = null
        state = projectDirectory(current, request, response)
        if (state == DirectoryState.Denied) mayRead = false
    }
}
