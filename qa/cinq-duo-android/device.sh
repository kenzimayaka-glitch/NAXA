#!/usr/bin/env bash
set -euo pipefail
case "$CLIENT" in
  loyable) package=cm.naxa.loyable; suite=OwnerLifecycleTest; count=3 ;;
  naxa-services) package=cm.naxa.naxaservices; suite=ServiceRoomLifecycleTest; count=4 ;;
  *) exit 2 ;;
esac
cd "$RUNNER_TEMP"
[[ "$(cat duo.commit)" == "${PRODUCT_SHA:-$GITHUB_SHA}" ]]
[[ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" == 35 ]]
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 || "$(adb shell getprop ro.boot.qemu | tr -d '\r')" == 1 ]]
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put secure show_ime_with_hard_keyboard 0
[[ "$(adb shell settings get global airplane_mode_on | tr -d '\r')" == 1 ]]
sha256sum -c duo.sha256
adb shell am force-stop "$package"
adb install -t instrumentation.apk
for file in mobile instrumentation; do
  name="$package"
  if [[ "$file" == instrumentation ]]; then name="$package.test"; fi
  path=$(adb shell pm path "$name" | tr -d '\r' | sed -n 's/^package://p')
  [[ "$path" =~ ^/data/app/.+/base.apk$ && "$path" != *$'\n'* ]]
  digest=$(adb exec-out cat "$path" | sha256sum | cut -d' ' -f1)
  grep -Fx "$digest  $file.apk" duo.sha256
  echo "INSTALLED $name $digest source=$(cat duo.commit) variant=debug"
done
adb logcat -c
adb shell am instrument -w -e class "$package.$suite" "$package.test/androidx.test.runner.AndroidJUnitRunner" | tr -d '\r' | tee duo.txt
adb logcat -d -s DuoAndroid:I '*:S' | tee duo.log
grep -Fx "OK ($count tests)" duo.txt
if [[ "$CLIENT" == naxa-services ]]; then
  [[ $(grep -c 'ROOM_PASS ' duo.log) == 39 ]]
fi
echo "INSTRUMENTED suite=$suite tests=$count api=35 offline=true source=$(cat duo.commit) release=false"
