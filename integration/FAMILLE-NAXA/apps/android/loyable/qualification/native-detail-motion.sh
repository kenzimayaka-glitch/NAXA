#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
evidence=build/detail-motion-proof
mkdir -p "$evidence"
# Match the API 35 SystemUI runner where the sibling native gesture has been proven.
# Configure the disposable device before installing and launching either APK.
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | tr -d '\r' | grep -Fxq enabled
adb shell cmd overlay enable-exclusive --user 0 --category com.android.internal.systemui.navbar.gestural
for attempt in {1..20}; do
  mode="$(adb shell settings get secure navigation_mode | tr -d '\r')"
  [ "$mode" = 2 ] && break
  sleep 1
done
test "$mode" = 2
adb shell settings put global enable_back_animation 1
back="$(adb shell settings get global enable_back_animation | tr -d '\r')"
test "$back" = 1
{
  adb shell wm size
  adb shell wm density
  adb shell getprop ro.build.version.sdk
  printf 'navigation_mode=%s\npredictive_back_animations=%s\n' "$mode" "$back"
} > "$evidence/gesture-device.txt"
adb install -r build/outputs/apk/debug/loyable-debug.apk
adb install -r "$(find build/outputs/apk/androidTest/debug -maxdepth 1 -name '*.apk' -size +0 -print -quit)"
for enabled in true false; do
  if [ "$enabled" = true ]; then scale=0; else scale=1; fi
  adb shell settings put global animator_duration_scale "$scale"
  adb shell am force-stop cm.naxa.loyable
  adb shell am instrument -w -e loyable_reduce "$enabled" -e class cm.naxa.loyable.LivingDetailMotionProofTest cm.naxa.loyable.test/androidx.test.runner.AndroidJUnitRunner | tee "$evidence/reduced-$enabled.log"
  grep -Eq 'OK \(1 test\)' "$evidence/reduced-$enabled.log"
  adb exec-out run-as cm.naxa.loyable cat files/loyable-detail-motion.png > "$evidence/reduced-$enabled.png"
  test -s "$evidence/reduced-$enabled.png"
done

# Keep HOME/Quickstep running: gesture routing is part of the proof.
adb shell am force-stop cm.naxa.loyable
if timeout 100s adb shell am instrument -w -e class cm.naxa.loyable.LivingPhotoEdgeBackTest cm.naxa.loyable.test/androidx.test.runner.AndroidJUnitRunner | tee "$evidence/photo-edge-gesture.log"; then rc=0; else rc=$?; fi
for phase in detail held return; do
  if adb shell run-as cm.naxa.loyable test -s "files/loyable-photo-$phase.png"; then
    adb exec-out run-as cm.naxa.loyable cat "files/loyable-photo-$phase.png" > "$evidence/photo-$phase.png"
  fi
done
for phase in control before held; do
  if adb shell run-as cm.naxa.loyable test -s "files/loyable-photo-window-$phase.txt"; then
    adb exec-out run-as cm.naxa.loyable cat "files/loyable-photo-window-$phase.txt" > "$evidence/photo-window-$phase.txt"
  fi
done
adb shell logcat -d -s LoyablePhotoQA > "$evidence/photo-phases.log" || true
adb shell dumpsys window | grep -iE 'currentfocus|focusedapp|backnavigation|backanimation|backinvoked|backgesture' > "$evidence/photo-window-diagnostics.txt" || true
adb shell dumpsys activity service com.android.systemui/.SystemUIService | grep -B5 -A45 -iE "EdgeBackGestureHandler:|OverviewProxyService|NavigationBarController:" > "$evidence/photo-gestural-systemui.txt" || true
adb shell logcat -d -s BackNavigationController BackAnimationController EdgeBackGestureHandler WindowOnBackDispatcher > "$evidence/photo-system-back.log" || true
test "$rc" = 0
grep -Eq 'OK \(1 test\)' "$evidence/photo-edge-gesture.log"
for phase in detail held return; do test -s "$evidence/photo-$phase.png"; done
