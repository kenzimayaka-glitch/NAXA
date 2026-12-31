#!/bin/bash
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$1"
sleep 6
if test "$1" = 26; then adb emu gsm data off; else adb shell svc wifi disable; adb shell svc data disable; fi
adb shell wm size 640x1280
adb shell wm density 320
adb install -t services.apk
adb install -t probe.apk
p=cm.naxa.naxaservices
failure=0
mkdir -p evidence
for spec in period:fr:dark:1 period:ar:light:2 bars:ar:dark:2 bars:en:light:1 path:fr:light:1 path:ar:dark:2; do
  IFS=: read -r scenario lang theme scale <<< "$spec"
  adb shell pm clear "$p" | grep -q Success
  if test "$scenario" = bars; then anim=0; else anim=1; fi
  adb shell settings put global animator_duration_scale "$anim"
  adb shell settings put system font_scale "$scale.0"
  cls=ChartsDepth
  if test "$scenario" = period; then cls=ServicesDepth; fi
  echo "SCENARIO $spec"
  out="$RUNNER_TEMP/result"
  timeout 85 adb shell am instrument -w -r -e lang "$lang" -e theme "$theme" -e scale "$scale" -e role accountant -e trade pressing -e pilot period -e class "$p.$cls#$scenario" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$out" || true
  adb logcat -d -s NsDepth:I | grep -E 'waiting report|PASS report|PASS period' | tail -5 || true
  if ! grep -Fxq 'OK (1 test)' "$out"; then
    failure=1
    grep -Eo '(ServicesDepth|ChartsDepth).kt:[0-9]+|Caused by: [a-zA-Z.]+|No compose hierarchies found|Failed to perform [a-zA-Z]+|No activity found|Unable to resolve activity' "$out" | head -10 || true
    grep -Eo '(java|androidx|android|kotlin)[.a-zA-Z]+(Exception|Error)|[a-zA-Z]+.kt:[0-9]+|^Tests run:.*|^Process crashed' "$out" | head -40 || true
  else
    if test "$scenario" = period; then echo "PASS $spec"; continue; fi
    for stage in start during finish; do
      file="evidence/$scenario-$lang-$theme-$scale-$stage.png"
      adb exec-out run-as "$p" cat "files/$stage.png" > "$file"
      test -s "$file"
      sha256sum "$file"
    done
    echo "PASS $spec"
  fi
done
exit "$failure"
