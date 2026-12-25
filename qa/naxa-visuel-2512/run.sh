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
  adb shell am instrument -w -e naxaVisualEvidence guest -e class "cm.naxa.app.$1" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "naxa-proof/$2.log" || fail=1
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
journey NativeAlphaNavigationTest#guestCanEnterPublicUniversesWithoutAccount univers
shot guest-review/053-home 053-home
shot guest-review/parapharmacie 079-parapharmacie
shot guest-review/bebe-maman 039-bebe-maman
journey NativeAlphaNavigationTest#accountRecoveryAndGuestSearch connexion
for id in 001-login 002-signup 003-recovery 053-guest 169-terms; do shot guest-review/"$id" "$id"; done
adb shell wm size reset
adb shell wm density reset
journey ExpressQuantityUiTest ticket
for scale in 1.0 2.0; do shot "095-$scale" "095-ticket-partiel-$scale"; done
exit "$fail"
