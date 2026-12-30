#!/bin/bash
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$1"
sleep 6
if test "$1" = 26; then adb emu gsm data off; else adb shell svc wifi disable; adb shell svc data disable; fi
adb shell wm size 480x1000
adb shell wm density 160
adb install -t services.apk
adb install -t probe.apk
p=cm.naxa.naxaservices
failure=0
cases="drawer"
if test "$1" = 26; then cases="drawer booking quote interrupt salon"; fi
for scenario in $cases; do
  adb shell pm clear "$p" | grep -q Success
  trade=pressing
  if test "$scenario" = salon; then trade=coiffure; fi
  adb shell log -t NsDepth boundary-case
  echo "SCENARIO $scenario"
  out="$RUNNER_TEMP/result"
  timeout 122 adb shell am instrument -w -r -e trade "$trade" -e class "$p.ServicesDepth#$scenario" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$out" || true
  adb logcat -d -s NsDepth:I NsBackQATrace:I '*:S' | grep -E 'boundary-case|PASS|visible|contract-|login-requested|waiting|progress=0\.[1-9]|workspace_stack|home-masked|return-refresh|scene_enter|scene_leave' | awk '/boundary-case/{s=""} {s=s $0 ORS} END{printf "%s",s}' | tail -82 || true
  if ! grep -Fxq 'OK (1 test)' "$out"; then
    failure=1
    grep -Eo '(java|androidx|android|kotlin)[.a-zA-Z]+(Exception|Error)|[a-zA-Z]+.kt:[0-9]+|^Tests run:.*|^Process crashed' "$out" | head -18 || true
    adb logcat -d -s AndroidRuntime:E | grep -Eo '(java|kotlin|androidx)[.a-zA-Z]+(Exception|Error)|cm[.]naxa[.]naxaservices[.a-zA-Z]+[(][^)]*:[0-9]+[)]' | head -15 || true
  else echo "PASS $scenario"; fi
done
exit "$failure"
