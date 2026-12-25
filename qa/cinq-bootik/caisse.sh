#!/usr/bin/env bash
# Invoke "build" before starting the emulator, then "device" in its script.
set -euo pipefail
[[ "${RUNNER_ENVIRONMENT:?}" == github-hosted && "${GITHUB_REPOSITORY:?}" == kenzimayaka-glitch/NAXA ]]
[[ "${CLIENT:?}" == bootik && "${PRODUCT_SHA:?}" == "$(git rev-parse HEAD)" ]]
echo "BOOTIK_SOURCE=$PRODUCT_SHA"
base=integration/FAMILLE-NAXA
module=apps/android/bootik
dir="${RUNNER_TEMP:?}/bootik-cash"
case "${1:?build or device}" in
 build)
  mkdir -p "$dir"
  cd "$base"
  gradle -p "$module/qualification" -PbootikApiUrl= --configure-on-demand -Dorg.gradle.jvmargs=-Xmx5g \
    --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process :bootik:assembleDebug :bootik:assembleDebugAndroidTest :bootik:signingReport --console=plain | tee "$RUNNER_TEMP/signing.report"
  cp "$module"/build/outputs/apk/debug/*.apk "$dir/app.apk"
  cp "$module"/build/outputs/apk/androidTest/debug/*.apk "$dir/test.apk"
  sha256sum "$dir/app.apk" "$dir/test.apk"
  ;;
 device)
  adb wait-for-device
  [[ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" == 35 ]]
  adb shell svc wifi disable
  adb shell svc data disable
  adb shell input keyevent KEYCODE_WAKEUP
  adb shell wm dismiss-keyguard
  adb shell am force-stop cm.naxa.bootik
  adb install -t "$dir/test.apk"
  adb shell am instrument -w -e class cm.naxa.bootik.CashInterruptionTest \
    cm.naxa.bootik.test/androidx.test.runner.AndroidJUnitRunner | tr -d '\r' | tee "$dir/result.txt"
  grep -Fx 'OK (2 tests)' "$dir/result.txt"
  echo 'BOOTIK Android 15 · 2/2 · Room reopened, stock alert and till reloaded, foreign response rejected, no second submission after acknowledgement or concurrent click. Isolated API fixture only.'
  ;;
 *) exit 64 ;;
esac
