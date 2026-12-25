set -euo pipefail
bash tests/device.sh
adb install "$(find instrumentation -name '*.apk' | head -1)"
function run_case(){
 adb shell am instrument -w -e class "$1" cm.naxa.tv.test/androidx.test.runner.AndroidJUnitRunner | tee -a instrument.log > current.log
 cat current.log
 grep -F 'OK (1 test)' current.log
}
run_case cm.naxa.tv.VaultDeviceTest
for method in ludo cards chat editorial; do
 run_case "cm.naxa.tv.ScreenDeviceTest#$method"
done
adb shell pm grant cm.naxa.tv android.permission.POST_NOTIFICATIONS
run_case cm.naxa.tv.AlertDeviceTest
adb push next/next.apk /data/local/tmp/naxa-next.apk
adb shell 'cat /data/local/tmp/naxa-next.apk | run-as cm.naxa.tv sh -c "cat > files/next.apk"'
run_case 'cm.naxa.tv.UpdateDeviceTest#beforeUpdate'
adb shell am force-stop cm.naxa.tv
adb install -r next/next.apk
run_case 'cm.naxa.tv.UpdateDeviceTest#afterUpdate'
adb shell am start -W -n cm.naxa.tv/.MainActivity
for i in {1..12}; do
 sleep 2
 adb shell rm -f /sdcard/relaunch.xml
 adb shell uiautomator dump /sdcard/relaunch.xml || continue
 adb pull /sdcard/relaunch.xml relaunch.xml || continue
 if grep -q 'Sign in' relaunch.xml; then adb exec-out screencap -p > relaunch.png; exit 0; fi
done
exit 1