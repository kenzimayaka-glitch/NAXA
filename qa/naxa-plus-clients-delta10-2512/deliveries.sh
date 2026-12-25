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
adb shell wm size 800x2000
adb shell wm density 200
python3 qa/naxa-plus-clients-delta10-2512/deliveries.py >naxa-proof/calls.log &
pid=$!
trap 'kill "$pid" || true' EXIT
adb reverse tcp:3000 tcp:3000
adb shell pm clear "$pkg" | grep Success
fail=0
adb shell am instrument -w -e class cm.naxa.app.DeliveryRead11Test "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee naxa-proof/instrument.log || fail=1
grep '^OK (2 tests)' naxa-proof/instrument.log || fail=1
for id in 015 139; do
  for source in "$id.xml" "$id.png" "$id-menu.png" "$id-detail.xml" "$id-detail.png"; do
    adb exec-out run-as "$pkg" cat "files/$source" > "naxa-proof/$source" || fail=1
    test -s "naxa-proof/$source" || fail=1
  done
done
sort naxa-proof/calls.log | uniq -c
python3 - <<'PY' || fail=1
import hashlib,xml.etree.ElementTree as ET
from pathlib import Path
path=Path('naxa-proof')
identities={l.split()[2] for l in (path/'calls.log').read_text().splitlines() if l.startswith('MATCH ')}
seen=set()
for id in ['015','139']:
    root=ET.parse(path/f'{id}.xml')
    print('text=',id,' | '.join([e.get('text') or e.get('content-desc','') for e in root.iter() if e.get('package')=='cm.naxa.app.alpha4'])[:560])
    blob=(path/f'{id}.png').read_bytes()
    if blob.startswith(b'\x89PNG'):
        seen.add(hashlib.sha256(blob).hexdigest())
print('VERIFIED identities',len(identities),'distinct screens',len(seen))
assert len(identities)==len(seen)==2
calls=(path/'calls.log').read_text()
assert 'FILTER OK' in calls and 'DETAIL OK' in calls and 'FILTER INVALID' not in calls
PY
(cd naxa-proof && sha256sum *.png *.xml > SHA256SUMS)
exit "$fail"
