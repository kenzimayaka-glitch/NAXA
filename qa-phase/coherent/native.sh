#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
set -a; source "$RUNNER_TEMP/ns-replay.env"; set +a
[[ "$API_URL" == http://127.0.0.1:54321 && "$DB_URL" == postgresql://postgres:*@127.0.0.1:54322/postgres ]]
export SUPABASE_URL="$API_URL" SUPABASE_ANON_KEY="$ANON_KEY" SUPABASE_SERVICE_ROLE_KEY="$SERVICE_ROLE_KEY"
export NS_ALLOWED_ORIGINS=https://127.0.0.1:8443 NS_AUTH_ALIAS_DOMAIN=example.test
export NS_PUSH_TOKEN_ENCRYPTION_KEY="$(openssl rand -hex 32)" NS_NOTIFICATION_WORKER_SECRET="$(openssl rand -hex 32)"
unset FCM_SERVICE_ACCOUNT_JSON NS_FIREBASE_PROJECT_ID
node "$GITHUB_WORKSPACE/qa-phase/coherent/native.mjs" > "$RUNNER_TEMP/ns-native.log" 2>&1 &
proxy=$!
finish() {
  grep -E '^(native (response|request)|READY_LOCAL_TLS|AssertionError|Error:| *at .*native.mjs)' "$RUNNER_TEMP/ns-native.log" | head -80 || true
  kill "$proxy" 2>/dev/null || true
  rm -f "$RUNNER_TEMP/ns-scope.json" "$RUNNER_TEMP/ns-first.json" "$RUNNER_TEMP/ns-second.json"
}
trap finish EXIT
for i in $(seq 1 80);do if grep -q READY_LOCAL_TLS "$RUNNER_TEMP/ns-native.log";then break;fi; sleep 1;done
grep -q READY_LOCAL_TLS "$RUNNER_TEMP/ns-native.log"
adb reverse tcp:8443 tcp:8443
noattendance(){
 psql "$DB_URL" -XAtq -v ON_ERROR_STOP=1 -c "select (select count(*) from public.ns_staff_time_events)+(select count(*) from public.ns_attendance_evidence)+(select count(*) from public.ns_attendance_staged_proof)" | grep -Fx 0
}
noattendance
app="$(find apps/android/naxa-services/build/outputs/apk/debug -name '*.apk' -print -quit)"
testapk="$(find apps/android/naxa-services/build/outputs/apk/androidTest/debug -name '*.apk' -print -quit)"
test -s "$app"; test -s "$testapk"
adb install -r "$app"
adb install -r "$testapk"
run_phase() (
  local phase="$1"
  # Fallback cleanup on every phase exit, including instrumentation or input failure.
  trap 'adb shell run-as cm.naxa.naxaservices rm -f files/ns-b1-input.json files/ns-b1-proof.txt >/dev/null 2>&1 || true' EXIT
  adb shell run-as cm.naxa.naxaservices mkdir -p files
  adb shell run-as cm.naxa.naxaservices rm -f files/ns-b1-proof.txt
  cat "$RUNNER_TEMP/ns-first.json" | adb shell -T 'run-as cm.naxa.naxaservices sh -c "umask 077; cat > files/ns-b1-input.json"'
  local log="$RUNNER_TEMP/ns-b1-native-$phase.log"
  if ! adb shell am instrument -w -r -e class cm.naxa.naxaservices.B1HostedRebootSessionTest -e nsPhase "$phase" cm.naxa.naxaservices.test/androidx.test.runner.AndroidJUnitRunner > "$log" 2>&1; then echo "B1_NATIVE_INSTRUMENTATION_FAILED $phase"; return 1; fi
  adb shell run-as cm.naxa.naxaservices rm -f files/ns-b1-input.json
  grep -q 'OK (1 test)' "$log" || { echo "B1_NATIVE_TEST_FAILED $phase";grep -E 'Test.kt:|AuthApi.kt:|StaffRosterCard.kt:|SSLHandshakeException|ConnectException|UnknownHostException|ApiException:' "$log" | head -14 || true; return 1; }
  if grep -qE 'FAILURES!!!|INSTRUMENTATION_FAILED|shortMsg=' "$log"; then echo "B1_NATIVE_TEST_FAILED $phase"; return 1; fi
  local marker
  case "$phase" in
    prepare) marker=B1_ISOLATED_PREBOOT_NATIVE_AUTH_PASS ;;
    verify) marker=B1_ISOLATED_POSTBOOT_NEW_SERVER_SESSION_LOCAL_CAPTURE_PASS_NO_ATTENDANCE_WRITE ;;
    *) return 1 ;;
  esac
  local actual
  actual="$(adb shell run-as cm.naxa.naxaservices cat files/ns-b1-proof.txt | tr -d '\r')" || { echo "B1_NATIVE_PROOF_MISSING $phase"; return 1; }
  [[ "$actual" == "$marker" ]] || { echo "B1_NATIVE_PROOF_MISMATCH $phase"; return 1; }
  echo "$marker"
)
adb shell svc wifi enable
adb shell svc data enable
run_phase prepare
before="$(adb shell settings get global boot_count | tr -d '\r')"
[[ "$before" =~ ^[0-9]+$ ]]
adb shell svc wifi disable
adb shell svc data disable
adb reboot
adb wait-for-device
for i in $(seq 1 90); do
  if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then break; fi
  sleep 2
done
test "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1
after="$(adb shell settings get global boot_count | tr -d '\r')"
[[ "$after" =~ ^[0-9]+$ ]]; (( after > before ))
adb shell input keyevent 82
adb shell svc wifi enable
adb shell svc data enable
sleep 10
adb reverse tcp:8443 tcp:8443
run_phase verify
echo 'B1_ISOLATED_NATIVE_REAL_REBOOT_FRESH_AUTH_LOCAL_CAPTURE_PASS_NO_ATTENDANCE_WRITE'

noattendance
echo "PASS B1-03 zero staff event, evidence and pending proof before and after OS restart"
pkg=cm.naxa.naxaservices
adb shell pm clear "$pkg" >/dev/null
adb shell run-as "$pkg" mkdir -p files
cat "$RUNNER_TEMP/ns-scope.json" | adb shell -T 'run-as cm.naxa.naxaservices sh -c "umask 077; cat > files/scope.json"'
f="$RUNNER_TEMP/scope.log"
adb shell am instrument -w -r -e class "$pkg.ScopeCompatibilityTest" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" >"$f" 2>&1
grep -E 'ScopeCompatibilityTest.kt:|AuthApi.kt:|OK \(' "$f" | head -10 || true
grep -q 'OK (1 test)' "$f"
psql "$DB_URL" -XAtq -v ON_ERROR_STOP=1 -c "select count(*) from public.ns_members where display_name like 'Synthetic %'" | grep -Fx 1
psql "$DB_URL" -XAtq -v ON_ERROR_STOP=1 -c "select count(*) from public.ns_members where display_name='Synthetic OK'" | grep -Fx 1
echo "PASS B5-01 Android AuthApi active assignment and status handling, suspended site and inactive workstation rejected"
adb shell settings put secure enabled_accessibility_services com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService
adb shell settings put secure accessibility_enabled 1
adb shell settings put system accelerometer_rotation 0
sleep 5
for identity in first second; do
  rotation=0
  if [[ "$identity" == second ]];then rotation=1;fi
  adb shell settings put system user_rotation "$rotation"
  sleep 3
  adb shell pm clear "$pkg" >/dev/null
  adb shell run-as "$pkg" mkdir -p files
  cat "$RUNNER_TEMP/ns-$identity.json" | adb shell -T 'run-as cm.naxa.naxaservices sh -c "umask 077; cat > files/ns-hosted-ui-input.json"'
  log="$RUNNER_TEMP/ns-ui-$identity.log"
  adb shell am instrument -w -r -e class "$pkg.HostedBusinessNavigationUiTest" -e nsHostedBusinessUi true "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$log" 2>&1
  adb shell run-as "$pkg" cat files/ns-local-progress.txt || true
  grep -E '(NS_NATIVE_|HostedBusinessNavigationUiTest.kt:|OK \()' "$log" | head -18 || true
  grep -Fq 'OK (1 test)' "$log"
  test "$(adb shell run-as "$pkg" cat files/ns-local-progress.txt | grep -c NS_NATIVE_LOCAL_UI_NAVIGATION_PASS)" = 6
  test "$(adb shell run-as "$pkg" cat files/ns-local-progress.txt | grep -c "rotation=$((rotation+1))")" = 7
  echo "PASS native navigation $identity"
done
noattendance
