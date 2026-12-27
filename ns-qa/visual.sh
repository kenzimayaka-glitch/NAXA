set -eu
cd "$GITHUB_WORKSPACE"
cd integration/FAMILLE-NAXA
P=cm.naxa.naxaservices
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
mkdir -p /tmp/evidence
fails=0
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
  if [ "$passed" -eq 0 ] || grep -Eq '^INSTRUMENTATION_STATUS_CODE: -(1|2)$' "/tmp/$label.txt" || ! grep -q '^INSTRUMENTATION_CODE: -1$' "/tmp/$label.txt"; then fails=1; fi
}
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
adb shell dumpsys activity service com.android.systemui/.SystemUIService | grep -E 'mIsBackGestureAllowed|mIsGestureHandlingEnabled|mIsGesturalModeEnabled|mIsButtonForcedVisible|mEdgeWidth|Gesture \\[|mUsingThreeButtonNav|mDisabledForQuickstep|mIsInPip|mExcludeRegion|mDisplaySize' | tail -40 || true
adb logcat -d -s NsBackQATrace:I System.out:I | grep -E 'NsBackQATrace|NS_BACK_' | tail -65 || true
adb exec-out run-as "$P" tar -cf - files 2>/dev/null | tar -xf - -C /tmp/evidence --wildcards '*.png' '*.csv' '*-proof.txt' 2>/dev/null || true
find /tmp/evidence -name '*-proof.txt' -exec cat {} \;
python "$GITHUB_WORKSPACE/ns-qa/frames.py"
exit "$fails"
