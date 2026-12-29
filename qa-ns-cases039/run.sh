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
timeout 600 adb shell am instrument -w -r -e class "$p.ServicesDepth" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$out" || true
adb logcat -d -s NsDepth:I '*:S'
grep -E 'OK \(|^INSTRUMENTATION_STATUS: test=|^Tests run:|^INSTRUMENTATION_STATUS: stack=|^.*at cm.naxa.naxaservices.ServicesDepth\.|^Process crashed' "$out" | cut -c 1-176 | head -86 || true
mkdir -p proof
for f in DASHBOARD CASH TEAM SECURITY SERVICES CUSTOMERS CUSTOMER_PROMOTIONS NOTIFICATIONS STOCK REPORTS ORGANIZATION NETWORK SITES WORKSTATIONS HELP LIVECHAT APPEARANCE BILLING SUBSCRIPTIONS PURCHASES TAXES CHARGES OBJECTIVES TEAM_PERFORMANCE SETTINGS LOCAL_ACCOUNT LOCAL_SITES; do
  if adb exec-out run-as "$p" /system/bin/cat "files/qa-$f.png" > "$RUNNER_TEMP/$f.png" && python3 -c 'import sys,pathlib;data=pathlib.Path(sys.argv[1]).read_bytes();assert data.startswith(b"\x89PNG") and len(data)>10000' "$RUNNER_TEMP/$f.png"; then
    cp "$RUNNER_TEMP/$f.png" "proof/$f.png"
    sha256sum "proof/$f.png"
  fi
done
grep -q 'OK (28 tests)' "$out"
