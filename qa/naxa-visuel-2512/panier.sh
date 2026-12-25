#!/usr/bin/env bash
set -euo pipefail
[[ "$NAXA_BASE_URL" == https://naxa.invalid && "$SUPABASE_URL" == https://replay.invalid ]]
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
mkdir -p naxa-proof
pkg=cm.naxa.app.alpha4
adb shell svc wifi disable
adb shell svc data disable
adb install -t integration/NAXA/android/app/build/outputs/apk/debug/app-debug.apk
adb install -t integration/NAXA/android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell input keyevent KEYCODE_WAKEUP
adb shell settings put system screen_off_timeout 1800000
adb shell wm dismiss-keyguard
adb shell settings put secure show_ime_with_hard_keyboard 0
adb shell wm size 320x640
adb shell wm density 160
fail=0
journey(){
  adb shell pm clear "$pkg" | grep Success
  adb shell am instrument -w -e joblyScale "$scale" -e class "cm.naxa.app.$1" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "naxa-proof/$2.log" || fail=1
  grep -E '^OK \([1-9][0-9]* tests?\)' "naxa-proof/$2.log" || fail=1
}
shot(){
  adb exec-out run-as "$pkg" cat "files/$1.png" > "naxa-proof/$2.png" || fail=1
  if file "naxa-proof/$2.png" | grep 'PNG image data'; then
    sha256sum "naxa-proof/$2.png" | tee -a naxa-proof/SHA256SUMS
  else
    rm -f "naxa-proof/$2.png"
    fail=1
  fi
}
trap 'adb shell settings put system font_scale 1.0' EXIT
for size in 320x640 420x900; do
  adb shell wm size "$size"
  for scale in 1.0 2.0; do
    adb shell settings put system font_scale "$scale"
    sleep 2
    adb shell settings get system font_scale | tr -d '\r' | grep -Fx "$scale"
    journey JoblyTicketScaleTest "ticket-$size-$scale"
    if [[ "$size" == 320x640 && "$scale" == 2.0 ]]; then shot 095-scanner 095-scanner; fi
    shot 095-system "095-$size-$scale"
    adb exec-out run-as "$pkg" cat files/095.tsv | tee "naxa-proof/$size-$scale.tsv"
    echo
  done
done
python3 - <<'PY'
from pathlib import Path
for size in ("320x640","420x900"):
    def geometry(scale):
        row=Path(f"naxa-proof/{size}-{scale}.tsv").read_text().strip().split("\t")
        assert len(row)==8 and row[0]==scale and row[1]==size, row
        return [int(value) for value in row[2:]]
    normal,large=geometry("1.0"),geometry("2.0")
    print(size,"width & height in px for title, total, checkout",normal,"->",large)
    assert all(large[i]>normal[i]>0 for i in (1,3,5)), (size,normal,large)
PY
exit "$fail"
