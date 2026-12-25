#!/usr/bin/env bash
set -Eeuo pipefail
trap 'echo "QA_FAIL $CLIENT device line=$LINENO"' ERR
cd "$RUNNER_TEMP"
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 || "$(adb shell getprop ro.boot.qemu | tr -d '\r')" == 1 ]]
[[ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" == 35 ]]
adb root
timeout 45 adb wait-for-device
[[ "$(adb shell id -u | tr -d '\r')" == 0 ]]
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put system screen_off_timeout 2147483647
adb shell settings put secure immersive_mode_confirmations confirmed
sha256sum -c client.sha256
if adb shell pm path "$PACKAGE" | grep -q 'package:'; then exit 1; fi
adb install -t client.apk
app_uid=$(adb shell cmd package list packages -U "$PACKAGE" | tr -d '\r' | awk -v p="package:$PACKAGE" '$1==p {split($2,a,":");print a[2]}')
[[ "$app_uid" =~ ^[0-9]+$ && "$app_uid" -ge 10000 ]]
for fw in iptables ip6tables; do
  adb shell "$fw -w -I OUTPUT 1 -m owner --uid-owner $app_uid -j REJECT"
done
verify_installation(){
  local path sum
  for fw in iptables ip6tables; do
    adb shell "$fw -w -C OUTPUT -m owner --uid-owner $app_uid -j REJECT"
  done
  local expected expected_size size line
  expected="$(cut -d' ' -f1 client.sha256)"
  expected_size="$(stat -c %s client.apk)"
  for attempt in {1..4}; do
    path="$(adb shell pm path "$PACKAGE" | tr -d '\r' | sed -n 's/^package://p')"
    if [[ "$path" =~ ^/data/app/.+/base.apk$ && "$path" != *$'\n'* ]]; then
      size="$(adb shell stat -c %s "$path" | tr -d '\r')" || size=unknown
      line="$(adb shell sha256sum "$path" | tr -d '\r')" || line=unavailable
      sum="${line%% *}"
      if [[ "$size" == "$expected_size" && "$sum" == "$expected" ]]; then
        echo "APK_ON_DEVICE app=$CLIENT phase=$1 sha256=$sum bytes=$size"
        return 0
      fi
      echo "APK_RECHECK phase=$1 attempt=$attempt size=$size expected_size=$expected_size"
    fi
    sleep 2
  done
  echo "APK_ON_DEVICE_MISMATCH phase=$1"
  return 1
}
start_check(){
  adb shell am start -W -S -n "$PACKAGE/.MainActivity" | tee start.txt
  grep -q 'Status: ok' start.txt
  sleep 5
  for i in {1..12}; do
    adb shell dumpsys activity activities > activities.txt
    if grep -E '(topResumedActivity|mResumedActivity|ResumedActivity).*permissioncontroller' activities.txt >/dev/null; then
      adb shell input keyevent KEYCODE_BACK
      echo 'SYSTEM_PERMISSION_DECLINED'
      sleep 2
      continue
    fi
    if grep -E 'topResumedActivity|mResumedActivity|ResumedActivity' activities.txt | grep -F "$PACKAGE/" >/dev/null; then
      adb shell pidof "$PACKAGE" >/dev/null
      adb logcat -d -b crash > crashes.txt
      if grep -Fq "Process: $PACKAGE," crashes.txt; then exit 1; fi
      adb exec-out screencap -p > screen.png
      test "$(stat -c %s screen.png)" -gt 2000
      echo "STARTED app=$CLIENT phase=$1 screen_sha256=$(sha256sum screen.png | cut -d' ' -f1)"
      return 0
    fi
    sleep 2
  done
  echo "FOREGROUND_FAILED app=$CLIENT"
  exit 1
}
verify_installation fresh
start_check fresh
adb shell run-as "$PACKAGE" mkdir -p files
adb shell "echo $PRODUCT_SHA | run-as $PACKAGE tee files/cinq-candidate.txt >/dev/null"
adb shell am force-stop "$PACKAGE"
adb install -r -t client.apk
verify_installation reinstall
start_check reinstall
[[ "$(adb shell run-as "$PACKAGE" cat files/cinq-candidate.txt | tr -d '\r')" == "$PRODUCT_SHA" ]]
echo "QA_REINSTALL_OK package=$PACKAGE source=$PRODUCT_SHA api=35 marker=retained same_binary=yes release=no"
