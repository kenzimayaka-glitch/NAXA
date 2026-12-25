#!/usr/bin/env bash
set -euo pipefail
pkg=cm.naxa.naxahotel
adb install -r build/outputs/apk/debug/*.apk
adb install -r build/outputs/apk/androidTest/debug/*.apk
adb logcat -c
phase() {
  local report="$RUNNER_TEMP/receipt-$1"
  adb shell am instrument -w -e class "$pkg.ReceiptRecoveryTest" -e deskPhase "$1" -e expectedReceipt "$2" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$report"
  if ! grep -q '^OK (1 test)' "$report"; then
      grep -E 'Tests run:|Failure|Error|Exception|at cm.naxa' "$report" | head -25 || true
      exit 1
  fi
}
phase write unused
read -r old reference < <(adb logcat -d -s SUITE_RECOVERY:I | sed -nE 's/.*before pid=([0-9]+) ref=([0-9a-f-]{36}).*/\1 \2/p' | tail -1)
test -n "$old" && test -n "$reference"
adb shell am force-stop "$pkg"
! adb shell pidof "$pkg"
phase read "$reference"
new=$(adb logcat -d -s SUITE_RECOVERY:I | sed -nE 's/.*after pid=([0-9]+).*/\1/p' | tail -1)
test -n "$new" && test "$old" != "$new"
python3 - "$RUNNER_TEMP/recovery.sqlite" "$reference" <<'PY'
import sqlite3,sys
db=sqlite3.connect("file:"+sys.argv[1]+"?mode=ro",uri=True)
assert db.execute("SELECT id,state FROM bookings").fetchall()==[(sys.argv[2],"confirmed")]
assert db.execute("SELECT booking,day FROM nights ORDER BY day").fetchall()==[(sys.argv[2],"2027-04-04"),(sys.argv[2],"2027-04-05")]
print("SUITE_PROCESS_RECOVERY_OK distinct processes, fresh sign-in, other agent isolated, one receipt, exactly 2 nights")
PY
