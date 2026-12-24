#!/usr/bin/env bash
set -euo pipefail
mkdir -p ui-review
git rev-parse HEAD > ui-review/b7-candidate.txt
adb shell 'screenrecord --bit-rate 2000000 --time-limit 120 /sdcard/zipple-b7.mp4 >/dev/null 2>&1 &'
sleep 1
set +e
bash .github/zipple-bulk7-directory.sh
status=$?
set -e
adb shell pkill -2 -x screenrecord || true
sleep 2
adb pull /sdcard/zipple-b7.mp4 ui-review/zipple-b7.mp4
test -s ui-review/zipple-b7.mp4
test "$status" -eq 0
