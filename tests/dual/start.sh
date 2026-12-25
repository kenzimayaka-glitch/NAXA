set -euo pipefail
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
export PGHOST=localhost PGPASSWORD=ci_local PGUSER=postgres
sudo chmod 666 /dev/kvm
image='system-images;android-35;google_apis;x86_64'
sdkmanager 'emulator' 'platform-tools' "$image"
adb start-server
for port in 5554 5556; do
 echo no | avdmanager create avd --force --name tv$port --package "$image" --device pixel_2
 emulator -avd tv$port -port "$port" -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader_indirect -memory 2048 -cores 2 -camera-back none -camera-front none > emulator$port.log 2>&1 &
done
for port in 5554 5556; do
 serial=emulator-$port
 timeout 240 adb -s "$serial" wait-for-device
 for n in {1..120}; do
  if [[ "$(adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; then break; fi
  sleep 2
 done
 adb -s "$serial" shell svc power stayon true
 adb -s "$serial" shell wm dismiss-keyguard
 adb -s "$serial" shell settings put system screen_off_timeout 1800000
 adb -s "$serial" reverse tcp:8931 tcp:8931
 adb -s "$serial" install app/build/outputs/apk/debug/app-debug.apk
 adb -s "$serial" install app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
done
function play(){
 local port=$1 player=$2
 shift 2
 timeout 260 adb -s emulator-$port shell am instrument -w -e player1 "$(cat /tmp/player$player)" "$@" -e class cm.naxa.tv.TwoDevicesTest cm.naxa.tv.test/androidx.test.runner.AndroidJUnitRunner | tee client$port.log
 grep -F 'OK (1 test)' client$port.log
}
play 5554 1 &
first=$!
for n in {1..75}; do
 id=$(psql -XAtqc 'select id from tv_internal.quiz_rooms where game=6 limit 1')
 if test -n "$id"; then break; fi
 sleep 1
done
test -n "$id"
play 5556 2 -e invite "$id"
wait "$first"
psql -X -v ON_ERROR_STOP=1 <<'SQL'
do $$ begin
 assert (select count(*) from tv_internal.quiz_answers)=10;
 assert (select count(distinct player) from tv_internal.quiz_answers)=2;
 assert (select count(distinct turn) from tv_internal.quiz_answers)=5;
 assert (select clock_timestamp()-started>=interval '100 seconds' from tv_internal.quiz_rooms);
end $$;
SQL
psql --csv -c 'select turn,count(*) as answers,count(*) filter(where correct) as correct from tv_internal.quiz_answers group by turn order by turn' > result.csv
