#!/usr/bin/env bash
set -euo pipefail
apk=rh-tested.apk
adb install --no-streaming "$apk"
adb shell am start -W -n cm.naxa.rh/.MainActivity
for ((i=0; i<8; i++)); do
  adb shell uiautomator dump /sdcard/rh-window.xml >/dev/null || true
  if adb pull /sdcard/rh-window.xml rh-window.xml >/dev/null 2>&1 \
    && grep -Eq 'Staff directory|Annuaire du personnel' rh-window.xml; then
    break
  fi
  sleep 1
done
python3 - <<'PY'
from xml.etree import ElementTree as ET
root=ET.parse('rh-window.xml')
app_nodes=[node for node in root.iter('node') if node.get('package')=='cm.naxa.rh']
values={node.get('text') for node in app_nodes}
english={'Staff directory','This version is not connected to your organisation.'}
french={'Annuaire du personnel','Cette version n’est pas connectée à votre organisation.'}
assert english <= values or french <= values, sorted(x for x in values if x)
assert not any(node.get('clickable')=='true' for node in app_nodes)
print("NAXA_RH_OFFLINE_ENTRY_PASS")
PY
echo "Check active RH process"
rh_pid=""
for ((i=0; i<8; i++)); do
  rh_pid="$(adb shell pidof cm.naxa.rh 2>/dev/null | tr -d '\r' || true)"
  if [[ -z "$rh_pid" ]]; then
    rh_pid="$(adb shell ps -A | tr -d '\r' | awk '$NF == "cm.naxa.rh" {print $2; exit}')"
  fi
  [[ -z "$rh_pid" ]] || break
  sleep 1
done
if [[ -z "$rh_pid" ]]; then
  echo "RH process is not active after the UI check" >&2
  adb logcat -d -t 140 -s AndroidRuntime:E ActivityManager:W >&2
  exit 1
fi
echo "RH process active; locating the unique test APK"
mapfile -t test_apks < <(find apps/android/naxa-rh/build/outputs/apk -type f -path '*/androidTest/*' -name '*.apk' | sort)
if [[ "${#test_apks[@]}" -ne 1 ]]; then
  find apps/android/naxa-rh/build/outputs/apk -type f -print >&2
  echo "Expected exactly one instrumentation APK, found ${#test_apks[@]}" >&2
  exit 1
fi
adb install --no-streaming "${test_apks[0]}"
adb shell cmd package list instrumentation | tr -d '\r' | grep -F 'instrumentation:cm.naxa.rh.test/androidx.test.runner.AndroidJUnitRunner (target=cm.naxa.rh)'
adb shell am instrument -w -r -e class cm.naxa.rh.HrDirectoryScreenTest \
  cm.naxa.rh.test/androidx.test.runner.AndroidJUnitRunner | tee rh-instrumentation.txt
grep -F 'OK (2 tests)' rh-instrumentation.txt

echo 'Verify native launcher reentry after Android Back'
adb shell am start -W -n cm.naxa.rh/.MainActivity
adb shell input keyevent KEYCODE_BACK
left_app=0
for attempt in 1 2 3 4 5; do
  adb shell uiautomator dump /sdcard/rh-window-after-back.xml >/dev/null
  adb pull /sdcard/rh-window-after-back.xml rh-window-after-back.xml >/dev/null
  if ! grep -Fq 'package="cm.naxa.rh"' rh-window-after-back.xml; then
    left_app=1
    break
  fi
  sleep 1
done
test "$left_app" = 1
adb shell am start -W -n cm.naxa.rh/.MainActivity | tee rh-reentry-launch.txt
grep -F 'Status: ok' rh-reentry-launch.txt
adb shell uiautomator dump /sdcard/rh-window-reentry.xml >/dev/null
adb pull /sdcard/rh-window-reentry.xml rh-window-reentry.xml >/dev/null
python3 - <<'PY'
from xml.etree import ElementTree as ET
nodes = [n for n in ET.parse('rh-window-reentry.xml').iter('node') if n.get('package') == 'cm.naxa.rh']
values = {n.get('text') for n in nodes}
assert {'Staff directory', 'This version is not connected to your organisation.'} <= values or {'Annuaire du personnel', 'Cette version n’est pas connectée à votre organisation.'} <= values
assert not any(n.get('clickable') == 'true' for n in nodes)
print('NAXA_RH_NATIVE_BACK_AND_REENTRY_PASS')
PY
adb exec-out screencap -p > rh-native-reentry.png
test -s rh-native-reentry.png

echo 'Start the same disconnected screen at 200% system font scale'
saved_scale="$(adb shell settings get system font_scale | tr -d '\r')"
restore_scale() {
  if [[ "$saved_scale" == "null" || -z "$saved_scale" ]]; then
    adb shell settings delete system font_scale >/dev/null
  else
    adb shell settings put system font_scale "$saved_scale"
  fi
}
trap restore_scale EXIT
adb shell settings put system font_scale 2.0
adb shell am force-stop cm.naxa.rh
adb shell am start -W -n cm.naxa.rh/.MainActivity | tee rh-large-launch.txt
grep -F 'Status: ok' rh-large-launch.txt
adb shell uiautomator dump /sdcard/rh-window-large.xml >/dev/null
adb pull /sdcard/rh-window-large.xml rh-window-large.xml >/dev/null
python3 - <<'PY'
from xml.etree import ElementTree as ET
import re
root = ET.parse('rh-window-large.xml')
nodes = [n for n in root.iter('node') if n.get('package') == 'cm.naxa.rh']
for texts in (
    ('Staff directory', 'This version is not connected to your organisation.'),
    ('Annuaire du personnel', 'Cette version n’est pas connectée à votre organisation.'),
):
    matching = [next((n for n in nodes if n.get('text') == t), None) for t in texts]
    if all(n is not None for n in matching):
        boxes = [list(map(int, re.findall(r'\d+', n.get('bounds', '')))) for n in matching]
        assert all(len(b) == 4 and b[2] > b[0] and b[3] > b[1] for b in boxes), boxes
        assert boxes[0][3] <= boxes[1][1], boxes
        assert not any(n.get('clickable') == 'true' for n in nodes)
        break
else:
    raise AssertionError('Large-font title or disconnected message absent')
print("NAXA_RH_LARGE_FONT_ACCESSIBILITY_LAYOUT_PASS")
PY

adb exec-out screencap -p > rh-native-large.png
test -s rh-native-large.png
