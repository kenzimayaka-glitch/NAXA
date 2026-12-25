#!/usr/bin/env bash
set -euo pipefail
adb install -r build/outputs/apk/debug/*.apk
adb install -r build/outputs/apk/androidTest/debug/*.apk
adb shell am instrument -w -e class cm.naxa.rh.MultiAccountTest cm.naxa.rh.test/androidx.test.runner.AndroidJUnitRunner > "$RUNNER_TEMP/result"
if ! grep -q '^OK (1 test)' "$RUNNER_TEMP/result"; then
  grep -E 'Failure|^java.lang|^androidx.compose.ui.test|^at cm\.naxa|^INSTRUMENTATION|^Tests run:' "$RUNNER_TEMP/result" | cut -c1-150 | head -30
  exit 1
fi
echo "AUTOMATED PASS · Auth ×2 · 503 recovery · sign-out · member mismatch · tenant separation · site separation · changed role during read · logout · replay"
