#!/usr/bin/env bash
# Dedicated Navigation 3 checkout. Never run a signing task on untrusted code.
set -euo pipefail
cd "$(dirname "$0")/../../.."
mode="${1:-check}"
case "$mode" in check|apk|signed) ;; *) echo "usage: check | apk | signed" >&2; exit 2;; esac
: "${ANDROID_HOME:?Android SDK required}"
test -f "$ANDROID_HOME/platforms/android-36/android.jar"
test -f apps/android/loyable-navigation3/settings.gradle.kts
for name in AUTH_URL PUBLIC_KEY MARKETPLACE_URL FIREBASE_PROJECT FIREBASE_SENDER FIREBASE_APP_ID FIREBASE_API_KEY; do
  key="LOYABLE_$name"
  [[ -n "${!key:-}" ]] || { echo "Missing $key" >&2; exit 1; }
done
export LOYABLE_HOSTED_BUILD=true
for name in STORE_FILE STORE_PASSWORD KEY_ALIAS KEY_PASSWORD; do
  key="LOYABLE_SIGNING_$name"
  if [[ "$mode" == signed ]]; then
    [[ -n "${!key:-}" ]] || { echo "Missing $key" >&2; exit 1; }
  else
    unset "$key"
  fi
done
gradle_bin="${GRADLE_BIN:-gradle}"
command -v "$gradle_bin" >/dev/null
if [[ "$mode" == check ]]; then echo "Loyable Navigation 3 client configuration present"; exit 0; fi
if [[ "$mode" == signed ]]; then
  [[ "$LOYABLE_SIGNING_STORE_FILE" = /* && -f "$LOYABLE_SIGNING_STORE_FILE" ]]
fi
"$gradle_bin" -p apps/android/loyable-navigation3 --no-daemon --max-workers=1 \
  -Pkotlin.compiler.execution.strategy=in-process :loyable:assembleRelease
dir=apps/android/loyable/build/outputs/apk/release
apk="$dir/loyable-release-unsigned.apk"
if [[ "$mode" == signed ]]; then
  apk="$dir/loyable-release.apk"
  cert=$("$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs "$apk")
  expected=$(python3 -c 'import json; print(next(x["target"]["sha256_cert_fingerprints"][0] for x in json.load(open("apps/web/loyable/public/.well-known/assetlinks.json")) if x["target"].get("package_name")=="cm.naxa.loyable").replace(":","").lower())')
  grep -Fxi "Signer #1 certificate SHA-256 digest: $expected" <<<"$cert"
fi
sha256sum "$apk"
