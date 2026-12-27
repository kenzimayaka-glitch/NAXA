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
  echo "RUNNING $label"
  adb shell am force-stop "$P"
  adb shell am instrument -w "$@" "$P.test/androidx.test.runner.AndroidJUnitRunner" | tee "/tmp/$label.log"
  grep -Eq 'OK \([1-9][0-9]* tests?\)' "/tmp/$label.log" || fails=1
}
checkgroup login -e nsPublicVisualCapture true -e class "$P.PublicAccessVisualQualificationTest"
checkgroup work -e nsCapture true -e class "$P.WorkspaceUiTest,$P.WorkspaceJourneyTest,$P.LoginScreenUiInstrumentedTest"
checkgroup operations -e class "$P.AppointmentBulk3InstrumentedTest,$P.AttendanceProofJournalInstrumentedTest,$P.BriefingPayloadInstrumentedTest,$P.CashBulk5InstrumentedTest,$P.CommissionReconciliationInstrumentedTest,$P.CommissionSettingsUiInstrumentedTest,$P.InventoryBulk4InstrumentedTest,$P.LocalAccessPinManagerInstrumentedTest,$P.OutboxMigrationAndOrderingInstrumentedTest,$P.PasswordRotationUiInstrumentedTest,$P.PushTokenRegistryInstrumentedTest,$P.RecurringChargesNavigationTest"
checkgroup header -e nsHeaderScale 1.0 -e class "$P.NativeHeaderVisualTest"
checkgroup protected -e nsProtectedVisualCapture true -e nsProtectedScale 1.0 -e class "$P.ProtectedDestinationsVisualTest"
checkgroup onboard -e nsOnboardingVisualCapture true -e class "$P.OnboardingVisualQualificationTest"
checkgroup charges -e nsChargesFontScale 1.0 -e nsChargesVisualCapture true -e class "$P.RecurringChargesVisualQualificationTest"
checkgroup nav -e nsWorkspaceNavigationProof true -e nsWorkspaceFontScale 1.0 -e class "$P.WorkspaceNavigationAccessibilityTest"
adb shell settings put system font_scale 1.5
sleep 2
checkgroup protectedlarge -e nsProtectedVisualCapture true -e nsProtectedScale 1.5 -e class "$P.ProtectedDestinationsVisualTest"
checkgroup headerlarge -e nsHeaderScale 1.5 -e class "$P.NativeHeaderVisualTest"
checkgroup navlarge -e nsWorkspaceNavigationProof true -e nsWorkspaceFontScale 1.5 -e class "$P.WorkspaceNavigationAccessibilityTest"
checkgroup chargeslarge -e nsChargesFontScale 1.5 -e nsChargesVisualCapture true -e class "$P.RecurringChargesVisualQualificationTest"
adb shell settings put system font_scale 1.0
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural
sleep 3
checkgroup gesture -e nsWorkspaceSystemGestureProof true -e nsWorkspaceFontScale 1.0 -e class "$P.WorkspaceSystemGestureTest"
adb exec-out run-as "$P" tar -cf - files 2>/dev/null | tar -xf - -C /tmp/evidence --wildcards '*.png' '*.csv' '*-proof.txt' 2>/dev/null || true
find /tmp/evidence -name '*-proof.txt' -exec cat {} \;
python "$GITHUB_WORKSPACE/ns-qa/frames.py"
exit "$fails"
