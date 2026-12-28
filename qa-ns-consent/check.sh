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
  timeout 140 adb shell am instrument -w -r -e class "$pkg.$spec" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/consent.txt" || {
     adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' | head
     adb logcat -d -s AndroidRuntime:E | tail -30
     exit 1
  }
  grep -F "$expected" "$RUNNER_TEMP/consent.txt"
}
run_group PushTokenRegistryInstrumentedTest 'OK (3 tests)'
run_group OnboardingVisualQualificationTest#legalAcceptancePendingAndDocumentsAvailable 'OK (1 test)'
run_group LegalEditionUiTest#persistedConsentRemainsLockedOnResume 'OK (1 test)'
run_group LegalEditionUiTest#unrelatedMemberCannotInheritReading 'OK (1 test)'
run_group LegalEditionUiTest#explicitChoiceResetsAndCommitsOnlyDisplayedLanguage 'OK (1 test)'
run_group LegalEditionUiTest#fulfuldeIsReadOnly 'OK (1 test)'
