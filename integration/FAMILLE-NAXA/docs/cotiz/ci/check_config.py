from release_config import validate

sample = """public static final String COTIZ_B1_ENDPOINT = "https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/cotiz-gateway";
public static final String COTIZ_TERMS_VERSION = "fixture";
public static final int COTIZ_PIN_MIN = 6;
public static final int COTIZ_PIN_ATTEMPTS = 3;
public static final long COTIZ_PIN_LOCK_MS = 60000L;
"""
validate(sample)
for old,new in [('https:', 'http:'), ('supabase.co','supabase.co.invalid'), ('fixture',''),
                ('60000L','0L'), ('= 3;', '= 0;'), ('= 6;', '= 2;'), ('= 6;', '= 13;'),
                ('cotiz-gateway','wrong'), ('cotiz-gateway','cotiz-gateway?token=x')]:
    try:
        validate(sample.replace(old,new))
    except ValueError:
        continue
    raise AssertionError(old)
print("10 checks passed")
