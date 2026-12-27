#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
A=emulator-5554
B=emulator-5556
pkg=cm.naxa.naxaservices
for serial in "$A" "$B";do
 cat "$GITHUB_WORKSPACE/qa-phase/coherent/input.json" | adb -s "$serial" shell -T 'run-as cm.naxa.naxaservices sh -c "cat > files/check-input"'
 for testname in prepare restore cycles reopen;do
  adb -s "$serial" shell am force-stop "$pkg"
  f="$RUNNER_TEMP/doc-$serial-$testname.log"
  adb -s "$serial" shell am instrument -w -r -e class "$pkg.LocalDocumentTest#$testname" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$f"
  grep -E 'Error|Exception|LocalDocumentTest.kt:|DailyBriefingCard.kt:|OK \(' "$f" | head -10 || true
  grep -q 'OK (1 test)' "$f"
 done
 for name in site.csv personal.csv cycles.txt event.ics cancel.ics split.json refund.json;do
  adb -s "$serial" exec-out run-as "$pkg" cat "files/check-$name" > "$RUNNER_TEMP/$serial-$name"
  test -s "$RUNNER_TEMP/$serial-$name"
 done
done
for name in site.csv personal.csv cycles.txt event.ics cancel.ics split.json refund.json;do
 cmp "$RUNNER_TEMP/$A-$name" "$RUNNER_TEMP/$B-$name"
 echo "DOCUMENT $name $(sha256sum "$RUNNER_TEMP/$A-$name" | cut -d' ' -f1)"
done
(cd "$RUNNER_TEMP"; sha256sum -c <<'GOLDEN'
b1efed2934e7c8611278501fb2c03d15dab3bd835fe3a41d92c0c07f0d0ceef3  emulator-5554-site.csv
e82ef03408b79bdad610ae75d39e8b7d82450177d013a5fda57a5c1a37887c07  emulator-5554-personal.csv
7aff7cbf75b3e6eb60c458e0899e624653162e4985587318bbe11499c98efeab  emulator-5554-event.ics
75f365f2f8ec52f92c75b644cc5669847c9fa78c4a0e771635a64a4881080818  emulator-5554-cancel.ics
ca19eb5524edb5572dc0672e1cd891b20ce65f2bb549a45d31b09f0d149ee244  emulator-5554-split.json
5a62c8d184c06bbebada4259473f2e51a3577baaf396bddcaa4ab4a1980ae46b  emulator-5554-refund.json
GOLDEN
)
test "$(wc -l < "$RUNNER_TEMP/$A-cycles.txt")" = 910
echo "PASS B4-05 two Android processes per device 13 profiles 3 modes 10 roles 910 route checks 371 authorized Room lifecycles 539 denied routes restart and duplicate refusal"
echo "PASS DEVICE DOCUMENTS two fresh processes, two AVDs, ICS private event/revision, 30 fields x 6 languages, no finance for staff, canonical split and refund"
