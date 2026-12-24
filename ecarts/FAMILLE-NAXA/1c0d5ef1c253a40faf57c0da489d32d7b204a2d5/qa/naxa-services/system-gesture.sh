#!/usr/bin/env bash
set -euo pipefail

pkg=cm.naxa.naxaservices
out=visual-evidence
apk_dir=${NS_RECIPE_APK_DIR:?The shared recipe APK directory is mandatory}
mkdir -p "$out"
git rev-parse HEAD > "$out/commit.txt"
test "$(cat "$apk_dir/commit.txt")" = "$(cat "$out/commit.txt")"
(cd "$apk_dir" && sha256sum --check SHA256SUMS) > "$out/apk-verification.txt"
adb shell wm size > "$out/device.txt"
adb shell getprop ro.build.version.sdk >> "$out/device.txt"
adb install -r "$apk_dir/app.apk"
adb install -r "$apk_dir/instrumentation.apk"
adb shell pm clear "$pkg" | tr -d '\r' | grep -Fxq Success
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | tr -d '\r' | grep -Fxq enabled
adb shell settings put system font_scale 1.0

overlay=com.android.internal.systemui.navbar.gestural
adb shell cmd overlay enable-exclusive --user 0 --category "$overlay"
for retry in {1..20}; do
    mode=$(adb shell settings get secure navigation_mode | tr -d '\r')
    [[ "$mode" == 2 ]] && break
    sleep 1
done
printf 'navigation_mode=%s\n' "$mode" | tee -a "$out/device.txt"
test "$mode" == 2

# The QA system image can report gesture mode while its BackAnimation toggle is off.
# Explicitly set the Android system gate; this never changes product or test assertions.
back_animations_before=$(adb shell settings get global enable_back_animation | tr -d '\r')
adb shell settings put global enable_back_animation 1
back_animations_after=$(adb shell settings get global enable_back_animation | tr -d '\r')
printf 'predictive_back_animations_before=%s\npredictive_back_animations_after=%s\n' \
    "$back_animations_before" "$back_animations_after" | tee -a "$out/device.txt"
test "$back_animations_after" == 1

mp4=/data/local/tmp/naxa-services-system-gesture.mp4
pid=$(adb shell "screenrecord --time-limit 120 '$mp4' >/data/local/tmp/ns-gesture-record.log 2>&1 & echo \$!" | tr -d '\r')
[[ "$pid" =~ ^[0-9]+$ ]]
cleanup() {
    adb shell kill -2 "$pid" >/dev/null 2>&1 || true
    sleep 2
    adb pull "$mp4" "$out/system-gesture.mp4" || true
}
trap cleanup EXIT
log="$out/system-gesture-instrumentation.log"
ok=0
if timeout 90s adb shell am instrument -w -r \
    -e class "$pkg.WorkspaceSystemGestureTest" \
    -e nsWorkspaceSystemGestureProof true -e nsWorkspaceFontScale 1.0 \
    "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$log"; then
    if tr -d '\r' < "$log" | grep -Fxq 'OK (1 test)' && \
        adb exec-out run-as "$pkg" cat files/workspace-system-gesture-proof.txt > "$out/system-gesture-proof.txt" && \
        grep -Fxq os_edge_touch_progress_cancel_commit_verified "$out/system-gesture-proof.txt"; then
        ok=1
    fi
fi
cat "$log"
for phase in baseline held-first held; do
    if adb shell run-as "$pkg" test -s "files/back-$phase.png"; then
        adb exec-out run-as "$pkg" cat "files/back-$phase.png" > "$out/back-$phase.png"
    fi
done
{
    adb shell settings get global animator_duration_scale
    adb shell settings get global transition_animation_scale
    adb shell settings get global window_animation_scale
    adb shell settings get global enable_back_animation
    adb shell dumpsys window | grep -iE 'backnavigation|backanimation|backinvoked|backgesture' || true
    adb logcat -d -s NsBackQATrace BackNavigationController BackAnimationController EdgeBackGestureHandler OnBackInvokedCallback WindowOnBackDispatcher | tail -400 || true
    adb logcat -d -s System.out | grep -F NS_BACK_ || true
} > "$out/android-back-diagnostics.txt"
cleanup
trap - EXIT
file "$out/system-gesture.mp4" | tee "$out/video-type.txt"
grep -Eiq '(ISO Media|MP4)' "$out/video-type.txt"
test "$(wc -c < "$out/system-gesture.mp4")" -gt 10000
printf 'lane=system-gesture\npassed=%s\n' "$ok" | tee "$out/result.txt"
[[ "$ok" == 1 ]]
