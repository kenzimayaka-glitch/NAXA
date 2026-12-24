#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof
adb install -r apps/android/zipple/build/outputs/apk/debug/zipple-debug.apk
adb install -r apps/android/zipple/build/outputs/apk/androidTest/debug/zipple-debug-androidTest.apk
adb shell wm size 720x1440
adb shell wm density 320
adb shell am start -W -n cm.naxa.zipple/.MainActivity
sleep 3
adb exec-out screencap -p > proof/connexion.png
adb shell am force-stop cm.naxa.zipple
adb shell am instrument -w -r -e class cm.naxa.zipple.ServiceTimingTest cm.naxa.zipple.test/androidx.test.runner.AndroidJUnitRunner |tee proof/timing-result.txt
for file in geometry navigation; do
 adb exec-out run-as cm.naxa.zipple cat files/$file.txt >proof/$file.txt
done
grep -Eq 'OK \([0-9]+ tests?\)' proof/timing-result.txt
adb shell am instrument -w -r -e class cm.naxa.zipple.ServiceTouchTest cm.naxa.zipple.test/androidx.test.runner.AndroidJUnitRunner |tee proof/touch-result.txt
for run in 0 1 2; do
 adb exec-out run-as cm.naxa.zipple cat files/touch-$run.txt >proof/touch-$run.txt
done
grep -Eq 'OK \([0-9]+ tests?\)' proof/touch-result.txt
adb shell screenrecord --time-limit 160 --bit-rate 3500000 /sdcard/studio.mp4 > proof/record.log 2>&1 &
rec=$!
finish(){
 adb shell pkill -2 screenrecord || true
 wait "$rec" || true
 adb pull /sdcard/studio.mp4 proof/ || true
 for scene in tickets recompose sombre;do
   adb exec-out run-as cm.naxa.zipple cat files/frames-$scene.txt >proof/frames-$scene.txt || true
 done
 adb logcat -d -s AndroidRuntime:E ZippleGL:E >proof/runtime.txt || true
 for name in compact-carte compact-tickets compact-nuit comptable paiement dsf plats plats-tour operations navigation navigation-nuit recherche mesh-perspective mesh-rotation mesh-dessus mesh-zoom mesh-retour plateau eclate recompose accueil points service panier tickets commande perspective rotation dessus zoom retour sombre;do
   adb exec-out run-as cm.naxa.zipple cat files/$name.png >proof/$name.png || true
 done
}
trap finish EXIT
adb shell am instrument -w -r -e class cm.naxa.zipple.DiningDeviceTest,cm.naxa.zipple.ZippleRouteHostInstrumentedTest,cm.naxa.zipple.ProfessionalDirectoryTest,cm.naxa.zipple.ZippleUiReview cm.naxa.zipple.test/androidx.test.runner.AndroidJUnitRunner |tee proof/result.txt


# Record the isolated component checks outside the video and HWUI timing windows.
finish
trap - EXIT
mkdir -p proof/review
# Keep the directory evidence available even if another scenario fails.
record_directory(){
 for segment in 1 2 3 4; do
  test ! -f proof/directory-ended || break
  adb shell screenrecord --time-limit 165 --bit-rate 2500000 "/sdcard/operations-$segment.mp4" || break
 done
}
record_directory >proof/directory-record.log 2>&1 &
directory_rec=$!
stop_directory(){
 touch proof/directory-ended
 adb shell pkill -2 screenrecord || true
 wait "$directory_rec" || true
 adb pull /sdcard/operations-1.mp4 proof/directory.mp4
 for segment in 2 3 4; do
  if adb shell test -s "/sdcard/operations-$segment.mp4";then
   adb pull "/sdcard/operations-$segment.mp4" "proof/directory-$segment.mp4"
  fi
 done
}
trap stop_directory EXIT
adb shell am instrument -w -r -e class cm.naxa.zipple.ZippleVisualDirectory cm.naxa.zipple.test/androidx.test.runner.AndroidJUnitRunner |tee proof/directory-result.txt
trap - EXIT
stop_directory
adb exec-out run-as cm.naxa.zipple tar -cf - -C files review | tar -xf - -C proof
grep -Eq 'OK \(6 tests\)' proof/directory-result.txt
test "$(find proof/review -name 'drawer-*.png' | wc -l)" -eq 33
test "$(find proof/review -name 'form-*.png' | wc -l)" -eq 69

grep -Eq 'OK \(15 tests\)' proof/result.txt
for file in studio.mp4 directory.mp4 perspective.png mesh-retour.png review/check-supplier.png review/login-en.png review/restricted.png review/unavailable.png; do
 test -s "proof/$file"
done
for name in recherche-vide operations-vide postes-restaurant postes-snack postes-bar postes-attente; do
 test -s "proof/review/$name.png"
done
