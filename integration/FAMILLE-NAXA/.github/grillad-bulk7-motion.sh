#!/usr/bin/env bash
set -euo pipefail
mkdir -p ui-review
adb shell 'screenrecord --bit-rate 2000000 --time-limit 120 /sdcard/grillad-b7.mp4 >/dev/null 2>&1 &'
sleep 1
set +e
bash apps/android/grillad/qa/predictive-proof.sh
status=$?
set -e
adb shell pkill -2 -x screenrecord || true
sleep 2
adb pull /sdcard/grillad-b7.mp4 ui-review/grillad-b7.mp4
test -s ui-review/grillad-b7.mp4
test "$status" -eq 0
