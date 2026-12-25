#!/usr/bin/env bash
set -euo pipefail
[[ "$GITHUB_REPOSITORY" == kenzimayaka-glitch/NAXA && "$GITHUB_REF" == refs/heads/bulk/six-grillad-delta-2512 ]]
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 || "$(adb shell getprop ro.boot.qemu | tr -d '\r')" == 1 ]]
# Userdebug image, disposable Actions emulator only. Keep ADB on the
# emulator control channel; the Android app gets no outbound IP access.
adb root
timeout 30 adb wait-for-device
[[ "$(adb shell id -u | tr -d '\r')" == 0 ]]
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell wm size 720x1280
adb shell wm density 320
adb shell settings put system font_scale 1.0
for option in window_animation_scale transition_animation_scale animator_duration_scale; do
 adb shell settings put global "$option" 1
done
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put secure show_ime_with_hard_keyboard 0
adb install -t /tmp/app.apk
adb install -t /tmp/test.apk
uid_app=$(adb shell cmd package list packages -U cm.naxa.grillad | tr -d '\r' | awk '$1=="package:cm.naxa.grillad" {split($2,s,":");print s[2]}')
[[ "$uid_app" =~ ^[0-9]+$ && "$uid_app" -ge 10000 ]]
for fw in iptables ip6tables; do
 adb shell "$fw -w -I OUTPUT 1 -m owner --uid-owner $uid_app -j REJECT"
done
routes() {
 adb shell 'ip route show table all; ip -6 route show table all' | tr -d '\r' | awk '/^default / {for(i=1;i<NF;i++) if($i=="dev") print $(i+1)}' | sort -u
}
# The Google APIs emulator exposes a virtual Ethernet interface in addition
# to cellular and Wi-Fi. Android may take a few seconds to release routes.
for n in $(seq 1 15); do
 for dev in $(routes); do
  [[ "$dev" =~ ^[[:alnum:]_.-]+$ && "$dev" != lo ]]
  echo "PREAUTH link down $dev"
  adb shell "ip link set dev $dev down"
 done
 sleep 1
 if [[ -z "$(routes)" ]]; then break; fi
done
no_network() {
 [[ "$(adb shell cmd connectivity airplane-mode | tr -d '\r')" == enabled ]]
 for fw in iptables ip6tables; do
  adb shell "$fw -w -C OUTPUT -m owner --uid-owner $uid_app -j REJECT"
 done
 all_routes=$(adb shell 'ip route show table all && ip -6 route show table all')
 if grep -Eq '^default (via|dev)' <<<"$all_routes"; then echo "An active route is forbidden"; exit 1; fi
 echo 'PREAUTH_ISOLATED airplane=on routes=none app_ipv4=reject app_ipv6=reject'
}
probe() {
 no_network
 adb shell am instrument -w -e class "cm.naxa.grillad.OfflinePreAuthUiTest#$1" cm.naxa.grillad.test/androidx.test.runner.AndroidJUnitRunner | tee /tmp/result
 grep -Fq 'OK (1 test)' /tmp/result
 no_network
}
no_network
for n in 1 2 3; do
 adb shell am force-stop cm.naxa.grillad
 start=$(adb shell am start -W -n cm.naxa.grillad/.MainActivity | tr -d '\r')
 ms=$(awk '/^TotalTime: [0-9]+$/{print $2; exit}' <<<"$start")
 [[ "$ms" =~ ^[0-9]+$ ]]
 echo "PREAUTH_COLD_EMULATOR sample=$n ms=$ms"
done
adb shell am force-stop cm.naxa.grillad
adb shell screenrecord --time-limit 35 /sdcard/transitions.mp4 >/tmp/record-status 2>&1 &
recorder=$!
sleep 1
probe transitions
wait "$recorder"
adb pull /sdcard/transitions.mp4 /tmp/transitions.mp4
adb shell am force-stop cm.naxa.grillad
probe trace
adb exec-out run-as cm.naxa.grillad cat files/frames.txt >/tmp/frames.txt
python3 - <<'PY'
from pathlib import Path
import hashlib,re
movie=Path('/tmp/transitions.mp4').read_bytes()
assert len(movie)>10000 and all(x in movie for x in (b'ftyp',b'moov',b'mdat'))
print('PREAUTH_VIDEO_OK',len(movie),hashlib.sha256(movie).hexdigest())
stats=Path('/tmp/frames.txt').read_text(errors='replace')
assert '---PROFILEDATA---' in stats
for field in ['Total frames rendered', 'Janky frames', '50th percentile', '90th percentile', '95th percentile','99th percentile']:
 matches=re.findall('^'+re.escape(field)+r':\s*(.+)$',stats,re.M)
 if field=='Total frames rendered': assert matches and int(matches[0])>0
 if matches: print(field,matches[0])
print('PREAUTH_FRAMES_OK',hashlib.sha256(stats.encode()).hexdigest())
PY
