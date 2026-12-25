#!/usr/bin/env bash
set -euo pipefail
[[ "$NAXA_BASE_URL" == https://naxa.invalid && "$SUPABASE_URL" == https://replay.invalid ]]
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
adb shell wm size 760x1640
adb shell wm density 200
fail=0
journey(){
  adb shell pm clear "$pkg" | grep Success
  adb shell am instrument -w -e naxaVisualEvidence guest -e joblyTargets "$NAXA_JOBLY_TARGETS" -e class "cm.naxa.app.$1" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "naxa-proof/$2.log" || fail=1
  grep -E '^OK \([1-9][0-9]* tests?\)' "naxa-proof/$2.log" || fail=1
}
shot(){
  adb exec-out run-as "$pkg" cat "files/$1.png" > "naxa-proof/$2.png" || fail=1
  if file "naxa-proof/$2.png" | grep 'PNG image data'; then
    sha256sum "naxa-proof/$2.png" | tee -a naxa-proof/SHA256SUMS
  else
    rm -f "naxa-proof/$2.png"
    fail=1
  fi
}
collect(){
journey "$1" "$1"
adb exec-out run-as "$pkg" cat files/surfaces.tsv > naxa-proof/partial.tsv
while IFS=$'\t' read -r id state title role result; do
  echo "$id | $state | $title | $role | $result"
  if [[ "$result" == OK ]]; then shot "surface-$id" "$id-$state"; adb exec-out run-as "$pkg" cat "files/surface-$id.xml" > "naxa-proof/$id.xml"; else fail=1; fi
done < naxa-proof/partial.tsv
cat naxa-proof/partial.tsv >> naxa-proof/surfaces.tsv
}
collect DeltaSurfaceTest
if [[ -n "${SECOND:-}" ]]; then
  NAXA_JOBLY_TARGETS="$SECOND"
  collect DeltaActionsTest
fi
rm naxa-proof/partial.tsv
test -s naxa-proof/SHA256SUMS
python3 - <<'PY'
from pathlib import Path
from collections import defaultdict
import csv,hashlib,xml.etree.ElementTree as E
d=Path('naxa-proof')
target={row['ID']:row for row in csv.DictReader(open('integration/bouclage-25/visuel-01.csv'))}
seen=defaultdict(list)
for line in (d/'surfaces.tsv').read_text().splitlines():
    i,state,title,role,result=line.split('\t')
    assert target[i]['historique'].startswith('Aucune') and target[i]['etat']=='Non ciblée'
    if result!='OK':continue
    xml=E.parse(d/(i+'.xml'))
    assert any(x.get('package')=='cm.naxa.app.alpha4' for x in xml.iter())
    image=(d/(i+'-'+state+'.png')).read_bytes()
    seen[hashlib.sha256(image).hexdigest()].append(i)
print('Distinct',len(seen),'duplicates',[v for v in seen.values() if len(v)>1])
PY
exit "$fail"
