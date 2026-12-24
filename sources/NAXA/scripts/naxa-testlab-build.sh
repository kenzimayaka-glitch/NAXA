#!/usr/bin/env bash
# Build only. No upload, billing changes or production credentials.
set -euo pipefail
cd "$(dirname "$0")/.."
profile=${2:-isolated}
case "$profile" in
  isolated) origin=https://naxa.invalid ;;
  public-guest) origin=https://naxa-plus.naxa-home.workers.dev ;;
  *) echo "Expected isolated or public-guest" >&2; exit 2 ;;
esac
out=${1:-"$PWD/android/app/build/testlab/$profile"}
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/app/src/androidTest/java/cm/naxa/app"
cp android/{build.gradle.kts,settings.gradle.kts,gradle.properties} "$tmp/"
cp android/app/build.gradle.kts "$tmp/app/"
cp -R android/app/src/{main,debug} "$tmp/app/src/"
# Explicit allowlist. Replay, authenticated and emulator-only tests stay in the full suite.
for suite in CounterPaymentQrDevice ExpressOfflineJournalDevice ExpressQuantityUi ExpressThermalPdfDevice \
 NativeAdminUniverseActivation NativeAdminUniverseStatus NativeAlphaNavigation NativeExamAgendaTransition \
 NativeExamCenterResultPolicy NativePatientExamResultsProjection NativePatientMapRender NaxaBleRuntimeInstrumentation \
 NaxaDriveLifecycleInstrumentation NaxaPublicA11yDevice TicketPdfDevice NaxaMarketplaceDevice; do
  cp "android/app/src/androidTest/java/cm/naxa/app/${suite}Test.kt" "$tmp/app/src/androidTest/java/cm/naxa/app/"
done
unset NAXA_SUPPORT_E2E_ACCESS_TOKEN NAXA_SUPPORT_E2E_REFRESH_TOKEN NAXA_SUPPORT_E2E_SUBJECT NAXA_SUPPORT_E2E_REQUESTER_ID
"${GRADLE_BIN:-gradle}" -p "$tmp" --no-daemon -PNAXA_PARALLEL_ALPHA=true \
  "-PNAXA_BASE_URL=$origin" -PSUPABASE_URL=https://replay.invalid -PSUPABASE_ANON_KEY=local-test-only \
  -PFIREBASE_API_KEY= -PFIREBASE_APP_ID= -PFIREBASE_PROJECT_ID= -PFIREBASE_SENDER_ID= \
  :app:assembleDebug :app:assembleDebugAndroidTest
mkdir -p "$out"
cp "$tmp/app/build/outputs/apk/debug/app-debug.apk" "$tmp/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk" "$out/"
(cd "$out" && sha256sum app-debug.apk app-debug-androidTest.apk > SHA256SUMS)
