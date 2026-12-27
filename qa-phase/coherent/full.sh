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
# Let the emulator finish provisioning before resizing its display. If the launcher
# itself has an ANR before tests, restart only that launcher. Never dismiss app failures.
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 15
adb shell am start -W -a android.settings.SETTINGS >/dev/null
sleep 4
adb shell wm size 320x640
adb shell wm density 160
sleep 3
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell settings put global wifi_scan_always_enabled 0
adb shell settings put global wifi_wakeup_enabled 0
adb shell settings put system font_scale 1.0
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb install -t apps/android/naxa-services/build/outputs/apk/debug/naxa-services-debug.apk
adb install -t apps/android/naxa-services/build/outputs/apk/androidTest/debug/naxa-services-debug-androidTest.apk
sleep 5
if adb shell dumpsys window windows | grep -Fq "Pixel Launcher isn't responding"; then
  echo "Launcher not responding during setup, restarting launcher before the suite"
  adb shell am force-stop com.google.android.apps.nexuslauncher
  sleep 4
fi
adb shell am start -W -a android.settings.SETTINGS >/dev/null
sleep 4
mkdir -p /tmp/evidence
fails=0
total=0
checkgroup(){
  label=$1
  shift
  echo "RUNNING $label"
  adb shell am force-stop "$P"
  adb shell cmd connectivity airplane-mode enable
  adb shell svc wifi disable
  adb shell svc data disable
  sleep 2
  for i in $(seq 1 12); do
    current=$(adb shell dumpsys connectivity | grep -im1 "Active default network:" || true)
    case "$current" in *none*|*null*|"") break;; esac
    adb shell svc wifi disable
    adb shell svc data disable
    sleep 1
  done
  echo "$current"
  adb shell am instrument -w -r "$@" "$P.test/androidx.test.runner.AndroidJUnitRunner" | tee "/tmp/$label.log"
  tr -d '\r' < "/tmp/$label.log" > "/tmp/$label.txt"
  passed=$(grep -c '^INSTRUMENTATION_STATUS_CODE: 0$' "/tmp/$label.txt" || true)
  skipped=$(grep -Ec '^INSTRUMENTATION_STATUS_CODE: -(3|4)$' "/tmp/$label.txt" || true)
  echo "RESULTS $label passed=$passed skipped=$skipped"
  total=$((total + passed))
  if [ "$skipped" -gt 0 ] || [ "$passed" -eq 0 ] || grep -Eq '^INSTRUMENTATION_STATUS_CODE: -(1|2)$' "/tmp/$label.txt" || ! grep -q '^INSTRUMENTATION_CODE: -1$' "/tmp/$label.txt"; then fails=1; fi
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
adb shell wm size reset
adb shell wm density reset
adb shell settings put secure user_setup_complete 1
adb shell settings put global device_provisioned 1
adb shell settings put secure back_gesture_inset_scale_left 1.0
adb shell settings put secure back_gesture_inset_scale_right 1.0
adb shell wm size
adb shell wm density
adb shell settings put global enable_back_animation 1
adb shell settings put system font_scale 1.0
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural
sleep 4
adb shell settings get secure navigation_mode
adb shell cmd overlay list | grep navbar || true
checkgroup gesture -e nsWorkspaceSystemGestureProof true -e nsWorkspaceFontScale 1.0 -e class "$P.WorkspaceSystemGestureTest"
echo "ANDROID SUITE $total / 54"
test "$total" -eq 54 || fails=1
checkgroup secure -e class "$P.data.SecureLocalDatabaseInstrumentedTest"
test "$passed" -eq 6 || fails=1
checkgroup roles -e class "$P.RoleAndDaoTest"
test "$passed" -eq 1 || fails=1
test "$total" -eq 61 || fails=1
exit "$fails"
