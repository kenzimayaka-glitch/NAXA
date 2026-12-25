#!/usr/bin/env bash
set -eu
# The Pixel launcher can cover a running activity during a cold boot or a
# configuration change. Never accept that overlay or a dead application.
for attempt in {1..20}; do
  adb shell pidof cm.naxa.naxahotel >/dev/null
  focus=$(adb shell dumpsys window | grep -F mCurrentFocus || true)
  printf 'Focus check %s %s\n' "$attempt" "$focus"
  case "$focus" in
    *'Not Responding: cm.naxa.naxahotel'*|*'Application Error: cm.naxa.naxahotel'*) exit 1 ;;
    *'cm.naxa.naxahotel/'*) exit 0 ;;
    *'Not Responding: com.google.android.apps.nexuslauncher'*|*Notification*'com.google.android.apps.nexuslauncher'*)
      adb shell am force-stop com.google.android.apps.nexuslauncher ;;
  esac
  sleep 2
done
echo 'SUITE did not obtain window focus' >&2
exit 1
