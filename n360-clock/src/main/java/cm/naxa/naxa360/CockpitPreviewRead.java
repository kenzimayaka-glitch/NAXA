package cm.naxa.naxa360;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Passive port for the existing calculation preview; does not implement or configure transport. */
public final class CockpitPreviewRead {
    private static final Set<String> SCOPE_KEYS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "organizationId", "unitId", "assignmentId", "productId", "territoryId", "segmentId"
    )));
    private static final DateTimeFormatter UTC_MILLIS = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    private CockpitPreviewRead() {}

    @FunctionalInterface public interface Port {
        Reply preview(Request request) throws Exception;
    }

    public static final class Request {
        public final String tenant, subjectId, asOf;
        public final CockpitReadState.Type type;
        public final Map<String, String> scope;
        public Request(String tenant, CockpitReadState.Type type, String subjectId, Map<String, String> scope, String asOf) {
            this.tenant = tenant;
            this.type = type;
            this.subjectId = subjectId;
            this.scope = scope == null ? null : Collections.unmodifiableMap(new HashMap<>(scope));
            this.asOf = asOf;
        }
        private boolean valid() {
            return id(tenant) && type != null && id(subjectId) && instant(asOf) && scope != null
                && scope.entrySet().stream().allMatch(e -> SCOPE_KEYS.contains(e.getKey()) && id(e.getValue()));
        }
        private boolean matches(Request other) {
            return other != null && Objects.equals(tenant, other.tenant) && type == other.type
                && Objects.equals(scope, other.scope) && Objects.equals(subjectId, other.subjectId)
                && Objects.equals(asOf, other.asOf);
        }
        public boolean matchesPreview(Map<?, ?> response) {
            if (!valid() || response == null || !"PREVIEW".equals(response.get("status"))
                || !(response.get("context") instanceof Map<?, ?> context)) return false;
            Object count = context.get("factCount");
            return (count instanceof Integer || count instanceof Long)
                && ((Number)count).longValue() > 0
                && tenant.equals(context.get("tenantId")) && subjectId.equals(context.get("subjectId"))
                && type.name().toLowerCase(Locale.ROOT).equals(context.get("type"))
                && asOf.equals(context.get("asOf")) && scope.equals(response.get("scope"));
        }
    }

    public static final class Reply {
        public final Request context;
        public final int httpStatus;
        public final Map<?, ?> body;
        public Reply(Request context, int httpStatus, Map<?, ?> body) {
            this.context = context;
            this.httpStatus = httpStatus;
            this.body = body;
        }
    }

    /** The session's verified tenant is supplied by the future transport. Server still enforces all grants. */
    public static CockpitReadState load(Port port, String verifiedTenant, Request request) {
        if (port == null) return CockpitReadState.notConfigured();
        if (request == null || !request.valid() || !Objects.equals(verifiedTenant, request.tenant))
            return CockpitReadState.project(null, 403, null);
        try {
            final Reply reply = port.preview(request);
            if (reply == null || !request.matches(reply.context))
                return CockpitReadState.project(request.type, 503, null);
            CockpitReadState result = CockpitReadState.project(request.type, reply.httpStatus, reply.body);
            if (result.status != CockpitReadState.Status.VALIDATED_PREVIEW || !reply.body.containsKey("context"))
                return result;
            if (!request.matchesPreview(reply.body)) return CockpitReadState.project(null, 403, null);
            return result.withDetails(request.type, request.asOf, reply.body);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return CockpitReadState.project(request.type, 503, null);
        } catch (Exception ex) {
            return CockpitReadState.project(request.type, 503, null);
        }
    }
    private static boolean id(String s) { return s != null && s.matches("[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}"); }
    private static boolean instant(String s) {
        if (s == null) return false;
        try { return UTC_MILLIS.format(Instant.parse(s)).equals(s); }
        catch (DateTimeParseException ex) { return false; }
    }
}
