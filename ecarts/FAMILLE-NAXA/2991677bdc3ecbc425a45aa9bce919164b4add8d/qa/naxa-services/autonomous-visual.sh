#!/usr/bin/env bash
set -euo pipefail
pkg=cm.naxa.naxaservices
folder=apps/android/naxa-services/build/outputs/apk
out=autonomous-visual
mkdir -p "$out/public"
git rev-parse HEAD > "$out/commit.txt"
git rev-parse HEAD:apps/android/naxa-services > "$out/source-tree.txt"
adb shell wm size > "$out/device.txt"
adb install -r "$(find "$folder/debug" -name '*.apk' -print -quit)"
adb install -r "$(find "$folder/androidTest/debug" -name '*.apk' -print -quit)"
adb shell svc wifi disable
adb shell svc data disable
public_ok=1
for scale in 1.0 1.5; do
    adb shell pm clear "$pkg" > /dev/null
    adb shell settings put system font_scale "$scale"
    mkdir -p "$out/public/$scale"
    log="$out/public/$scale/instrumentation.log"
    adb shell am instrument -w -r -e class "$pkg.PublicAccessVisualQualificationTest" -e nsPublicVisualCapture true "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$log" || public_ok=0
    grep -Fxq 'OK (1 test)' <(tr -d '\r' < "$log") || public_ok=0
    for route in login recovery; do
        for language in fr en; do
            for theme in light dark; do
                name="$route-$language-$theme.png"
                dst="$out/public/$scale/$name"
                if ! adb exec-out run-as "$pkg" cat "files/public-visual-$name" > "$dst" || ! file "$dst" | grep -Fq 'PNG image data'; then
                    rm -f "$dst"
                    public_ok=0
                fi
            done
        done
    done
done
adb shell settings put system font_scale 1.0
adb shell pm clear "$pkg" > /dev/null
targeted_ok=1
for test in WorkspaceJourneyTest PasswordRotationUiInstrumentedTest RecurringChargesNavigationTest; do
    expected=1
    if [[ "$test" == RecurringChargesNavigationTest ]]; then expected=2; fi
    adb shell pm clear "$pkg" > /dev/null
    log="$out/$test.log"
    adb shell am instrument -w -r -e class "$pkg.$test" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$log" || targeted_ok=0
    grep -Fxq "OK ($expected test$(if [[ $expected != 1 ]]; then printf s; fi))" <(tr -d '\r' < "$log") || targeted_ok=0
done
adb shell pm clear "$pkg" > /dev/null
baseline_ok=1
# Execute a second lane even when one public assertion fails, retaining both sets of evidence.
bash qa/naxa-services/review.sh > "$out/offline-baseline.log" 2>&1 || baseline_ok=0
if [[ -d offline-review ]]; then mv offline-review "$out/offline-baseline"; fi
printf 'public=%s\nheader_password_charges=%s\nbaseline=%s\n' "$public_ok" "$targeted_ok" "$baseline_ok" | tee "$out/results.txt"
[[ "$public_ok" == 1 && "$targeted_ok" == 1 && "$baseline_ok" == 1 ]]
