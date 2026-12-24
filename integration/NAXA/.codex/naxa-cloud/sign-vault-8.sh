#!/usr/bin/env bash
# Run only in a private, trusted, signing-only task. No network or dependency install.
set +x
set -euo pipefail
umask 077
ulimit -c 0
: "${NAXA_P12_BASE64:?Missing personal PKCS12}" "${NAXA_P12_PASSWORD:?Missing personal password}"
p12="$NAXA_P12_BASE64"
password="$NAXA_P12_PASSWORD"
unset NAXA_P12_BASE64 NAXA_P12_PASSWORD CLOUDFLARE_API_TOKEN
[[ -d /dev/shm && -w /dev/shm ]] || exit 1
dir=$(mktemp -d /dev/shm/naxa-8.XXXXXXXX)
trap 'rm -rf -- "$dir"' EXIT
trap 'exit 130' INT TERM HUP
printf '%s' "$p12" | base64 --decode > "$dir/official.p12"
unset p12
test -s "$dir/official.p12"
NAXA_PASS="$password" keytool -J-Duser.language=en -J-Duser.country=US -list -rfc -keystore "$dir/official.p12" -storetype PKCS12 -storepass:env NAXA_PASS >"$dir/public"
[[ $(grep -c '^Alias name: ' "$dir/public") == 1 ]]
grep -q '^Entry type: PrivateKeyEntry' "$dir/public"
aliasName=$(sed -n 's/^Alias name: //p' "$dir/public")
openssl x509 -in "$dir/public" -out "$dir/leaf.pem"
openssl x509 -in "$dir/leaf.pem" -checkend 0 -noout >/dev/null
start=$(openssl x509 -in "$dir/leaf.pem" -noout -startdate)
(( $(date -d "${start#*=}" +%s) <= $(date +%s) ))
pin=$(openssl x509 -in "$dir/leaf.pem" -outform DER | sha256sum | cut -d' ' -f1)
printf 'Certificate SHA256 %s\n' "$pin"
[[ "$pin" == "7a63082628aaeceee3d0965adb678939f5ef2c5de18d666172d3e300736c52b0" ]] || { echo 'Unexpected signer' >&2; exit 1; }
export NAXA_ANDROID_KEYSTORE="$dir/official.p12" NAXA_KEY_ALIAS="$aliasName" NAXA_CERT_SHA256="$pin"
NAXA_STORE_PASS="$password" NAXA_KEY_PASS="$password" bash "$(dirname "$0")/sign-8.sh" "${1:?Expected unsigned APK}"
unset password
