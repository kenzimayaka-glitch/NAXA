package cm.naxa.mynaxa;
public class ContractCheck {
    public static void main(String[] args) {
        ReadPortChecks.run();
        verify(null, "A", "A", 20, StaffReadState.View.ACCESS_DENIED);
        verify(StaffReadState.Verdict.NO_TRANSPORT, "A", "A", 20, StaffReadState.View.ACCESS_NOT_CONFIGURED);
        verify(StaffReadState.Verdict.UNAVAILABLE, "A", "A", 20, StaffReadState.View.SERVICE_UNAVAILABLE);
        verify(StaffReadState.Verdict.VERIFIED, "A", "B", 20, StaffReadState.View.ACCESS_DENIED);
        verify(StaffReadState.Verdict.VERIFIED, " ", " ", 20, StaffReadState.View.ACCESS_DENIED);
        verify(StaffReadState.Verdict.VERIFIED, "A", "A", 10, StaffReadState.View.SIGN_IN_REQUIRED);
        verify(StaffReadState.Verdict.VERIFIED, "A", "A", 20, StaffReadState.View.VERIFIED_SCOPE);
        System.out.println("MY_NAXA_NATIVE_CONTRACT PASS 7/7");
    }
    private static void verify(StaffReadState.Verdict v, String requested, String remote, long expiry, StaffReadState.View expected) {
        StaffReadState s=StaffReadState.project(v, requested, remote, 10, expiry);
        if (s.view!=expected || (expected==StaffReadState.View.VERIFIED_SCOPE ? !remote.equals(s.scope) : s.scope!=null)) throw new AssertionError(s.view);
    }
}
