#!/usr/bin/env bash
set -euo pipefail
pkg=cm.naxa.naxaservices
folder=apps/android/naxa-services/build/outputs/apk
mkdir -p workspace-review
adb shell wm size
adb install -r "$(find "$folder/debug" -name '*.apk' -print -quit)"
adb install -r "$(find "$folder/androidTest/debug" -name '*.apk' -print -quit)"
adb shell settings put global animator_duration_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global window_animation_scale 1
adb shell screenrecord --time-limit 145 --size 540x960 --bit-rate 1800000 /sdcard/workspace.mp4 &
rec=$!
result=0
adb shell am instrument -w -r -e class "$pkg.WorkspaceJourneyTest" -e nsCapture true "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > /tmp/journey.log || result=1
adb shell pkill -INT screenrecord || true
wait "$rec" || true
adb pull /sdcard/workspace.mp4 workspace-review/workspace.mp4
for name in home AGENDA AGENDA-sheet PRESSING PRESSING-sheet CASH menu drawer dark cash-en received processing ready pickup register booked draft return; do
    adb exec-out run-as "$pkg" cat "files/workspace-$name.png" > "workspace-review/$name.png"
    file "workspace-review/$name.png" | grep 'PNG image data' || result=1
done
for lang in fr en; do
    adb exec-out run-as "$pkg" cat "files/test-$lang.pdf" > "workspace-review/test-$lang.pdf"
    file "workspace-review/test-$lang.pdf" | grep "PDF document" || result=1
done
grep -q 'OK (1 test)' /tmp/journey.log || { head -70 /tmp/journey.log; tail -12 /tmp/journey.log; exit 1; }
printf '%s\n' "$GITHUB_SHA" > workspace-review/candidate.txt
git rev-parse HEAD:apps/android/naxa-services > workspace-review/source-tree.txt
exit "$result"
