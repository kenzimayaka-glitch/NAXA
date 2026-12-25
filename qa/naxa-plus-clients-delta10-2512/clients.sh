#!/usr/bin/env bash
set -euo pipefail
[[ "$NAXA_BASE_URL" == http://127.0.0.1:3000 && "$SUPABASE_URL" == http://127.0.0.1:3000 ]]
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
mkdir -p naxa-proof
pkg=cm.naxa.app.alpha4
adb shell svc wifi disable
adb shell svc data disable
adb install -t integration/NAXA/android/app/build/outputs/apk/debug/app-debug.apk
adb install -t integration/NAXA/android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell input keyevent KEYCODE_WAKEUP
adb shell settings put system screen_off_timeout 1800000
adb shell wm dismiss-keyguard
adb shell settings put secure show_ime_with_hard_keyboard 0
adb shell wm size 800x1600
adb shell wm density 200
python3 qa/naxa-plus-clients-delta10-2512/service.py >naxa-proof/calls.log &
pid=$!
trap 'kill "$pid" || true' EXIT
adb reverse tcp:3000 tcp:3000
adb shell pm clear "$pkg" | grep Success
fail=0
adb shell am instrument -w -e class cm.naxa.app.ActiveClientDelta10Test "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee naxa-proof/instrument.log || fail=1
grep '^OK (3 tests)' naxa-proof/instrument.log || fail=1
for source in 076.xml 076.png 163.xml 163.png scope.tsv; do
  adb exec-out run-as "$pkg" cat "files/$source" > "naxa-proof/$source" || fail=1
  test -s "naxa-proof/$source" || fail=1
done
sort naxa-proof/calls.log | uniq -c
grep '^MATCH offer' naxa-proof/calls.log || fail=1
python3 - <<'PY' || fail=1
import csv,xml.etree.ElementTree as ET
from pathlib import Path
path=Path('naxa-proof')
for id in ['076','163']:
    root=ET.parse(path/f'{id}.xml')
    print('text=',id,' | '.join([e.get('text','') for e in root.iter() if e.get('package')=='cm.naxa.app.alpha4' and e.get('text')])[:370])
    assert (path/f'{id}.png').read_bytes().startswith(b'\x89PNG')
with (path/'scope.tsv').open() as f:
    rows=list(csv.DictReader(f,delimiter='\t'))
    assert len(rows)==243 and all(r['actual']==r['expected'] for r in rows)
    print('VERIFIED',len(rows),'permissions',sum(r['actual']=='true' for r in rows))
PY
(cd naxa-proof && sha256sum *.png *.xml *.tsv > SHA256SUMS)
exit "$fail"
