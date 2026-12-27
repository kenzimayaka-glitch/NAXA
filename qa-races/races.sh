set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb install -t apps/android/naxa-services/build/outputs/apk/debug/naxa-services-debug.apk
adb install -t apps/android/naxa-services/build/outputs/apk/androidTest/debug/naxa-services-debug-androidTest.apk
P=cm.naxa.naxaservices
adb shell am instrument -w -r -e class "$P.AppointmentRaceTest,$P.ChargeReminderRaceTest" "$P.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/races"
grep -F 'OK (10 tests)' "$RUNNER_TEMP/races"
test "$(grep -c '^INSTRUMENTATION_STATUS_CODE: 0' "$RUNNER_TEMP/races")" = 10
! grep -E 'FAILURES!!!|INSTRUMENTATION_FAILED|shortMsg=|^INSTRUMENTATION_STATUS_CODE: -' "$RUNNER_TEMP/races"
