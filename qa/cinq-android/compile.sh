#!/usr/bin/env bash
set -Eeuo pipefail
trap 'echo "QA_FAIL $CLIENT compile line=$LINENO"' ERR
[[ "$RUNNER_ENVIRONMENT" == github-hosted && "$(git rev-parse HEAD)" == "$PRODUCT_SHA" ]]
args=()
case "$CLIENT" in
  bootik) args+=("-PbootikApiUrl=") ;;
  grillad) export GRILLAD_API_URL='https://offline-grillad-do-not-connect.supabase.co/functions/v1/grillad'
           export GRILLAD_PUBLIC_KEY=sb_publishable_OFFLINE_UI_ONLY ;;
  zipple|loyable|naxa-services) ;;
  *) exit 2 ;;
esac
echo "CANDIDATE source=$PRODUCT_SHA app=$CLIENT kind=QA"
gradle -p "$PROJECT" --console=plain --no-daemon --no-scan --configure-on-demand \
  --max-workers=2 '-Dorg.gradle.jvmargs=-Xmx5g -XX:ActiveProcessorCount=2' \
  -Pkotlin.compiler.execution.strategy=in-process "${args[@]}" ":$CLIENT:assembleDebug" ":$CLIENT:signingReport" \
  > "$RUNNER_TEMP/build.log" 2>&1 || {
    grep -E '^(FAILURE|e: |Execution failed|\* What went wrong|Could not|> )' "$RUNNER_TEMP/build.log" | tail -20 | cut -c1-210 || true
    exit 1
  }
cp "$RUNNER_TEMP/build.log" "$RUNNER_TEMP/signing.report"
mapfile -t apks < <(find "apps/android/$CLIENT/build/outputs/apk/debug" -type f -name '*.apk')
[[ "${#apks[@]}" == 1 ]]
cp "${apks[0]}" "$RUNNER_TEMP/client.apk"
echo "ASSEMBLY_OK app=$CLIENT type=debug source=$PRODUCT_SHA bytes=$(stat -c%s "$RUNNER_TEMP/client.apk")"
