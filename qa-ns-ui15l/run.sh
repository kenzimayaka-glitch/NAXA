#!/bin/bash
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$1"
sleep 6
if test "$1" = 26; then adb emu gsm data off; else adb shell svc wifi disable; adb shell svc data disable; fi
adb shell wm size 480x1000
adb shell wm density 160
adb install -t services.apk
adb install -t probe.apk
p=cm.naxa.naxaservices
failure=0
cases="sites ar ff network empty motion laundry reduced zoom tax station"

for scenario in $cases; do
  adb shell pm clear "$p" | grep -q Success
  case "$scenario" in
    sites) role=promoter; lang=fr; theme=light; trade=pressing; tabs=DASHBOARD,AGENDA,PRESSING,CASH,MENU ;;
    ar) role=hair_stylist; lang=ar; theme=dark; trade=coiffure; tabs=DASHBOARD,AGENDA,CUSTOMERS,SERVICES,MENU ;;
    ff) role=site_manager; lang=ff-CM; theme=light; trade=pressing; tabs=DASHBOARD,AGENDA,PRESSING,CASH,MENU ;;
    network) role=network_manager; lang=en; theme=dark; trade=pressing; tabs=DASHBOARD,AGENDA,PRESSING,CASH,MENU ;;
    empty) role=site_manager; lang=ar; theme=light; trade=pressing; tabs=DASHBOARD,AGENDA,PRESSING,CASH,MENU ;;
    motion) role=stock_manager; lang=fr; theme=dark; trade=pressing; tabs=DASHBOARD,STOCK,PURCHASES,NOTIFICATIONS,MENU ;;
    laundry) role=pressing_operator; lang=en; theme=light; trade=pressing; tabs=DASHBOARD,PRESSING,CUSTOMERS,NOTIFICATIONS,MENU ;;
    reduced) role=receptionist; lang=ar; theme=light; trade=pressing; tabs=DASHBOARD,AGENDA,PRESSING,CUSTOMERS,MENU ;;
    zoom) role=cashier; lang=fr; theme=dark; trade=pressing; tabs=DASHBOARD,CASH,CUSTOMERS,REPORTS,MENU ;;
    tax) role=accountant; lang=en; theme=light; trade=pressing; tabs=DASHBOARD,REPORTS,BILLING,OBJECTIVES,MENU ;;
    station) role=workstation_manager; lang=ar; theme=dark; trade=pressing; tabs=none ;;
  esac
  scale=1.0
  anim=1
  if test "$scenario" = zoom || test "$scenario" = ar; then scale=2.0; fi
  if test "$scenario" = reduced; then anim=0; fi
  adb shell settings put global animator_duration_scale "$anim"
  adb shell settings put system font_scale "$scale"
  adb shell log -t NsDepth boundary-case
  echo "SCENARIO $scenario"
  out="$RUNNER_TEMP/result"
  timeout 122 adb shell am instrument -w -r -e trade "$trade" -e role "$role" -e pilot "$scenario" -e lang "$lang" -e theme "$theme" -e tabs "$tabs" -e class "$p.ServicesDepth#journey" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$out" || true
  adb logcat -d -s NsDepth:I NsBackQATrace:I '*:S' | grep -E 'boundary-case|MEASURE|PASS|visible|contract-|login-requested|waiting|progress=0\.[1-9]|workspace_stack|home-masked|return-refresh|scene_enter|scene_leave' | awk '/boundary-case/{s=""} {s=s $0 ORS} END{printf "%s",s}' | tail -82 || true
  if ! grep -Fxq 'OK (1 test)' "$out"; then
    failure=1
    grep -Eo '(java|androidx|android|kotlin)[.a-zA-Z]+(Exception|Error)|[a-zA-Z]+.kt:[0-9]+|^Tests run:.*|^Process crashed' "$out" | head -18 || true
    adb logcat -d -s AndroidRuntime:E | grep -Eo '(java|kotlin|androidx)[.a-zA-Z]+(Exception|Error)|cm[.]naxa[.]naxaservices[.a-zA-Z]+[(][^)]*:[0-9]+[)]' | head -15 || true
  else echo "PASS $scenario"; fi
done
exit "$failure"
