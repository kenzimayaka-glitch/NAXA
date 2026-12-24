#!/usr/bin/env bash
set -euo pipefail
pkg=cm.naxa.naxaservices
dir=${NS_RECIPE_APK_DIR:?expected candidate APK archive}
mkdir -p visual-evidence
git rev-parse HEAD > visual-evidence/commit.txt
sha256sum "$dir/app.apk" "$dir/instrumentation.apk" > visual-evidence/apk-sha256.txt
adb install -r "$dir/app.apk"
adb install -r "$dir/instrumentation.apk"
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | tr -d '\r' | grep -Fxq enabled
adb shell am instrument -w -r -e class "$pkg.RecurringChargesNavigationTest#promoterBackFromChargesReturnsToProfileWithoutOpeningAnotherDestination" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tr -d '\r' | tee visual-evidence/charges-navigation.log
grep -Fxq 'OK (1 test)' visual-evidence/charges-navigation.log
for frame in charges profile-return; do
  adb exec-out run-as "$pkg" cat "files/bulk2-$frame.png" > "visual-evidence/$frame.png"
  file "visual-evidence/$frame.png" | grep -q 'PNG image data'
done
if cmp -s visual-evidence/charges.png visual-evidence/profile-return.png; then
  echo 'Expected different rendered destinations' >&2
  exit 1
fi
