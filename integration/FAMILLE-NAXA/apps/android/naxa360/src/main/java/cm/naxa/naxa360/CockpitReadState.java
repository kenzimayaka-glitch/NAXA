package cm.naxa.naxa360;

import java.util.Map;

/** Maps the cockpit preview read contract; does not recalculate indicators or persist inputs. */
public final class CockpitReadState {
    public enum Status {
        NOT_CONFIGURED, ACCESS_DENIED, DATA_UNAVAILABLE, CONFIGURATION_REQUIRED, NOT_APPLICABLE,
        SERVICE_UNAVAILABLE, VALIDATED_PREVIEW
    }
    public enum Type { TARGET, COMMISSION, SCORE, LIFECYCLE }
    public final Status status;
    public final String value;
    private CockpitReadState(Status status, String value) {
        this.status = status;
        this.value = value;
    }

    public static CockpitReadState notConfigured() { return with(Status.NOT_CONFIGURED); }

    public static CockpitReadState project(Type type, int http, Map<?, ?> body) {
        if (http == 401 || http == 403) return with(Status.ACCESS_DENIED);
        if (type == null || http != 200 || body == null) return with(Status.SERVICE_UNAVAILABLE);
        Object status = body.get("status");
        if ("DATA_UNAVAILABLE".equals(status)) return with(Status.DATA_UNAVAILABLE);
        if ("CONFIGURATION_REQUIRED".equals(status)) return with(Status.CONFIGURATION_REQUIRED);
        if ("NOT_APPLICABLE".equals(status)) return with(Status.NOT_APPLICABLE);
        if (!"PREVIEW".equals(status)
            || !matches(body.get("policyId"), "[A-Za-z0-9][A-Za-z0-9_.:-]{0,127}")
            || !nonNegativeWhole(body.get("policyVersion")) || Long.parseLong(body.get("policyVersion").toString()) < 1
            || !(body.get("calculation") instanceof Map<?, ?> c) || !"OK".equals(c.get("status")))
            return with(Status.SERVICE_UNAVAILABLE);
        String value = switch (type) {
            case TARGET -> c.containsKey("achievementBps") && c.get("achievementBps") == null
                ? (c.get("met") instanceof Boolean && nonNegativeWhole(c.get("remaining")) ? "—" : null)
                : (c.get("met") instanceof Boolean && nonNegativeWhole(c.get("remaining")) ? percentage(c.get("achievementBps")) : null);
            case SCORE -> percentage(c.get("scoreBps"));
            case COMMISSION -> matches(c.get("amountMinor"), "[0-9]{1,40}") && matches(c.get("currency"), "[A-Z]{3}")
                ? c.get("amountMinor") + " · " + c.get("currency") : null;
            case LIFECYCLE -> matches(c.get("state"), "active|dormant|inactive") && nonNegativeWhole(c.get("elapsedDays"))
                ? (String)c.get("state") : null;
        };
        return value == null ? with(Status.SERVICE_UNAVAILABLE) : new CockpitReadState(Status.VALIDATED_PREVIEW, value);
    }

    private static CockpitReadState with(Status status) { return new CockpitReadState(status, null); }
    private static boolean matches(Object v, String pattern) { return v instanceof String s && s.matches(pattern); }
    private static boolean nonNegativeWhole(Object v) {
        if (!(v instanceof Integer) && !(v instanceof Long)) return false;
        long n = ((Number)v).longValue();
        return n >= 0 && n <= 9_007_199_254_740_991L;
    }
    private static String percentage(Object value) {
        if (!matches(value, "[0-9]{1,40}")) return null;
        String digits = (String)value;
        if (digits.length() < 3) digits = "000".substring(digits.length()) + digits;
        return digits.substring(0, digits.length()-2) + "," + digits.substring(digits.length()-2) + " %";
    }
}
