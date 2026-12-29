#!/bin/bash
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$1"
adb shell svc wifi disable
adb shell svc data disable
adb shell wm size 720x1280
adb shell wm density 320
adb shell settings put secure show_ime_with_hard_keyboard 1
adb shell settings get secure default_input_method
adb install -t services.apk
adb install -t probe.apk
adb logcat -c
p=cm.naxa.naxaservices
timeout 155 adb shell am instrument -w -r -e class "$p.ServicesExtraTest" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$RUNNER_TEMP/result" || true
adb logcat -d -s NsProof:I '*:S'
grep -E '^(OK \(|FAILURES|Tests run|INSTRUMENTATION_CODE|INSTRUMENTATION_RESULT: shortMsg|INSTRUMENTATION_STATUS: stack=|[[:space:]]*at cm.naxa.naxaservices.ServicesExtraTest\.)' "$RUNNER_TEMP/result" | cut -c1-164 || true
grep -q 'OK (2 tests)' "$RUNNER_TEMP/result"
