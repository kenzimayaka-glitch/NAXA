#!/bin/bash
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$1"
sleep 5
if test "$1" = 26; then
  adb emu gsm data off
  count=2
  selector=ServicesExtraTest
else
  adb shell svc wifi disable
  adb shell svc data disable
  count=1
  selector=ServicesExtraTest#rotatedCredentialInActivityWindow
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
status=0
timeout 155 adb shell am instrument -w -r -e class "$p.$selector" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$RUNNER_TEMP/result" || true
adb logcat -d -s NsProof:I '*:S'
grep -E '^(OK \(|FAILURES|Tests run|INSTRUMENTATION_CODE|INSTRUMENTATION_RESULT: shortMsg|INSTRUMENTATION_STATUS: stack=|[[:space:]]*at cm.naxa.naxaservices.ServicesExtraTest\.)' "$RUNNER_TEMP/result" | cut -c1-164 || true
grep -Eq "OK \\($count tests?\\)" "$RUNNER_TEMP/result" || status=1
mkdir -p proof
export ANDROID_SERIAL=emulator-5554
target="$p/.MainActivity"
adb shell settings put global animator_duration_scale 1
adb shell am force-stop "$p"
for launch in cold warm; do
  echo "process $launch"
  adb shell am start -W -f 0x10200000 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$target" | grep -E 'Status:|LaunchState:|Time:|ThisTime|WaitTime'
  sleep 2
  adb shell input keyevent HOME
done
case_run(){
  local mode=$1 test=$2
  echo "CHECK $mode $test"
  echo fresh-isolated-emulator
  timeout 110 adb shell am instrument -w -r -e mode "$mode" -e class "$p.$test" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$RUNNER_TEMP/result" || status=1
  adb logcat -d -s NsStart:I '*:S' | tail -9
  grep -E '^(OK \(|FAILURES|Tests run|INSTRUMENTATION_CODE|INSTRUMENTATION_RESULT: shortMsg|INSTRUMENTATION_STATUS: stack=|[[:space:]]*at cm.naxa.naxaservices.(ActualStart|DemoStart)\.)' "$RUNNER_TEMP/result" | cut -c1-160 || true
  grep -q 'OK (1 test)' "$RUNNER_TEMP/result" || status=1
}
case_run fr-real ActualStart
case_run fr-interrupt DemoStart#interrupted
for mode in fr-day en-night ar-night; do
  case_run "$mode" DemoStart#frames
  for label in 00-parent 01-family 02-rise 03-focus 04-land 05-live; do
    file=$mode-$label.png
    adb exec-out run-as "$p" cat "files/$file" > proof/"$file" || status=1
  done
done
adb shell settings put global animator_duration_scale 0
case_run fr-reduced DemoStart#frames
python3 - <<'PY'
import pathlib,hashlib,struct
for f in sorted(pathlib.Path("proof").glob('*.png')):
 b=f.read_bytes()
 assert b[:8]==b'\x89PNG\r\n\x1a\n'
 print(f,struct.unpack(">II",b[16:24]),hashlib.sha256(b).hexdigest())
PY
exit "$status"
