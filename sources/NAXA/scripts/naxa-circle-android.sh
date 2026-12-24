#!/usr/bin/env bash
set -euo pipefail
umask 077
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
tools="$ANDROID_HOME/build-tools/35.0.0"
case "$1" in
build)
  curl -fsSL https://services.gradle.org/distributions/gradle-8.14.3-bin.zip -o "$d/g.zip"
  echo "bd71102213493060956ec229d946beee57158dbd89d0e62b91bca0fa2c5f3531  $d/g.zip" | sha256sum -c -
  unzip -q "$d/g.zip" -d "$d"
  export SUPABASE_URL SUPABASE_ANON_KEY FIREBASE_PROJECT_ID
  SUPABASE_URL=$(jq -er .vars.NEXT_PUBLIC_SUPABASE_URL wrangler.jsonc)
  test "$SUPABASE_URL" = https://eouwtuusnsuxaejsxknf.supabase.co
  SUPABASE_ANON_KEY=$(jq -er .vars.NEXT_PUBLIC_SUPABASE_ANON_KEY wrangler.jsonc)
  FIREBASE_PROJECT_ID=$(jq -er .project_info.project_id android/app/google-services.json)
  "$d/gradle-8.14.3/bin/gradle" -p android --no-daemon --max-workers=2 :app:assembleRelease
  mkdir -p /tmp/candidate
  "$tools/zipalign" -P 16 -f 4 android/app/build/outputs/apk/release/app-release-unsigned.apk /tmp/candidate/app.apk
  ;;
sign)
  test "$CIRCLE_BRANCH" = main
  test "$CIRCLE_SHA1" = "$(git ls-remote origin refs/heads/main | cut -f1)"
  printf %s "$NAXA_ANDROID_KEYSTORE_BASE64" | base64 -d > "$d/key"
  unset NAXA_ANDROID_KEYSTORE_BASE64
  printf '%s\n' "$NAXA_DELIVERY_CERT_PEM" > "$d/recipient"
  openssl x509 -in "$d/recipient" -noout -checkend 0
  "$tools/apksigner" sign --ks "$d/key" --ks-key-alias "$NAXA_ANDROID_KEY_ALIAS" --ks-pass env:NAXA_ANDROID_KEYSTORE_PASSWORD --key-pass env:NAXA_ANDROID_KEY_PASSWORD --out "$d/app.apk" /tmp/candidate/app.apk
  bash scripts/e2e/verify-direct-android-apk.sh "$d/app.apk" "$NAXA_ANDROID_SIGNING_CERT_SHA256" "$NAXA_ANDROID_PREVIOUS_VERSION_CODE" "$NAXA_ANDROID_VERSION_CODE" "$NAXA_ANDROID_VERSION_NAME"
  mkdir -p /tmp/delivery
  openssl cms -encrypt -binary -aes256 -in "$d/app.apk" -outform DER -out /tmp/delivery/NAXA.apk.cms "$d/recipient"
  ;;
*) exit 2 ;;
esac
