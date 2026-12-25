#!/usr/bin/env bash
set -euo pipefail
[[ "$RUNNER_ENVIRONMENT" == github-hosted ]]
source_sha=$(git rev-parse HEAD)
[[ "$source_sha" == "${PRODUCT_SHA:-$GITHUB_SHA}" ]]
case "$CLIENT" in
  loyable) project=apps/android/loyable-navigation3 ;;
  naxa-services) project=apps/android/naxa-services/standalone ;;
  *) exit 2 ;;
esac
cd integration/FAMILLE-NAXA
git diff --exit-code HEAD -- "apps/android/$CLIENT/src/main"
echo "BUILD client=$CLIENT sha=$source_sha variant=debug test=androidTest"
gradle -p "$project" --console=plain --no-daemon --no-scan --configure-on-demand \
  --max-workers=2 '-Dorg.gradle.jvmargs=-Xmx5g -XX:ActiveProcessorCount=2' \
  -Pkotlin.compiler.execution.strategy=in-process ":$CLIENT:assembleDebug" ":$CLIENT:assembleDebugAndroidTest" ":$CLIENT:signingReport" | tee "$RUNNER_TEMP/signing.report"
cp "apps/android/$CLIENT/build/outputs/apk/debug/"*.apk "$RUNNER_TEMP/mobile.apk"
cp "apps/android/$CLIENT/build/outputs/apk/androidTest/debug/"*.apk "$RUNNER_TEMP/instrumentation.apk"
cd "$RUNNER_TEMP"
sha256sum mobile.apk instrumentation.apk | tee duo.sha256
printf '%s\n' "$source_sha" > duo.commit
