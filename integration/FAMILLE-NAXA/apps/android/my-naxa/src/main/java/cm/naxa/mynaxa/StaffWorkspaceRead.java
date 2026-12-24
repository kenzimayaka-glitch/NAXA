package cm.naxa.mynaxa;

import java.util.function.LongSupplier;

/** Passive adapter. The injected port must perform fresh server authorization; it is not an IAM implementation. */
public final class StaffWorkspaceRead {
    private static final long SESSION_MS = 9 * 60 * 1000L;
    private StaffWorkspaceRead() {}

    @FunctionalInterface public interface Port {
        Reply revalidateStaffWorkspace() throws Exception;
    }

    public static final class Reply {
        public final StaffReadState.Verdict verdict;
        public final String grantedScope;
        public final long expiresMillis;

        public Reply(StaffReadState.Verdict verdict, String grantedScope, long expiresMillis) {
            this.verdict = verdict;
            this.grantedScope = grantedScope;
            this.expiresMillis = expiresMillis;
        }
    }

    /** Call off the UI thread when a qualified transport exists; never persists credentials or results. */
    public static StaffReadState load(Port port, String requestedScope, LongSupplier clock) {
        if (port == null) return StaffReadState.project(StaffReadState.Verdict.NO_TRANSPORT, null, null, 0, 0);
        if (requestedScope == null || requestedScope.codePoints().allMatch(Character::isWhitespace) || clock == null)
            return StaffReadState.project(StaffReadState.Verdict.DENIED, null, null, 0, 0);
        try {
            final long before = clock.getAsLong();
            final Reply reply = port.revalidateStaffWorkspace();
            final long after = clock.getAsLong();
            if (reply == null || before < 0 || after < before)
                return StaffReadState.project(StaffReadState.Verdict.UNAVAILABLE, null, null, 0, 0);
            if (reply.verdict == StaffReadState.Verdict.VERIFIED
                && reply.expiresMillis > after && reply.expiresMillis - after > SESSION_MS)
                return StaffReadState.project(StaffReadState.Verdict.DENIED, null, null, 0, 0);
            return StaffReadState.project(reply.verdict, requestedScope, reply.grantedScope, after, reply.expiresMillis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return StaffReadState.project(StaffReadState.Verdict.UNAVAILABLE, null, null, 0, 0);
        } catch (Exception ex) {
            return StaffReadState.project(StaffReadState.Verdict.UNAVAILABLE, null, null, 0, 0);
        }
    }
}
