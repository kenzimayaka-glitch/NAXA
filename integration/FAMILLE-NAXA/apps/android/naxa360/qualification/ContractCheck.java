package cm.naxa.naxa360;
import java.util.Map;
public class ContractCheck {
    private static final CockpitReadState.Type SCORE = CockpitReadState.Type.SCORE;
    public static void main(String[] args) {
        ReadPortChecks.run();
        verify(CockpitReadState.notConfigured(), CockpitReadState.Status.NOT_CONFIGURED, null);
        verify(CockpitReadState.project(SCORE,403,Map.of("status","PREVIEW")), CockpitReadState.Status.ACCESS_DENIED, null);
        verify(CockpitReadState.project(SCORE,200,Map.of("status","CONFIGURATION_REQUIRED")), CockpitReadState.Status.CONFIGURATION_REQUIRED, null);
        verify(CockpitReadState.project(SCORE,200,Map.of("status","DATA_UNAVAILABLE")), CockpitReadState.Status.DATA_UNAVAILABLE, null);
        verify(CockpitReadState.project(SCORE,503,Map.of("status","DATA_UNAVAILABLE")), CockpitReadState.Status.SERVICE_UNAVAILABLE, null);
        verify(CockpitReadState.project(SCORE,200,preview("0")), CockpitReadState.Status.VALIDATED_PREVIEW, "0,00 %");
        verify(CockpitReadState.project(SCORE,200,preview("12345")), CockpitReadState.Status.VALIDATED_PREVIEW, "123,45 %");
        verify(CockpitReadState.project(SCORE,200,preview("-1")), CockpitReadState.Status.SERVICE_UNAVAILABLE, null);
        verify(CockpitReadState.project(SCORE,200,Map.of("status","PREVIEW","policyId","policy-1","policyVersion","1","calculation",Map.of("status","OK","scoreBps","10"))), CockpitReadState.Status.SERVICE_UNAVAILABLE, null);
        System.out.println("NAXA360_NATIVE_CONTRACT PASS 9/9");
    }
    private static Map<?,?> preview(String score) { return Map.of("status","PREVIEW","policyId","policy-1","policyVersion",1,"calculation",Map.of("status","OK","scoreBps",score)); }
    private static void verify(CockpitReadState state, CockpitReadState.Status status, String value) {
        if (state.status!=status || !java.util.Objects.equals(state.value,value)) throw new AssertionError(state.status);
    }
}
