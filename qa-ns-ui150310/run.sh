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
if test "$1" = 26; then adb shell wm size 780x1280; else adb shell wm size 1280x780; fi
sleep 2
adb shell wm size
adb install -t services.apk
adb install -t probe.apk
echo fresh-isolated-emulator
p=cm.naxa.naxaservices
out="$RUNNER_TEMP/result"
case "$1" in
26) cases="$p.ServicesDepth#headerPressCancelAndReturnFocus"; expected=1 ;;
35) cases="$p.ServicesDepth#headerPressCancelAndReturnFocus"; expected=1 ;;
*) exit 2 ;;
esac
timeout 600 adb shell am instrument -w -r -e class "$cases" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$out" || true
adb logcat -d -s NsDepth:I '*:S'
sed -E 's/(stack=[A-Za-z.]+).*/\1/' "$out" | grep -E 'OK \(|^INSTRUMENTATION_STATUS: test=|^Tests run:|^INSTRUMENTATION_STATUS: stack=|^.*at cm.naxa.naxaservices.ServicesDepth\.|^Process crashed' | cut -c 1-176 | head -86 || true
test "$expected" = 1
grep -Fxq 'OK (1 test)' "$out"
! grep -E 'INSTRUMENTATION_STATUS: stack=|Failures:|Process crashed' "$out"
