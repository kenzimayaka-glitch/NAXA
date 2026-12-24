#!/usr/bin/env bash
set -euo pipefail
pkg=cm.naxa.naxaservices
out=header-evidence
mkdir -p "$out"
git rev-parse HEAD > "$out/commit.txt"
adb shell wm size > "$out/device.txt"
root=apps/android/naxa-services/build/outputs/apk
if [[ -n "${NS_RECIPE_APK_DIR:-}" ]]; then
    apk="$NS_RECIPE_APK_DIR/app.apk"
    testapk="$NS_RECIPE_APK_DIR/instrumentation.apk"
else
    apk="$root/debug/naxa-services-debug.apk"
    testapk="$root/androidTest/debug/naxa-services-debug-androidTest.apk"
fi
test -s "$apk"; test -s "$testapk"
sha256sum "$apk" "$testapk" > "$out/APK-SHA256SUMS"
adb install -r "$apk"
adb install -r "$testapk"
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | tr -d '\r' | grep -Fxq enabled
failed=0
for scale in 1.0 1.5; do
    adb shell pm clear "$pkg" | tr -d '\r' | grep -Fxq Success
    adb shell settings put system font_scale "$scale"
    adb shell settings get system font_scale | tr -d '\r' | grep -Fxq "$scale"
    mkdir -p "$out/$scale"
    cutout=standard
    if [[ "$scale" == 1.5 ]]; then
        overlays=$(adb shell cmd overlay list --user 0 | tr -d '\r')
        if grep -Fq com.android.internal.display.cutout.emulation.tall <<< "$overlays"; then
            adb shell cmd overlay enable --user 0 com.android.internal.display.cutout.emulation.tall
            sleep 2
            adb shell cmd overlay list --user 0 | tr -d '\r' > "$out/$scale/overlays.txt"
            grep -Fxq '[x] com.android.internal.display.cutout.emulation.tall' "$out/$scale/overlays.txt"
            cutout=tall
        fi
    fi
    printf 'font_scale=%s\ncutout=%s\n' "$scale" "$cutout" > "$out/$scale/config.txt"
    if ! adb shell am instrument -w -r -e class "$pkg.NativeHeaderVisualTest" -e nsHeaderScale "$scale" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$out/$scale/instrumentation.log"; then
        failed=1
    fi
    if ! grep -Fxq 'OK (1 test)' <(tr -d '\r' < "$out/$scale/instrumentation.log"); then
        tail -60 "$out/$scale/instrumentation.log"
        failed=1
    fi
    if ! adb exec-out run-as "$pkg" cat files/header-geometry.csv > "$out/$scale/geometry.csv"; then failed=1; fi
    for theme in light dark; do
        for view in rest scrolled returned drawer menu; do
            name="header-$theme-$view.png"
            dst="$out/$scale/$name"
            if ! adb exec-out run-as "$pkg" cat "files/$name" > "$dst" || ! file "$dst" | grep -Fq 'PNG image data'; then
                rm -f "$dst"
                printf 'MISSING %s %s\n' "$scale" "$name"
                failed=1
            fi
        done
    done
done
[[ "$failed" == 0 ]]
