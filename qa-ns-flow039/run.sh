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
echo fresh-isolated-emulator
p=cm.naxa.naxaservices
out="$RUNNER_TEMP/result"
timeout 240 adb shell am instrument -w -r -e class "$p.ServicesDepth" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$out" || true
adb logcat -d -s NsDepth:I '*:S'
grep -E 'OK \(|^Tests run:|^INSTRUMENTATION_STATUS: stack=|^.*at cm.naxa.naxaservices.ServicesDepth\.|^Process crashed' "$out" | cut -c 1-176 | head -40 || true
mkdir -p proof
for f in ar-record ar-history fr-limit fr-complete en-draft; do
  if adb shell run-as "$p" test -s "files/qa-$f.png"; then
    adb exec-out run-as "$p" cat "files/qa-$f.png" > "proof/$f.png"
    sha256sum "proof/$f.png"
  fi
done
grep -q 'OK (4 tests)' "$out"
