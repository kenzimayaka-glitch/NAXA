#!/usr/bin/env bash
set -euo pipefail
pkg=cm.naxa.naxaservices
folder=apps/android/naxa-services/build/outputs/apk
mkdir -p offline-review
adb shell wm size
adb install -r "$(find "$folder/debug" -name '*.apk' -print -quit)"
adb install -r "$(find "$folder/androidTest/debug" -name '*.apk' -print -quit)"
adb shell am instrument -w -r -e class "$pkg.OfflineReviewTest" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > /tmp/qa.log
adb exec-out run-as "$pkg" ls files | grep "^audit-.*png$" | while read -r name; do adb exec-out run-as "$pkg" cat "files/$name" > "offline-review/$name"; done
grep -q 'OK (1 test)' /tmp/qa.log || { head -70 /tmp/qa.log; tail -12 /tmp/qa.log; exit 1; }
test "$(find offline-review -name '*.png'|wc -l)" -eq 84
adb exec-out run-as "$pkg" cat files/targets.csv > offline-review/targets.csv
test "$(wc -l < offline-review/targets.csv)" -eq 421
git rev-parse HEAD:apps/android/naxa-services > offline-review/source-tree.txt
