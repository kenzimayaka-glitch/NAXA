#!/usr/bin/env bash
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
adb install -t apps/android/naxa-security/build/outputs/apk/debug/naxa-security-debug.apk
adb install -t apps/android/naxa-security/build/outputs/apk/androidTest/debug/naxa-security-debug-androidTest.apk
adb shell am instrument -w -r -e class cm.naxa.naxasecurity.SecurityIncidentNotesTimelineTest \
  cm.naxa.naxasecurity.test/androidx.test.runner.AndroidJUnitRunner \
  | tee /tmp/security-android-incident-instrumentation.log
grep -Eq 'OK \(6 tests\)' /tmp/security-android-incident-instrumentation.log
echo 'SECURITY_ANDROID_INCIDENT_COMPOSE_PASS: 6/6 on emulator, no session or network'

adb shell am instrument -w -r -e class cm.naxa.naxasecurity.SecurityNativeCatalogueNavigationTest \
  cm.naxa.naxasecurity.test/androidx.test.runner.AndroidJUnitRunner \
  | tee /tmp/security-android-navigation.log
grep -Eq 'OK \(1 test\)' /tmp/security-android-navigation.log
for state in filtered detail; do
  adb exec-out run-as cm.naxa.naxasecurity cat "files/security-catalogue-$state.png" > "/tmp/security-catalogue-$state.png"
done
test -s /tmp/security-catalogue-filtered.png && test -s /tmp/security-catalogue-detail.png
cmp -s /tmp/security-catalogue-filtered.png /tmp/security-catalogue-detail.png && exit 1
echo 'SECURITY_NATIVE_CATALOGUE_NAVIGATION_PASS'
