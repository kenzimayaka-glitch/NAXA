package cm.naxa.mynaxa;

import java.util.Objects;

/** UI projection of the latest authoritative verdict, never an authorization boundary. */
public final class StaffReadState {
    public enum Verdict { NO_TRANSPORT, NO_SESSION, DENIED, UNAVAILABLE, VERIFIED }
    public enum View { CHECKING, ACCESS_NOT_CONFIGURED, SIGN_IN_REQUIRED, ACCESS_DENIED, SERVICE_UNAVAILABLE, VERIFIED_SCOPE }
    public final View view;
    public final String scope;

    private StaffReadState(View view, String scope) {
        this.view = view;
        this.scope = scope;
    }

    static StaffReadState checking() { return new StaffReadState(View.CHECKING, null); }

    public static StaffReadState project(Verdict verdict, String requestedScope, String verifiedScope,
                                         long nowMillis, long expiresMillis) {
        if (verdict == null) return new StaffReadState(View.ACCESS_DENIED, null);
        return switch (verdict) {
            case NO_TRANSPORT -> new StaffReadState(View.ACCESS_NOT_CONFIGURED, null);
            case NO_SESSION -> new StaffReadState(View.SIGN_IN_REQUIRED, null);
            case DENIED -> new StaffReadState(View.ACCESS_DENIED, null);
            case UNAVAILABLE -> new StaffReadState(View.SERVICE_UNAVAILABLE, null);
            case VERIFIED -> {
                if (expiresMillis <= nowMillis) yield new StaffReadState(View.SIGN_IN_REQUIRED, null);
                if (requestedScope == null || requestedScope.codePoints().allMatch(Character::isWhitespace)
                    || !Objects.equals(requestedScope, verifiedScope))
                    yield new StaffReadState(View.ACCESS_DENIED, null);
                yield new StaffReadState(View.VERIFIED_SCOPE, verifiedScope);
            }
        };
    }
}
