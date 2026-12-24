#!/usr/bin/env bash
set -euo pipefail

apk="${1:?Usage: verify-navigation3-acceptance-apk.sh <APK>}"
test -s "$apk"

test "$(apkanalyzer manifest application-id "$apk")" = cm.naxa.naxaservices
test "$(apkanalyzer manifest min-sdk "$apk")" = 26
test "$(apkanalyzer manifest target-sdk "$apk")" = 35
test "$(apkanalyzer manifest debuggable "$apk")" = true

# A bundled dependency alone is not proof that the workspace actually calls it.
workspace="$(apkanalyzer dex code --class cm.naxa.naxaservices.WorkspaceDisplayKt "$apk")"
if ! grep -Eq 'Landroidx/navigation3/ui/[^;]+;->NavDisplay\(' <<< "$workspace"; then
  echo 'NS_ACCEPTANCE_NAVIGATION3_MISSING: WorkspaceDisplay does not call NavDisplay' >&2
  exit 1
fi
echo 'NS_ACCEPTANCE_NAVIGATION3_DALVIK_PASS'
