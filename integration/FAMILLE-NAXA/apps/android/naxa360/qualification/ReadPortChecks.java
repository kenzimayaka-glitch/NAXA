package cm.naxa.naxa360;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class ReadPortChecks {
    public static void run() {
        AtomicInteger calls = new AtomicInteger();
        Map<String, String> scope = new HashMap<>();
        scope.put("unitId", "unit-1");
        CockpitPreviewRead.Request ask = request("tenant-a",scope,"2026-12-21T08:00:00.000Z");
        scope.put("unitId", "unit-2");
        Map<?, ?> body = Map.of("status","PREVIEW","policyId","policy-1","policyVersion",1,
            "calculation",Map.of("status","OK","scoreBps","17"));
        CockpitPreviewRead.Port correct = r -> {
            calls.incrementAndGet();
            if (!"unit-1".equals(r.scope.get("unitId"))) throw new AssertionError("config mutated");
            return new CockpitPreviewRead.Reply(r, 200, body);
        };
        check(CockpitPreviewRead.load(null,"tenant-a",ask), CockpitReadState.Status.NOT_CONFIGURED, null);
        check(CockpitPreviewRead.load(correct,"tenant-b",ask), CockpitReadState.Status.ACCESS_DENIED, null);
        check(CockpitPreviewRead.load(correct,"tenant-a",request("tenant-a",Map.of("extra","A"),"2026-12-21T08:00:00.000Z")), CockpitReadState.Status.ACCESS_DENIED, null);
        check(CockpitPreviewRead.load(correct,"tenant-a",request("tenant-a",Map.of(),"2026-12-21T08:00:00Z")), CockpitReadState.Status.ACCESS_DENIED, null);
        if (calls.get()!=0) throw new AssertionError("invalid request called port");
        check(CockpitPreviewRead.load(correct,"tenant-a",ask), CockpitReadState.Status.VALIDATED_PREVIEW, "0,17 %");
        check(CockpitPreviewRead.load(r -> new CockpitPreviewRead.Reply(request("tenant-a",Map.of("unitId","other"),r.asOf),200,body),"tenant-a",ask), CockpitReadState.Status.SERVICE_UNAVAILABLE, null);
        check(CockpitPreviewRead.load(r -> new CockpitPreviewRead.Reply(r,403,body),"tenant-a",ask), CockpitReadState.Status.ACCESS_DENIED, null);
        check(CockpitPreviewRead.load(r -> { throw new java.io.IOException("offline"); },"tenant-a",ask), CockpitReadState.Status.SERVICE_UNAVAILABLE, null);
        if (calls.get()!=1) throw new AssertionError("wrong port call count");
        System.out.println("NAXA360_PASSIVE_PORT PASS 8/8");
    }
    private static CockpitPreviewRead.Request request(String tenant,Map<String,String> scope,String asOf) {
        return new CockpitPreviewRead.Request(tenant,CockpitReadState.Type.SCORE,"subject-a",scope,asOf);
    }
    private static void check(CockpitReadState actual,CockpitReadState.Status status,String value) {
        if (actual.status!=status || !java.util.Objects.equals(actual.value,value)) throw new AssertionError(actual.status);
    }
}
