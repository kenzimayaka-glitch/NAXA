#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
evidence=build/bulk3-native-dossiers-proof
mkdir -p "$evidence"
git rev-parse HEAD > "$evidence/commit.txt"
app=build/outputs/apk/debug/loyable-debug.apk
testapk=$(find build/outputs/apk/androidTest/debug -maxdepth 1 -name '*.apk' -size +0 -print -quit)
sha256sum "$app" "$testapk" >> "$evidence/commit.txt"
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode | tr -d '\r' | grep -Fxq enabled
adb install -r "$app"
adb install -r -t "$testapk"
adb shell am instrument -w -r -e class cm.naxa.loyable.Bulk3TenantDossiersTest cm.naxa.loyable.test/androidx.test.runner.AndroidJUnitRunner | tr -d '\r' | tee "$evidence/recipe.log"
grep -Fxq 'OK (1 test)' "$evidence/recipe.log"
# Keep the prior dossier assertions; verify the existing authorized draft store separately.
adb shell am instrument -w -r -e class cm.naxa.loyable.PrivateDraftStoreTest cm.naxa.loyable.test/androidx.test.runner.AndroidJUnitRunner | tr -d '\r' | tee "$evidence/bulk6-private-draft.log"
grep -Fxq 'OK (1 test)' "$evidence/bulk6-private-draft.log"
