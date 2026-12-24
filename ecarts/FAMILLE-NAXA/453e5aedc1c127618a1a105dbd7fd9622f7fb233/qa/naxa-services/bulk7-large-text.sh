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

for setting in animator_duration_scale transition_animation_scale window_animation_scale; do
    adb shell settings put global "$setting" 0
    actual=$(adb shell settings get global "$setting" | tr -d '\r')
    [[ "$actual" == 0 || "$actual" == 0.0 ]]
    printf '%s=%s\n' "$setting" "$actual" >> "$out/device.txt"
done
for scale in 2.0; do
    adb shell pm clear "$pkg" | tr -d '\r' | grep -Fxq Success
    adb shell settings put system font_scale "$scale"
    adb shell settings get system font_scale | tr -d '\r' | grep -Fxq "$scale"
    log="$out/interaction-$scale.log"
    if ! adb shell am instrument -w -r \
        -e class "$pkg.WorkspaceNavigationAccessibilityTest" \
        -e nsWorkspaceNavigationProof true -e nsWorkspaceFontScale "$scale" \
        "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$log"; then
        cat "$log"
        exit 1
    fi
    if ! tr -d '\r' < "$log" | grep -Fxq 'OK (1 test)'; then
        cat "$log"
        exit 1
    fi
    adb exec-out run-as "$pkg" cat files/workspace-navigation-proof.txt > "$out/interaction-$scale.txt"
    grep -Fxq "semantics_and_dispatcher_callbacks_verified scale=$scale" "$out/interaction-$scale.txt"
done
printf 'lane=interaction\npassed=1\nscope=semantics_actions_expanded_touch_and_dispatcher_callbacks_200pct_system_animations_zero\n' > "$out/result.txt"
