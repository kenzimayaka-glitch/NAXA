#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
evidence=build/bulk2-direct-link-proof
mkdir -p "$evidence"
git rev-parse HEAD > "$evidence/commit.txt"
app=build/outputs/apk/debug/loyable-debug.apk
testapk=$(find build/outputs/apk/androidTest/debug -maxdepth 1 -name '*.apk' -size +0 -print -quit)
sha256sum "$app" "$testapk" >> "$evidence/commit.txt"
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | tr -d '\r' | grep -Fxq enabled
adb shell settings put global animator_duration_scale 0
adb install -r "$app"
adb install -r -t "$testapk"
adb shell pm clear cm.naxa.loyable | tr -d '\r' | grep -Fxq Success
set +e
trap 'adb shell dumpsys activity activities > "$evidence/activities.txt" || true; adb shell am force-stop cm.naxa.loyable || true' EXIT
adb shell am instrument -w -r -e class cm.naxa.loyable.LivingDirectLinkNavigationTest cm.naxa.loyable.test/androidx.test.runner.AndroidJUnitRunner | tr -d '\r' | tee "$evidence/recipe.log"
rc=$?
set -e
for name in recovery login-after-link; do
  adb exec-out run-as cm.naxa.loyable cat "files/bulk2-$name.png" > "$evidence/$name.png"
  file "$evidence/$name.png" | grep -q 'PNG image data'
done
if cmp -s "$evidence/recovery.png" "$evidence/login-after-link.png"; then
  echo 'Expected distinct recovery and login renders' >&2
  exit 1
fi

adb exec-out run-as cm.naxa.loyable cat files/bulk2-link-result.txt > "$evidence/assertions.txt"
grep -Fxq 'LOYABLE_BULK2_DIRECT_LINK_ASSERTIONS_PASS' "$evidence/assertions.txt"
(( rc == 0 ))
grep -Fxq 'OK (1 test)' "$evidence/recipe.log"
