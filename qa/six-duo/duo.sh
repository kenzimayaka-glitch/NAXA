#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/qa/six-duo"
adb shell svc wifi disable
adb shell svc data disable
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put secure show_ime_with_hard_keyboard 0
adb shell settings put system screen_off_timeout 2147483647
adb shell settings put global heads_up_notifications_enabled 0
adb shell settings put secure immersive_mode_confirmations confirmed
for app in loyable naxa-services; do
 dir="$GITHUB_WORKSPACE/integration/FAMILLE-NAXA/apps/android/$app/build/outputs/apk"
 adb install -t "$dir"/debug/*.apk
 adb install -t "$dir"/androidTest/debug/*.apk
done
umask 077
export PATH="$(pg_config --bindir):$PATH"
export PGDATABASE=postgres PGHOST="$RUNNER_TEMP/missions" PGDATA="$RUNNER_TEMP/missions/db"
mkdir -m 700 "$PGHOST"
initdb -D "$PGDATA" --no-locale -E UTF8 --auth-local=trust --auth-host=reject
pg_ctl -D "$PGDATA" -l "$RUNNER_TEMP/sql.log" -o "-c listen_addresses='' -k $PGHOST" -w start
trap 'pg_ctl -D "$PGDATA" -m immediate -w stop' EXIT
node android-postgres.mjs
