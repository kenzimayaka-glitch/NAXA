#!/usr/bin/env bash
set -euo pipefail

pkg=cm.naxa.naxaservices
folder=apps/android/naxa-services/build/outputs/apk
out=visual-evidence
mkdir -p "$out"
git rev-parse HEAD > "$out/commit.txt"
git rev-parse HEAD:apps/android/naxa-services > "$out/source-tree.txt"
adb shell wm size > "$out/device.txt"
if [[ -n "${NS_RECIPE_APK_DIR:-}" ]]; then
    apk="$NS_RECIPE_APK_DIR/app.apk"
    testapk="$NS_RECIPE_APK_DIR/instrumentation.apk"
else
    apk="$folder/debug/naxa-services-debug.apk"
    testapk="$folder/androidTest/debug/naxa-services-debug-androidTest.apk"
fi
test -s "$apk"; test -s "$testapk"
sha256sum "$apk" "$testapk" > "$out/APK-SHA256SUMS"
adb install -r "$apk"
adb install -r "$testapk"
# API 35 protects the AIRPLANE_MODE broadcast; use Android's supported shell service.
adb shell cmd connectivity airplane-mode enable
# Re-disable radios after flight mode, including remembered Wi-Fi state.
adb shell svc wifi disable
adb shell svc data disable
sleep 2
adb shell cmd connectivity airplane-mode | tr -d '\r' | grep -Fxq enabled
adb shell settings get global airplane_mode_on | tr -d '\r' | grep -Fxq 1
export LC_ALL=C
ok=1
diagnostics=emulator-evidence
mkdir -p "$diagnostics"
instrument() {
    local clazz="$1" count="$2" log="$3" ending=
    shift 3
    [[ "$count" == 1 ]] || ending=s
    adb shell am instrument -w -r -e class "$pkg.$clazz" "$@" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$log" || ok=0
    if ! tr -d '\r' < "$log" | grep -Fx "OK ($count test$ending)" > /dev/null; then
        # Preserve the first assertion and failure location, even in a long stack.
        grep -E 'INSTRUMENTATION_STATUS: stack=|^Error in |^java\.lang\.|Test\.kt:[0-9]+' "$log" | head -30 || true
        tail -60 "$log"
        ok=0
    fi
}
capture() {
    local file="$1" dest="$2"
    if ! adb exec-out run-as "$pkg" cat "files/$file" > "$dest" || ! file "$dest" | grep -Fq 'PNG image data'; then
        printf 'MISSING OR INVALID: %s\n' "$file"
        rm -f "$dest"
        ok=0
    fi
}
capture_csv() {
    local file="$1" dest="$2"
    if ! adb exec-out run-as "$pkg" cat "files/$file" > "$dest" || ! test -s "$dest"; then
        printf 'MISSING OR INVALID: %s\n' "$file"
        rm -f "$dest"
        ok=0
    fi
}
matrix_capture() {
    local prefix="$1" name language theme font file
    shift
    for name in "$@"; do
        for language in fr en; do
            for theme in light dark; do
                for font in 100 150; do
                    file="$prefix-$name-$language-$theme-$font.png"
                    capture "$file" "$out/$file"
                done
            done
        done
    done
}
prepare_disposable_launcher() {
    local report="$1" home launcher
    # Recover only the known HOME app on the disposable CI emulator.
    # Keep system dialogs globally enabled, especially NAXA crashes/ANRs.
    if [[ "${GITHUB_ACTIONS:-}" == true ]] &&
        [[ "$(adb shell 'getprop ro.kernel.qemu' | tr -d '\r')" == 1 ]]; then
        home=$(adb shell 'cmd package resolve-activity --brief --user 0 -a android.intent.action.MAIN -c android.intent.category.HOME' |
            tr -d '\r' | tail -n 1)
        printf 'resolved_home=%s\n' "$home" > "$report"
        case "$home" in
            com.google.android.apps.nexuslauncher/*|com.android.launcher3/*)
                launcher="${home%%/*}"
                adb shell "am force-stop --user 0 $launcher" >> "$report"
                printf 'force_stopped=%s\n' "$launcher" >> "$report"
                ;;
        esac
    fi
}
case "${1:-}" in
    public)
        for scale in 1.0 1.5; do
            prepare_disposable_launcher "$diagnostics/launcher-pre-clear-$scale.txt"
            adb shell pm clear "$pkg" | tr -d '\r' | grep -Fxq Success
            adb shell settings put system font_scale "$scale"
            adb shell settings get system font_scale | tr -d '\r' | grep -Fxq "$scale"
            mkdir -p "$out/$scale"
            prepare_disposable_launcher "$diagnostics/launcher-pre-app-$scale.txt"
            instrument PublicAccessVisualQualificationTest 1 "$out/$scale/instrumentation.log" -e nsPublicVisualCapture true
            # Fetch unstable frames exclusively as diagnostics; these never satisfy the PNG gate.
            for route in login recovery; do
                for language in fr en; do
                    for theme in light dark; do
                        name="$route-$language-$theme.png"
                        capture "public-visual-$name" "$out/$scale/$name"
                        if adb shell run-as "$pkg" test -s "files/public-visual-unstable-$name"; then
                            adb exec-out run-as "$pkg" cat "files/public-visual-unstable-$name" > "$diagnostics/$scale-unstable-$name"
                        fi
                    done
                done
            done
            for language in fr en; do
                for theme in light dark; do
                    name="recovery-return-failure-$language-$theme.png"
                    if adb shell run-as "$pkg" test -s "files/public-visual-$name"; then
                        capture "public-visual-$name" "$out/$scale/$name"
                    fi
                done
            done
        done
        ;;
    onboarding)
        adb shell pm clear "$pkg" | tr -d '\r' | grep -Fxq Success
        adb shell settings put system font_scale 1.0
        prepare_disposable_launcher "$out/launcher-preparation.txt"
        instrument OnboardingVisualQualificationTest 4 "$out/instrumentation.log" -e nsOnboardingVisualCapture true
        matrix_capture onboarding-visual change-password activity-setup-promoter activity-setup-staff legal-acceptance legal-terms-dialog legal-privacy-dialog discovery-1 discovery-2 discovery-3 discovery-4
        ;;
    charges)
        for scale in 1.0 1.5; do
            prepare_disposable_launcher "$diagnostics/launcher-pre-clear-$scale.txt"
            adb shell pm clear "$pkg" | tr -d '\r' | grep -Fxq Success
            adb shell settings put system font_scale "$scale"
            adb shell settings get system font_scale | tr -d '\r' | grep -Fxq "$scale"
            mkdir -p "$out/$scale"
            prepare_disposable_launcher "$diagnostics/launcher-pre-app-$scale.txt"
            instrument RecurringChargesVisualQualificationTest 1 "$out/$scale/instrumentation.log" -e nsChargesVisualCapture true -e nsChargesFontScale "$scale"
            for language in fr en; do
                for theme in light dark; do
                    for view in summary frequency empty-history seeded; do
                        name="charges-visual-$language-$theme-$view.png"
                        capture "$name" "$out/$scale/$name"
                    done
                done
            done
        done
        ;;
    protected)
        for scale in 1.0 1.5; do
            prepare_disposable_launcher "$diagnostics/launcher-pre-clear-$scale.txt"
            adb shell pm clear "$pkg" | tr -d '\r' | grep -Fxq Success
            mkdir -p "$out/$scale"
            prepare_disposable_launcher "$out/$scale/launcher-preparation.txt"
            instrument ProtectedDestinationsVisualTest 1 "$out/$scale/instrumentation.log" -e nsProtectedVisualCapture true -e nsProtectedScale "$scale"
            manifest="protected-coverage-$scale.csv"
            capture_csv "$manifest" "$out/$scale/$manifest"
            if [[ ! -s "$out/$scale/$manifest" ]] || ! test "$(wc -l < "$out/$scale/$manifest")" -eq 69; then ok=0; fi
            for route in CUSTOMER_PROMOTIONS NOTIFICATIONS TEAM ORGANIZATION NETWORK SITES WORKSTATIONS SECURITY SETTINGS HELP PROFILE BILLING SUBSCRIPTIONS TAXES TEAM_PERFORMANCE AI_INSIGHTS LIVECHAT; do
                for language in fr en; do
                    for theme in light dark; do
                        name="protected-$route-$language-$theme-$scale.png"
                        capture "$name" "$out/$scale/$name"
                    done
                done
            done
        done
        ;;
    *)
        printf 'Unknown visual lane\n' >&2
        exit 2
        ;;
esac
printf 'lane=%s\npassed=%s\n' "$1" "$ok" | tee "$out/result.txt"
[[ "$ok" == 1 ]]
