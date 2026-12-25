#!/usr/bin/env bash
set -Eeuo pipefail
[[ $RUNNER_ENVIRONMENT == github-hosted && $GITHUB_REPOSITORY == kenzimayaka-glitch/NAXA ]]
[[ $(git rev-parse HEAD) == "$PRODUCT_SHA" ]]
case "$CLIENT" in
  grillad) suite=GrilladPayrollFlowTest ;;
  zipple) suite=ZippleKitchenFlowTest ;;
  *) exit 2 ;;
esac
cd "$RUNNER_TEMP/cinq-ecrans"
pkg="cm.naxa.$CLIENT"
[[ $(adb shell getprop ro.build.version.sdk | tr -d '\r') == 35 ]]
[[ $(adb shell getprop ro.kernel.qemu | tr -d '\r') == 1 || $(adb shell getprop ro.boot.qemu | tr -d '\r') == 1 ]]
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put system screen_off_timeout 2147483647
adb shell settings put secure immersive_mode_confirmations confirmed
[[ $(adb shell settings get global airplane_mode_on | tr -d '\r') == 1 ]]
sha256sum -c sha256
adb shell am force-stop "$pkg"
adb install -r -t tests.apk
for name in client tests; do
  p="$pkg"; [[ $name == tests ]] && p="$pkg.test"
  path="$(adb shell pm path "$p" | tr -d '\r' | sed -n 's/^package://p')"
  [[ "$path" =~ ^/data/app/.+/base.apk$ && "$path" != *$'\n'* ]]
  actual="$(adb shell sha256sum "$path" | tr -d '\r' | cut -d' ' -f1)"
  [[ "$actual" == "$(sha256sum "$name.apk" | cut -d' ' -f1)" ]]
  echo "INSTALLED $p sha256=$actual source=$PRODUCT_SHA"
done
timeout 180 adb shell am instrument -w -e class "$pkg.$suite" \
  "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tr -d '\r' | tee result.txt
grep -Eq '^OK \(1 tests?\)$' result.txt
if grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed|INSTRUMENTATION_ABORTED' result.txt; then exit 1; fi
echo "COMPOSE_OK app=$CLIENT suite=$suite source=$PRODUCT_SHA harness=$GITHUB_SHA API=35 QA_DEBUG_ONLY backend=fixture"
