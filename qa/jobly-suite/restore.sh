set -euo pipefail
trap 'adb shell dumpsys window windows | grep -E "mCurrentFocus|mFocusedApp|mObscuringWindow" | head -8 || true' EXIT
adb wait-for-device
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put secure show_ime_with_hard_keyboard 0
adb shell input keyevent KEYCODE_HOME
adb shell am wait-for-broadcast-idle
adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' || true
gradle --no-daemon --configure-on-demand -Pandroid.useAndroidX=true ":${APP}:connectedDebugAndroidTest" "-Pandroid.testInstrumentationRunnerArguments.class=${FOCUS}"
python3 - <<'PY'
import os, glob, xml.etree.ElementTree as E
cases=[case for f in glob.glob('apps/android/naxa-hotel/build/outputs/androidTest-results/connected/**/*.xml',recursive=True) for case in E.parse(f).iter('testcase')]
assert len(cases)==1
case=cases[0]
assert case.get('classname')+'#'+case.get('name')==os.environ['FOCUS']
assert not any(case.find(x) is not None for x in ['error','skipped','failure'])
print('PASS',case.get('name'),case.get('time'))
PY
