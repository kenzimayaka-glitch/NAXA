#!/usr/bin/env bash
# Poste de signature dédié, sans secret dans le checkout
set -euo pipefail
umask 077
apk=$(realpath "${1:?APK non signé requis}")
expected=25c9a49f5207be9acb3da99a567ee1ff7e99948647dcf676fcd5700798597962
[[ $(sha256sum "$apk" | cut -d' ' -f1) == "$expected" ]] || { echo 'Candidat différent'; exit 1; }
: "${NAXA_ANDROID_KEYSTORE:?Coffre officiel requis}" "${NAXA_KEY_ALIAS:?}" "${NAXA_STORE_PASS:?}" "${NAXA_KEY_PASS:?}"
readonly NAXA_CERT_SHA256=7a63082628aaeceee3d0965adb678939f5ef2c5de18d666172d3e300736c52b0
tools="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?}}/build-tools/35.0.0"
dest="$(dirname "$apk")/NAXA-Plus-1.0.0-8.apk"
tmp=$(mktemp -d "$(dirname "$apk")/.sign.XXXXXXXX")
trap 'rm -rf -- "$tmp"' EXIT
cp "$apk" "$tmp/in.apk"
[[ $(sha256sum "$tmp/in.apk" | cut -d' ' -f1) == "$expected" ]]
"$tools/apksigner" sign --ks "$NAXA_ANDROID_KEYSTORE" --ks-key-alias "$NAXA_KEY_ALIAS" --ks-pass env:NAXA_STORE_PASS --key-pass env:NAXA_KEY_PASS --out "$tmp/out.apk" "$tmp/in.apk"
unset NAXA_STORE_PASS NAXA_KEY_PASS
"$tools/zipalign" -c -P 16 4 "$tmp/out.apk"
bash "$(dirname "$0")/../../scripts/e2e/verify-direct-android-apk.sh" "$tmp/out.apk" "$NAXA_CERT_SHA256" 1 8 1.0.0
ln "$tmp/out.apk" "$dest"
