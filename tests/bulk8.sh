set -euo pipefail
bash tests/device.sh
adb install "$(find instrumentation -name '*.apk' | head -1)"
function run_case(){
 adb shell am instrument -w -e class "$1" cm.naxa.tv.test/androidx.test.runner.AndroidJUnitRunner | tee -a instrument.log > current.log
 cat current.log
 grep -F 'OK (1 test)' current.log
}
run_case cm.naxa.tv.VaultDeviceTest
for method in ludo cards chat editorial duel; do
 run_case "cm.naxa.tv.ScreenDeviceTest#$method"
done
adb reverse tcp:8931 tcp:8931
adb shell am instrument -w -e player1 "$(cat /tmp/player1)" -e player2 "$(cat /tmp/player2)" -e class cm.naxa.tv.OnlineQuizTest cm.naxa.tv.test/androidx.test.runner.AndroidJUnitRunner | tee -a instrument.log > online.log
cat online.log
grep -F 'OK (1 test)' online.log
test "$(PGPASSWORD=ci_local psql -h localhost -U postgres -XAtqc 'select count(*) from tv_internal.quiz_answers')" = 10
adb reverse --remove tcp:8931
adb shell pm grant cm.naxa.tv android.permission.POST_NOTIFICATIONS
run_case cm.naxa.tv.AlertDeviceTest
run_case 'cm.naxa.tv.BootTest#prepare'
before=$(adb shell cat /proc/sys/kernel/random/boot_id)
sleep 5
adb reboot
timeout 180 adb wait-for-device
for i in {1..90}; do
 if [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; then break; fi
 sleep 2
done
after=$(adb shell cat /proc/sys/kernel/random/boot_id)
test -n "$after" && test "$before" != "$after" || exit 1
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell svc power stayon true
adb shell settings put system screen_off_timeout 1800000
run_case 'cm.naxa.tv.BootTest#checkAfterBoot'
adb push next/next.apk /data/local/tmp/naxa-next.apk
adb shell 'cat /data/local/tmp/naxa-next.apk | run-as cm.naxa.tv sh -c "cat > files/next.apk"'
run_case 'cm.naxa.tv.UpdateDeviceTest#beforeUpdate'
adb shell am force-stop cm.naxa.tv
adb install -r next/next.apk
run_case 'cm.naxa.tv.UpdateDeviceTest#afterUpdate'
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell am force-stop cm.naxa.tv
adb shell am start -W -n cm.naxa.tv/.MainActivity
for i in {1..12}; do
 sleep 2
 adb shell rm -f /sdcard/relaunch.xml
 adb shell uiautomator dump /sdcard/relaunch.xml || continue
 adb pull /sdcard/relaunch.xml relaunch.xml || continue
 if grep -q 'package="cm.naxa.tv"' relaunch.xml && grep -q 'Sign in' relaunch.xml; then adb exec-out screencap -p > relaunch.png; exit 0; fi
 adb shell dumpsys window | grep 'mCurrentFocus' || true
 if grep -q 'package="com.android.systemui"' relaunch.xml; then
  adb shell input keyevent KEYCODE_WAKEUP
  adb shell wm dismiss-keyguard
  adb shell am start -W -n cm.naxa.tv/.MainActivity
 fi
done
adb exec-out screencap -p > relaunch-failed.png
grep -o 'package="[^"]*"' relaunch.xml | sort -u
exit 1