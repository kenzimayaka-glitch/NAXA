#!/usr/bin/env bash
set -Eeuo pipefail
trap 'echo "QA_FAIL $CLIENT inspect line=$LINENO"' ERR
cd "$RUNNER_TEMP"
tools="$(dirname "$(find "$ANDROID_HOME/build-tools" -name apksigner -type f | sort -V | tail -1)")"
"$tools/aapt" dump badging client.apk > manifest.txt
grep -Fq "package: name='$PACKAGE'" manifest.txt
grep -q '^application-debuggable' manifest.txt
grep -E '^package: |^launchable-activity: ' manifest.txt | cut -c1-140
"$tools/apksigner" verify --verbose --print-certs client.apk > check.txt
grep -Ei '(certificate (DN|SHA-256)|^Verified using|^Number of signers)' check.txt || true
# Les versions du SDK rendent différemment le libellé du signataire.
# Comparer l'empreinte au certificat de débogage de ce runner, sans exporter de clé.
cert="$(awk '
  /^Variant: / {selected=($2=="debug")}
  selected && /^SHA-256: / {print tolower($2);exit}
' "$RUNNER_TEMP/signing.report" | tr -d ':\r')"
[[ "$cert" =~ ^[0-9a-f]{64}$ ]]
grep -Eq '^Number of signers: 1$' check.txt
python3 - "$cert" <<'PY'
import re, sys
log=open("check.txt").read()
digests={s.replace(':','').lower() for s in re.findall(r'(?im)^.*certificate SHA-?256 (?:digest|fingerprint):\s*([0-9a-f:]+)\s*$',log)}
assert digests == {sys.argv[1]}, 'different debug certificate'
print("QA_CERT_MATCH androiddebugkey")
PY
"$tools/apksigner" verify --verbose --min-sdk-version 26 --max-sdk-version 27 client.apk > check26.txt
cat check26.txt
grep -Ei '(v2|scheme 2).*true' check26.txt
sha256sum client.apk > client.sha256
echo "DEBUG_ONLY_NOT_RELEASE app=$CLIENT package=$PACKAGE apk=$(cut -d' ' -f1 client.sha256) debug_cert=$cert"
