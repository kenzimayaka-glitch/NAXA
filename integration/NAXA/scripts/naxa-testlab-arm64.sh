#!/usr/bin/env bash
# Only for the isolated debug pair produced by naxa-testlab-build.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
out=${1:-"$PWD/android/app/build/testlab/isolated"}
bt="${ANDROID_HOME:?Android SDK required}/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
(cd "$out" && sha256sum -c SHA256SUMS)
for pair in 'app-debug.apk cm.naxa.app.alpha4' 'app-debug-androidTest.apk cm.naxa.app.alpha4.test'; do
  read -r file package <<< "$pair"
  "$bt/apksigner" verify "$out/$file"
  "$bt/aapt" dump badging "$out/$file" | grep -F "package: name='$package'" >/dev/null
done
# Disposable debug key. No production signing keys.
keytool -genkeypair -keystore "$tmp/debug.keystore" -storepass android -keypass android \
  -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -validity 30
cp "$out/app-debug.apk" "$tmp/app.apk"
zip -qd "$tmp/app.apk" 'lib/x86*' 'lib/armeabi*' 'META-INF/*.SF' 'META-INF/*.RSA' 'META-INF/MANIFEST.MF'
"$bt/zipalign" -P 16 -f 4 "$tmp/app.apk" "$tmp/app-aligned.apk"
for kind in app tests; do
  src="$tmp/app-aligned.apk"
  if [ "$kind" = tests ]; then src="$out/app-debug-androidTest.apk"; fi
  "$bt/apksigner" sign --ks "$tmp/debug.keystore" --ks-pass pass:android --out "$tmp/$kind-arm64.apk" "$src"
  "$bt/apksigner" verify --print-certs "$tmp/$kind-arm64.apk"
done
"$bt/zipalign" -c -P 16 4 "$tmp/app-arm64.apk"
cp "$tmp/"*-arm64.apk "$out/"
(cd "$out" && sha256sum app-arm64.apk tests-arm64.apk > SHA256SUMS.arm64)
