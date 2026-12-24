package cm.naxa.mynaxa;

/** Presentation lifecycle, not a server authority. A superseded read may not republish data. */
public final class StaffScopeReadCoordinator {
    public static final class Ticket {
        private final String scope;
        private Ticket(String scope) { this.scope = scope; }
    }

    private Ticket pending;
    private StaffReadState state = StaffReadState.project(StaffReadState.Verdict.NO_SESSION, null, null, 0, 0);

    public synchronized Ticket begin(String scope) {
        if (scope == null || scope.codePoints().allMatch(Character::isWhitespace)) {
            revoke();
            return null;
        }
        pending = new Ticket(scope);
        state = StaffReadState.checking();
        return pending;
    }

    public synchronized boolean complete(Ticket ticket, StaffReadState result) {
        if (ticket == null || ticket != pending) return false;
        pending = null;
        if (result == null || result.view == StaffReadState.View.CHECKING
            || (result.view == StaffReadState.View.VERIFIED_SCOPE && !ticket.scope.equals(result.scope))) {
            state = StaffReadState.project(StaffReadState.Verdict.DENIED, null, null, 0, 0);
        } else {
            state = result;
        }
        return true;
    }

    public synchronized void revoke() {
        pending = null;
        state = StaffReadState.project(StaffReadState.Verdict.NO_SESSION, null, null, 0, 0);
    }

    public synchronized StaffReadState getState() { return state; }
}
