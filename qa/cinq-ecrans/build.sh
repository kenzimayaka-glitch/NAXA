#!/usr/bin/env bash
set -Eeuo pipefail
[[ $RUNNER_ENVIRONMENT == github-hosted && $GITHUB_REPOSITORY == kenzimayaka-glitch/NAXA ]]
[[ $(git rev-parse HEAD) == "$PRODUCT_SHA" ]]
case "$CLIENT" in
  grillad) project=apps/android/grillad-navigation3; suite=GrilladPayrollFlowTest
           export GRILLAD_API_URL=https://offline-grillad-do-not-connect.supabase.co/functions/v1/grillad
           export GRILLAD_PUBLIC_KEY=sb_publishable_OFFLINE_UI_ONLY ;;
  zipple) project=.; suite=ZippleKitchenFlowTest ;;
  *) exit 2 ;;
esac
git diff --exit-code HEAD -- integration
target="apps/android/$CLIENT"
src="$target/src/androidTest/java/cm/naxa/$CLIENT/$suite.kt"
cd integration/FAMILLE-NAXA
mkdir -p "$(dirname "$src")"
test ! -e "$src"
cp "$GITHUB_WORKSPACE/qa/cinq-ecrans/$suite.kt" "$src"
trap 'rm -f -- "$src"' EXIT
gradle -p "$project" --console=plain --no-daemon --no-scan --configure-on-demand \
  --max-workers=2 '-Dorg.gradle.jvmargs=-Xmx5g -XX:ActiveProcessorCount=2' \
  -Pkotlin.compiler.execution.strategy=in-process ":$CLIENT:assembleDebug" ":$CLIENT:assembleDebugAndroidTest" ":$CLIENT:signingReport" | tee "$RUNNER_TEMP/signing.report"
git diff --exit-code HEAD -- "$target"
work="$RUNNER_TEMP/cinq-ecrans"
mkdir -m 700 "$work"
tools="$(dirname "$(find "$ANDROID_HOME/build-tools" -type f -name apksigner | sort -V | tail -1)")"
stage(){
  local -a files
  mapfile -t files < <(find "$target/build/outputs/apk/$1" -type f -name '*.apk')
  [[ ${#files[@]} == 1 ]]
  cp "${files[0]}" "$work/$2.apk"
  "$tools/aapt" dump badging "$work/$2.apk" > "$work/$2.manifest"
  grep -Fq "package: name='$3'" "$work/$2.manifest"
  "$tools/apksigner" verify --verbose --print-certs "$work/$2.apk" > "$work/$2.signers"
  sed -nE 's/^.*certificate SHA-256 digest: ([0-9a-fA-F]{64})[[:space:]]*$/\1/p' "$work/$2.signers" | sort -u > "$work/$2.cert"
  [[ $(wc -l < "$work/$2.cert") == 1 ]]
}
stage debug client "cm.naxa.$CLIENT"
stage androidTest/debug tests "cm.naxa.$CLIENT.test"
grep -q '^application-debuggable' "$work/client.manifest"
cmp "$work/client.cert" "$work/tests.cert"
(cd "$work"; sha256sum client.apk tests.apk > sha256; cat sha256)
echo "COMPOSE_BUILD_OK app=$CLIENT source=$PRODUCT_SHA suite=$suite harness=$GITHUB_SHA QA_DEBUG_ONLY"
