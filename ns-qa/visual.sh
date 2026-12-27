set -eu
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
  adb shell am instrument -w "$@" "$P.test/androidx.test.runner.AndroidJUnitRunner" | tee "/tmp/$label.log"
  grep -Eq 'OK \([1-9][0-9]* tests?\)' "/tmp/$label.log" || fails=1
  adb exec-out run-as "$P" tar -cf - files 2>/dev/null | tar -xf - -C /tmp/evidence --wildcards '*.png' '*.csv' 2>/dev/null || true
}
checkgroup login -e nsPublicVisualCapture true -e class "$P.PublicAccessVisualQualificationTest"
checkgroup work -e class "$P.WorkspaceUiTest,$P.WorkspaceJourneyTest,$P.LoginScreenUiInstrumentedTest"
checkgroup protected -e nsProtectedVisualCapture true -e nsProtectedScale 1.0 -e class "$P.ProtectedDestinationsVisualTest"
checkgroup onboard -e nsOnboardingVisualCapture true -e class "$P.OnboardingVisualQualificationTest"
python "$GITHUB_WORKSPACE/ns-qa/frames.py"
exit "$fails"
