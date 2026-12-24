"""Check the generated release configuration before signing. Never log property values."""
import json
import re
import sys
from pathlib import Path
from urllib.parse import urlsplit

def validate(source):
    def read(key):
        values = re.findall(r"public static final (?:String|int|long) COTIZ_" + key + r"\s*=\s*(.*?);\s*$", source, re.M)
        if len(values) != 1:
            raise ValueError(key)
        return json.loads(values[0].removesuffix("L"))
    url = urlsplit(read("B1_ENDPOINT"))
    if (url.scheme != "https" or url.hostname != "idupfjbkwjcavyisxteo.supabase.co"
        or url.path != "/functions/v1/cotiz-gateway" or url.username is not None
        or url.password is not None or url.query or url.fragment or url.port not in (None,443)):
        raise ValueError("B1_ENDPOINT")
    if not re.fullmatch(r"[a-zA-Z0-9._-]+",read("TERMS_VERSION")):
        raise ValueError("TERMS_VERSION")
    if not 4 <= read("PIN_MIN") <= 12 or read("PIN_ATTEMPTS") <= 0 or read("PIN_LOCK_MS") <= 0:
        raise ValueError("PIN_POLICY")

if __name__ == "__main__":
    try:
        validate(Path(sys.argv[1]).read_text(encoding="utf-8"))
    except (ValueError,IndexError,TypeError,OSError):
        sys.exit("COTIZ: configuration release invalide ou absente, signature bloquée")
    print("COTIZ_RELEASE_CONFIG_PASS")
