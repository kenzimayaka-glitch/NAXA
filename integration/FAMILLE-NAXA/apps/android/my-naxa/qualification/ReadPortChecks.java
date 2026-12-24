package cm.naxa.mynaxa;

import java.util.concurrent.atomic.AtomicInteger;

public class ReadPortChecks {
    public static void run() {
        AtomicInteger calls = new AtomicInteger();
        StaffWorkspaceRead.Port granted = () -> {
            calls.incrementAndGet();
            return new StaffWorkspaceRead.Reply(StaffReadState.Verdict.VERIFIED, "workspace:A", 500);
        };
        check(StaffWorkspaceRead.load(null, "workspace:A", () -> 100).view, StaffReadState.View.ACCESS_NOT_CONFIGURED);
        check(StaffWorkspaceRead.load(granted, "", () -> 100).view, StaffReadState.View.ACCESS_DENIED);
        if (calls.get()!=0) throw new AssertionError("invalid context called port");
        check(StaffWorkspaceRead.load(granted, "workspace:B", () -> 100).view, StaffReadState.View.ACCESS_DENIED);
        check(StaffWorkspaceRead.load(granted, "workspace:A", () -> 100).view, StaffReadState.View.VERIFIED_SCOPE);
        AtomicInteger times = new AtomicInteger();
        check(StaffWorkspaceRead.load(granted, "workspace:A", () -> times.getAndIncrement()==0 ? 100 : 500).view,
            StaffReadState.View.SIGN_IN_REQUIRED);
        check(StaffWorkspaceRead.load(() -> new StaffWorkspaceRead.Reply(StaffReadState.Verdict.VERIFIED, "workspace:A", 600_000), "workspace:A", () -> 100).view,
            StaffReadState.View.ACCESS_DENIED);
        check(StaffWorkspaceRead.load(() -> { throw new java.io.IOException("not available"); }, "workspace:A", () -> 100).view,
            StaffReadState.View.SERVICE_UNAVAILABLE);
        check(StaffWorkspaceRead.load(() -> null, "workspace:A", () -> 100).view, StaffReadState.View.SERVICE_UNAVAILABLE);
        if (calls.get()!=3) throw new AssertionError("wrong port call count");
        StaffScopeReadCoordinator manager = new StaffScopeReadCoordinator();
        StaffScopeReadCoordinator.Ticket old = manager.begin("workspace:A");
        check(manager.getState().view, StaffReadState.View.CHECKING);
        StaffScopeReadCoordinator.Ticket current = manager.begin("workspace:B");
        StaffReadState oldResult = StaffWorkspaceRead.load(granted, "workspace:A", () -> 100);
        if (manager.complete(old, oldResult)) throw new AssertionError("superseded result accepted");
        check(manager.getState().view, StaffReadState.View.CHECKING);
        if (!manager.complete(current, oldResult)) throw new AssertionError("current ticket not consumed");
        check(manager.getState().view, StaffReadState.View.ACCESS_DENIED);
        StaffScopeReadCoordinator.Ticket inFlight = manager.begin("workspace:A");
        manager.revoke();
        if (manager.complete(inFlight, oldResult)) throw new AssertionError("revoked result accepted");
        check(manager.getState().view, StaffReadState.View.SIGN_IN_REQUIRED);
        System.out.println("MY_NAXA_SCOPE_READ_LIFECYCLE PASS");
        System.out.println("MY_NAXA_PASSIVE_PORT PASS 8/8");
    }
    private static void check(StaffReadState.View actual, StaffReadState.View expected) {
        if (actual != expected) throw new AssertionError(actual);
    }
}
