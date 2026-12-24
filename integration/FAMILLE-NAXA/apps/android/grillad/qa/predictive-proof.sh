#!/usr/bin/env bash
set -euo pipefail
mkdir -p ui-review
apk=apps/android/grillad/build/outputs/apk
app=$apk/debug/grillad-debug.apk
instrumentation=$apk/androidTest/debug/grillad-debug-androidTest.apk
pkg=cm.naxa.grillad
git rev-parse HEAD > ui-review/candidate.txt
sha256sum "$app" "$instrumentation" >> ui-review/candidate.txt
adb install -r "$app"
adb install -r -t "$instrumentation"
adb shell wm size >> ui-review/candidate.txt
adb shell getprop ro.build.version.sdk >> ui-review/candidate.txt
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell settings put system font_scale 1.0
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell svc power stayon true
# The painted fixture checks a fixed light-mode RGB; make the emulator state explicit.
adb shell cmd uimode night no
adb shell cmd uimode night | tr -d '\r' | tee -a ui-review/candidate.txt | grep -iq 'night mode: no'
adb shell cmd overlay enable-exclusive --user 0 --category com.android.internal.systemui.navbar.gestural
for retry in {1..20}; do
  mode=$(adb shell settings get secure navigation_mode | tr -d '\r')
  [[ "$mode" == 2 ]] && break
  sleep 1
done
test "$mode" == 2
adb shell settings put global enable_back_animation 1
test "$(adb shell settings get global enable_back_animation | tr -d '\r')" == 1
set +e
timeout 120s adb shell am instrument -w -r -e class "$pkg.GrilladPredictiveBackInstrumentedTest" -e grilladPredictiveGesture true "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tr -d '\r' | tee ui-review/instrumentation.txt
code=${PIPESTATUS[0]}
set -e
for phase in baseline baseline-diagnostic held-first held held-diagnostic; do
  if adb shell run-as "$pkg" test -s "files/grillad-back-$phase.png"; then
    adb exec-out run-as "$pkg" cat "files/grillad-back-$phase.png" > "ui-review/back-$phase.png"
  fi
done
test "$code" == 0
grep -Fxq 'OK (1 test)' ui-review/instrumentation.txt
adb exec-out run-as "$pkg" cat files/grillad-predictive-proof.txt > ui-review/proof.txt
grep -Fxq grillad_os_predictive_preview_cancel_commit_verified ui-review/proof.txt
for phase in baseline held-first held; do test -s "ui-review/back-$phase.png"; done
