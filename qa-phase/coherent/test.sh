#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
pkg=cm.naxa.naxaservices
adb install -t apps/android/naxa-services/build/outputs/apk/debug/naxa-services-debug.apk
adb install -t apps/android/naxa-services/build/outputs/apk/androidTest/debug/naxa-services-debug-androidTest.apk
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell pm list packages | grep -Ei 'talkback|accessibility|tts|printspooler' || true
if adb shell pm list packages | grep -Fqx 'package:com.google.android.marvin.talkback'; then
 adb shell settings put secure enabled_accessibility_services com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService
 adb shell settings put secure accessibility_enabled 1
 sleep 4
 adb shell dumpsys accessibility | grep -i 'TalkBackService' | cut -c 1-150 | head -5 || true
else echo 'RESERVE TALKBACK_NOT_INSTALLED'; fi
status=0
probe(){
 local name="$1" log="$RUNNER_TEMP/$1.txt"
 shift
 adb shell am instrument -w -r "$@" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$log" 2>&1
 grep -E 'PASS |B1_ANDROID_|RESERVE |Error|Exception|[.]kt:|OK \(' "$log" | head -25 || true
 if ! grep -q 'OK (1 test)' "$log" || grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|shortMsg=|^INSTRUMENTATION_STATUS_CODE: -' "$log"; then echo "FAILED $name"; status=1; fi
}
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION CAMERA RECORD_AUDIO;do adb shell pm revoke "$pkg" "android.permission.$p";done
probe denied -e nsSensorPhase denied -e class "$pkg.B1PhysicalSensorSimulationTest"
adb shell pm grant "$pkg" android.permission.ACCESS_COARSE_LOCATION
adb shell pm grant "$pkg" android.permission.ACCESS_FINE_LOCATION
adb shell pm grant "$pkg" android.permission.CAMERA
adb shell appops set "$pkg" android:mock_location allow
probe granted -e nsSensorPhase granted -e class "$pkg.B1PhysicalSensorSimulationTest"
adb shell appops set "$pkg" android:mock_location default
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION CAMERA RECORD_AUDIO;do adb shell pm revoke "$pkg" "android.permission.$p";done
probe revoked -e nsSensorPhase denied -e class "$pkg.B1PhysicalSensorSimulationTest"
for name in rotationAndAccessibility localReport reportsToSpool;do
 probe "$name" -e class "$pkg.LocalDeviceQualificationTest#$name"
done
for n in sample.pdf sample.xlsx voice.txt voice-es.txt voice-it.txt voice-zh-CN.txt voice-ff-CM.txt fr.pdf fr.xlsx en.pdf en.xlsx ff-CM.pdf ff-CM.xlsx; do
 adb exec-out run-as "$pkg" cat "files/qa-$n" > "$RUNNER_TEMP/$n"
 test -s "$RUNNER_TEMP/$n"
done
adb shell run-as "$pkg" cat files/device-checks.txt
exit "$status"
