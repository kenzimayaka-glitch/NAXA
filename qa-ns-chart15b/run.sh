#!/bin/bash
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$1"
sleep 5
if test "$1" = 26; then
  adb emu gsm data off
else
  adb shell svc wifi disable
  adb shell svc data disable
fi
adb shell dumpsys display > "$RUNNER_TEMP/layout"
grep -m1 'DisplayDeviceInfo' "$RUNNER_TEMP/layout"
grep '720 x 1280' "$RUNNER_TEMP/layout" | grep 'density 320' >/dev/null
adb shell settings put secure show_ime_with_hard_keyboard 1
adb shell settings get secure default_input_method
adb install -t services.apk
adb install -t probe.apk
p=cm.naxa.naxaservices
out="$RUNNER_TEMP/result"
failure=0
mkdir -p evidence
for scenario in gapEN gapAR; do
  echo "CASE $scenario"
  adb shell am force-stop "$p"
  timeout 125 adb shell am instrument -w -r -e class "$p.ServicesDepth#$scenario" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$out" || true
  adb logcat -d -s NsDepth:I '*:S' | tail -10
  sed -E 's/(stack=[A-Za-z.]+).*/\1/' "$out" | grep -E 'OK \(|^INSTRUMENTATION_STATUS: test=|^Tests run:|^INSTRUMENTATION_STATUS: stack=|^.*at cm.naxa.naxaservices.ServicesDepth\.|^Process crashed' | cut -c 1-176 | head -26 || true
  if test "$scenario" != form && grep -Fxq 'OK (1 test)' "$out"; then
    adb exec-out run-as "$p" cat files/panel.png > "evidence/$scenario.png"
    test -s "evidence/$scenario.png"
    sha256sum "evidence/$scenario.png"
  fi
  if ! grep -Fxq 'OK (1 test)' "$out"; then
    failure=1
    grep -E 'height|Expected|actual|Failed to assert|Check failed|found [0-9]+ nodes' "$out" | cut -c 1-164 | head -6 || true
    grep -Eo '(java|androidx|android|kotlin)[.a-zA-Z]+(Exception|Error)|[a-zA-Z]+.kt:[0-9]+' "$out" | head -14 || true
    adb logcat -d -s AndroidRuntime:E | grep -Eo '(java|kotlin|androidx)[.a-zA-Z]+(Exception|Error)|cm[.]naxa[.]naxaservices[.a-zA-Z]+[(][^)]*:[0-9]+[)]' | head -12 || true
  fi
done
exit "$failure"
