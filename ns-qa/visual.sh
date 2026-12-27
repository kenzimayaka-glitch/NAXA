set -eu
cd "$GITHUB_WORKSPACE"
python - <<'PY'
import glob,xml.etree.ElementTree as E
suites=[E.parse(f).getroot() for f in glob.glob("integration/FAMILLE-NAXA/apps/android/naxa-services/build/test-results/testDebugUnitTest/TEST-*.xml")]
print('UNIT TOTAL', {k:sum(int(s.get(k,0)) for s in suites) for k in ['tests','failures','errors','skipped']})
assert suites
PY
cd integration/FAMILLE-NAXA
P=cm.naxa.naxaservices
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode enable || true
adb shell settings put system font_scale 1.0
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb install -t apps/android/naxa-services/build/outputs/apk/debug/naxa-services-debug.apk
adb install -t apps/android/naxa-services/build/outputs/apk/androidTest/debug/naxa-services-debug-androidTest.apk
mkdir -p /tmp/evidence
fails=0
checkgroup(){
  label=$1
  shift
  adb shell am force-stop "$P"
  adb shell am instrument -w "$@" "$P.test/androidx.test.runner.AndroidJUnitRunner" | tee "/tmp/$label.log"
  grep -Eq 'OK \([1-9][0-9]* tests?\)' "/tmp/$label.log" || fails=1
  adb exec-out run-as "$P" tar -cf - files 2>/dev/null | tar -xf - -C /tmp/evidence --wildcards '*.png' '*.csv' 2>/dev/null || true
}
checkgroup login -e nsPublicVisualCapture true -e class "$P.PublicAccessVisualQualificationTest"
checkgroup work -e nsCapture true -e class "$P.WorkspaceUiTest,$P.WorkspaceJourneyTest,$P.LoginScreenUiInstrumentedTest"
checkgroup protected -e nsProtectedVisualCapture true -e nsProtectedScale 1.0 -e class "$P.ProtectedDestinationsVisualTest"
checkgroup onboard -e nsOnboardingVisualCapture true -e class "$P.OnboardingVisualQualificationTest"
checkgroup charges -e nsChargesFontScale 1.0 -e nsChargesVisualCapture true -e class "$P.RecurringChargesVisualQualificationTest"
checkgroup nav -e nsWorkspaceNavigationProof true -e nsWorkspaceFontScale 1.0 -e class "$P.WorkspaceNavigationAccessibilityTest"
adb shell settings put system font_scale 1.5
sleep 2
checkgroup navlarge -e nsWorkspaceNavigationProof true -e nsWorkspaceFontScale 1.5 -e class "$P.WorkspaceNavigationAccessibilityTest"
checkgroup chargeslarge -e nsChargesFontScale 1.5 -e nsChargesVisualCapture true -e class "$P.RecurringChargesVisualQualificationTest"
python "$GITHUB_WORKSPACE/ns-qa/frames.py"
exit "$fails"
