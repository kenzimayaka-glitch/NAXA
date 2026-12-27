#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
set -a; source "$RUNNER_TEMP/ns-replay.env"; set +a
[[ "$API_URL" == http://127.0.0.1:54321 && "$DB_URL" == postgresql://postgres:*@127.0.0.1:54322/postgres ]]
export SUPABASE_URL="$API_URL" SUPABASE_ANON_KEY="$ANON_KEY" SUPABASE_SERVICE_ROLE_KEY="$SERVICE_ROLE_KEY"
export NS_ALLOWED_ORIGINS=https://127.0.0.1:8443 NS_AUTH_ALIAS_DOMAIN=example.test
export NS_PUSH_TOKEN_ENCRYPTION_KEY="$(openssl rand -hex 32)" NS_NOTIFICATION_WORKER_SECRET="$(openssl rand -hex 32)"
unset FCM_SERVICE_ACCOUNT_JSON NS_FIREBASE_PROJECT_ID
node "$GITHUB_WORKSPACE/qa-phase/duet/duet.mjs" > "$RUNNER_TEMP/ns-native.log" 2>&1 &
proxy=$!
finish() {
  adb -s emulator-5556 emu kill >/dev/null 2>&1 || true
  for file in "$RUNNER_TEMP"/duet-*.log;do
   grep -E 'AgendaDuetTest.kt:|StaffRosterCard.kt:|AuthApi.kt:|OK \(1|AssertionError|Check failed' "$file" | head -12 || true
  done
  grep -E '^(native (response|request)|READY_LOCAL_TLS|AssertionError|Error:| *at .*duet.mjs)' "$RUNNER_TEMP/ns-native.log" | head -80 || true
  kill "$proxy" 2>/dev/null || true
  rm -f "$RUNNER_TEMP/ns-first.json" "$RUNNER_TEMP/ns-second.json"
}
trap finish EXIT
for i in $(seq 1 80);do if grep -q READY_LOCAL_TLS "$RUNNER_TEMP/ns-native.log";then break;fi; sleep 1;done
grep -q READY_LOCAL_TLS "$RUNNER_TEMP/ns-native.log"

pkg=cm.naxa.naxaservices
A=emulator-5554
B=emulator-5556
adb -s "$A" get-state
# Use a separate empty data image for the second terminal. Never copy first-user app data.
avdtool=$(find "$ANDROID_HOME/cmdline-tools" -name avdmanager -type f | head -1)
test -x "$avdtool"
"$avdtool" create avd --name nsSecond --package 'system-images;android-35;google_apis;x86_64' --device pixel_5 --force <<<no
"$ANDROID_HOME/emulator/emulator" -avd nsSecond -port 5556 -read-only -cores 2 -memory 2048 -no-window -gpu swiftshader_indirect -no-snapshot -noaudio -no-boot-anim -camera-back none >"$RUNNER_TEMP/other.log" 2>&1 &
other=$!
for i in $(seq 1 120);do
 if ! kill -0 "$other";then tail -20 "$RUNNER_TEMP/other.log";exit 1;fi
 if [[ "$(adb -s "$B" shell getprop sys.boot_completed 2>/dev/null|tr -d '\r')" == 1 ]];then break;fi
 sleep 2
done
test "$(adb -s "$B" shell getprop sys.boot_completed|tr -d '\r')" = 1
adb -s "$B" shell input keyevent 82
adb devices
init_device(){
 local serial=$1 identity=$2
 adb -s "$serial" reverse tcp:8443 tcp:8443
 adb -s "$serial" install -t apps/android/naxa-services/build/outputs/apk/debug/naxa-services-debug.apk
 adb -s "$serial" install -t apps/android/naxa-services/build/outputs/apk/androidTest/debug/naxa-services-debug-androidTest.apk
 adb -s "$serial" shell run-as "$pkg" mkdir -p files
 cat "$RUNNER_TEMP/ns-$identity.json" | adb -s "$serial" shell -T 'run-as cm.naxa.naxaservices sh -c "umask 077; cat > files/duet.json"'
 adb -s "$serial" shell am instrument -w -r -e class "$pkg.AgendaDuetTest" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" >"$RUNNER_TEMP/duet-$serial.log" 2>&1 &
}
init_device "$A" first
init_device "$B" second
signal(){ adb -s "$1" shell run-as "$pkg" touch "files/go-$2"; }
confirm(){
 for i in $(seq 1 70);do
  if adb -s "$1" shell run-as "$pkg" cat "files/done-$2" 2>/dev/null | grep -q ok;then echo "DUET $1 $2";return;fi
  if grep -qE 'FAILURES|INSTRUMENTATION_FAILED|shortMsg=|INSTRUMENTATION_STATUS_CODE: -' "$RUNNER_TEMP/duet-$1.log";then echo "error $1 $2";return 1;fi
  sleep 1
 done
 echo "timeout $1 $2";return 1
}
phase(){ signal "$1" "$2";confirm "$1" "$2"; }
confirm "$A" login;confirm "$B" login
adb -s "$B" reverse --remove tcp:8443
adb -s "$B" shell cmd connectivity airplane-mode enable
phase "$B" lost
phase "$A" create
adb -s "$B" shell cmd connectivity airplane-mode disable
adb -s "$B" reverse tcp:8443 tcp:8443
phase "$B" rsvp
phase "$A" open
echo 'PASS B2-05 two Android devices invitation caught up exactly once after tunnel loss and airplane mode'
signal "$B" send;confirm "$B" uncertain
grep -q 'native response lost after commit' "$RUNNER_TEMP/ns-native.log"
count_chat(){ psql "$DB_URL" -XAtq -v ON_ERROR_STOP=1 -c "select count(*) from public.ns_meeting_chat" | grep -Fx 1; }
count_chat
phase "$B" retry;count_chat
phase "$A" visible;phase "$B" visible
echo 'PASS B2-05 two Android devices uncertain message retried and committed once'
state(){
 psql "$DB_URL" -XAtq -v ON_ERROR_STOP=1 -c "update public.ns_sites set status='$1' where code='REPLAY' returning status" | grep -Fx "$1"
}
state suspended
phase "$A" disabled;phase "$B" disabled
state active
phase "$A" back;phase "$B" back
for serial in "$A" "$B";do
 for i in $(seq 1 20);do if grep -Fq 'OK (1 test)' "$RUNNER_TEMP/duet-$serial.log";then break;fi;sleep 1;done
 grep -Fq 'OK (1 test)' "$RUNNER_TEMP/duet-$serial.log"
done
count_chat
echo 'PASS B2-05 two Android devices meetings invitees and messages hidden then restored once after site reactivation'

bash "$GITHUB_WORKSPACE/qa-phase/coherent/documents.sh"
