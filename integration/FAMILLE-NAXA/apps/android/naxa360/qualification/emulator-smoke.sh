#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/qualification
apk="$(find build/outputs/apk/debug -maxdepth 1 -name '*-debug.apk' -size +0 -print -quit)"
test -n "$apk"
adb install -r "$apk"
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell am start -W -n 'cm.naxa.naxa360.nativeqa/cm.naxa.naxa360.MainActivity'
for attempt in $(seq 1 10); do
  adb shell rm -f /sdcard/naxa-native-qa.xml
  if ! adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -F 'cm.naxa.naxa360.nativeqa/' >/dev/null; then
    adb shell am start -W -n 'cm.naxa.naxa360.nativeqa/cm.naxa.naxa360.MainActivity' >/dev/null
    sleep 1
    continue
  fi
  adb shell uiautomator dump /sdcard/naxa-native-qa.xml >/dev/null || true
  adb exec-out cat /sdcard/naxa-native-qa.xml > build/qualification/native-window.xml 2>/dev/null || true
  if python3 - <<'PY'
import xml.etree.ElementTree as ET
root = ET.parse('build/qualification/native-window.xml').getroot()
native_nodes = [node for node in root.iter('node') if node.get('package') == 'cm.naxa.naxa360.nativeqa']
text = [node.get('text', '') for node in native_nodes]
assert any('Indicateurs' == s for s in text), text
assert any('Aucun indicateur' in s for s in text), text
assert not any('WebView' in (node.get('class') or '') for node in native_nodes)
PY
  then
    echo 'NAXA360_NATIVE_LAUNCH_FAIL_CLOSED_PASS'
    # Preserve the existing screen proof before testing the real Android Back key.
    adb exec-out screencap -p > build/qualification/native-entry.png
    adb shell input keyevent KEYCODE_BACK
    exited=false
    for back_attempt in 1 2 3 4; do
      adb shell rm -f /sdcard/naxa-native-back.xml
      if adb shell uiautomator dump /sdcard/naxa-native-back.xml >/dev/null &&
         adb exec-out cat /sdcard/naxa-native-back.xml > build/qualification/native-window-after-back.xml &&
         python3 - <<'BACK_PY'
import xml.etree.ElementTree as ET
nodes = list(ET.parse('build/qualification/native-window-after-back.xml').getroot().iter('node'))
assert nodes and any(node.get('package') for node in nodes)
assert not any(node.get('package') == 'cm.naxa.naxa360.nativeqa' for node in nodes)
BACK_PY
      then exited=true; break; fi
      sleep 1
    done
    test "$exited" = true
    adb shell am start -W -n 'cm.naxa.naxa360.nativeqa/cm.naxa.naxa360.MainActivity'
    reopened=false
    for open_attempt in 1 2 3 4; do
      adb shell rm -f /sdcard/naxa-native-reopened.xml
      if adb shell uiautomator dump /sdcard/naxa-native-reopened.xml >/dev/null &&
         adb exec-out cat /sdcard/naxa-native-reopened.xml > build/qualification/native-window-reopened.xml &&
         python3 - <<'OPEN_PY'
import xml.etree.ElementTree as ET
def inspect(path):
    nodes = list(ET.parse(path).getroot().iter('node'))
    return {
        (node.get('text') or '', node.get('content-desc') or '')
        for node in nodes if node.get('package') == 'cm.naxa.naxa360.nativeqa'
        and (node.get('text') or node.get('content-desc'))
    }
before = inspect('build/qualification/native-window.xml')
after = inspect('build/qualification/native-window-reopened.xml')
assert before and before == after, (before, after)
OPEN_PY
      then reopened=true; break; fi
      sleep 1
    done
    test "$reopened" = true
    adb exec-out screencap -p > build/qualification/native-reopened.png
    python3 - <<'PNG_PY'
from pathlib import Path
for name in ('native-entry.png','native-reopened.png'):
    data = Path('build/qualification', name).read_bytes()
    assert data.startswith(b'\x89PNG\r\n\x1a\n') and len(data)>1024, name
PNG_PY
    echo 'NAXA360_NATIVE_SYSTEM_BACK_AND_ENTRY_REOPEN_PASS'
    instrumentation="$(find build/outputs/apk/androidTest/debug -maxdepth 1 -name '*.apk' -size +0 -print -quit)"
    test -n "$instrumentation"
    adb install -r "$instrumentation"
    adb shell am instrument -w -e class 'cm.naxa.naxa360.ReadScreenFixtureTest' 'cm.naxa.naxa360.nativeqa.test/androidx.test.runner.AndroidJUnitRunner' | tee build/qualification/native-fixture.log
    grep -Eq 'OK \(3 tests\)' build/qualification/native-fixture.log
    adb shell cmd uimode night yes
    adb shell settings put system font_scale 1.5
    adb shell am force-stop 'cm.naxa.naxa360.nativeqa'
    adb shell am start -W -n 'cm.naxa.naxa360.nativeqa/cm.naxa.naxa360.MainActivity'
    compared=false
    for theme_attempt in $(seq 1 8); do
      adb shell rm -f /sdcard/naxa-native-themed.xml
      if adb shell uiautomator dump /sdcard/naxa-native-themed.xml >/dev/null &&
         adb exec-out cat /sdcard/naxa-native-themed.xml > build/qualification/native-dark-large.xml &&
         python3 - <<'THEME_PY'
from pathlib import Path
import xml.etree.ElementTree as ET
def labels(path):
    return {n.get('text') for n in ET.parse(path).getroot().iter('node')
            if n.get('package') == 'cm.naxa.naxa360.nativeqa' and n.get('text')}
baseline = labels('build/qualification/native-window.xml')
assert baseline and baseline == labels('build/qualification/native-dark-large.xml')
THEME_PY
      then compared=true; break; fi
      sleep 1
    done
    test "$compared" = true
    test "$(adb shell settings get system font_scale | tr -d '\r')" = 1.5
    adb exec-out screencap -p > build/qualification/native-dark-large.png
    python3 - <<'THEME_PNG'
from pathlib import Path
p = Path('build/qualification/native-dark-large.png').read_bytes()
assert p.startswith(b'\x89PNG\r\n\x1a\n') and len(p)>1024
assert p != Path('build/qualification/native-entry.png').read_bytes()
THEME_PNG
    exit 0
  fi
  sleep 1
done
exit 1
