set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA/apps/android/naxa-services/build/outputs/apk"
pkg=cm.naxa.naxaservices
timeout 90 adb install -t "$(find debug -name '*.apk' -print -quit)"
timeout 90 adb install -t "$(find androidTest/debug -name '*.apk' -print -quit)"
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
run_group(){
  local spec="$1" expected="$2"
  echo "START $spec"
  timeout 220 adb shell am instrument -w -r -e nsWorkspaceNavigationProof true -e nsWorkspaceFontScale 1.3 -e class "$pkg.$spec" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/consent.txt" || {
     adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' | head
     adb logcat -d -s AndroidRuntime:E | tail -30
     exit 1
  }
  ! grep -E 'INSTRUMENTATION_STATUS_CODE: -[34]' "$RUNNER_TEMP/consent.txt" || exit 1
  grep -F "$expected" "$RUNNER_TEMP/consent.txt"
}
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
sleep 4
adb shell pm clear "$pkg"
run_group AppointmentBulk3InstrumentedTest 'OK (1 test)'
adb shell pm clear "$pkg"
run_group BriefingPayloadInstrumentedTest 'OK (4 tests)'
adb shell pm clear "$pkg"
run_group CashBulk5InstrumentedTest 'OK (1 test)'
adb shell pm clear "$pkg"
run_group InventoryBulk4InstrumentedTest 'OK (1 test)'
adb shell pm clear "$pkg"
run_group LoginScreenUiInstrumentedTest 'OK (3 tests)'
adb shell pm clear "$pkg"
run_group OutboxMigrationAndOrderingInstrumentedTest 'OK (10 tests)'
adb shell pm clear "$pkg"
run_group WorkspaceJourneyTest 'OK (1 test)'
adb shell pm clear "$pkg"
run_group auth.OfflineSessionVaultInstrumentedTest 'OK (2 tests)'
adb shell pm clear "$pkg"
run_group data.SecureLocalDatabaseInstrumentedTest 'OK (6 tests)'
adb shell settings put system font_scale 1.3
sleep 3
adb shell pm clear "$pkg"
run_group WorkspaceNavigationAccessibilityTest 'OK (1 test)'
