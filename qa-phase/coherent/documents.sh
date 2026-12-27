#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
A=emulator-5554
B=emulator-5556
pkg=cm.naxa.naxaservices
for serial in "$A" "$B";do
 cat "$GITHUB_WORKSPACE/qa-phase/coherent/input.json" | adb -s "$serial" shell -T 'run-as cm.naxa.naxaservices sh -c "cat > files/check-input"'
 for testname in prepare restore;do
  adb -s "$serial" shell am force-stop "$pkg"
  f="$RUNNER_TEMP/doc-$serial-$testname.log"
  adb -s "$serial" shell am instrument -w -r -e class "$pkg.LocalDocumentTest#$testname" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$f"
  grep -E 'Error|Exception|LocalDocumentTest.kt:|DailyBriefingCard.kt:|OK \(' "$f" | head -10 || true
  grep -q 'OK (1 test)' "$f"
 done
 for name in site.csv personal.csv event.ics cancel.ics split.json refund.json;do
  adb -s "$serial" exec-out run-as "$pkg" cat "files/check-$name" > "$RUNNER_TEMP/$serial-$name"
  test -s "$RUNNER_TEMP/$serial-$name"
 done
done
for name in site.csv personal.csv event.ics cancel.ics split.json refund.json;do
 cmp "$RUNNER_TEMP/$A-$name" "$RUNNER_TEMP/$B-$name"
 echo "DOCUMENT $name $(sha256sum "$RUNNER_TEMP/$A-$name" | cut -d' ' -f1)"
done
echo "PASS DEVICE DOCUMENTS two fresh processes, two AVDs, ICS private event/revision, 30 fields x 6 languages, no finance for staff, canonical split and refund"
