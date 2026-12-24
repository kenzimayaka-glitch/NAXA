#!/usr/bin/env bash
set -euo pipefail
out=finance-local
folder=apps/android/naxa-services/build/outputs/apk
pkg=cm.naxa.naxaservices
mkdir -p "$out"
git rev-parse HEAD > "$out/commit.txt"
adb install -r "$(find "$folder/debug" -name '*.apk' -print -quit)"
adb install -r "$(find "$folder/androidTest/debug" -name '*.apk' -print -quit)"
adb shell svc wifi disable
adb shell svc data disable
for name in WorkspaceJourneyTest CommissionReconciliationInstrumentedTest; do
  adb shell am instrument -w -r -e class "$pkg.$name" -e nsCapture true "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/$name.log"
  grep -Fxq 'OK (1 test)' <(tr -d '\r' < "$out/$name.log")
done
for lang in fr en; do
  name="test-$lang.pdf"
  adb exec-out run-as "$pkg" cat "files/$name" > "$out/$name"
  file "$out/$name" | grep 'PDF document'
done
sha256sum "$out/"*.pdf | tee "$out/pdf-checksums.txt"
