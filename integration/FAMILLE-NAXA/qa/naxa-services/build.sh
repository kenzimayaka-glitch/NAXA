#!/usr/bin/env bash
# Only retry a transient plugin resolution failure. Tests and compilation errors stay terminal.
set -euo pipefail
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for delay in 0 20 45; do
    sleep "$delay"
    if gradle --no-daemon -p apps/android/naxa-services/standalone "$@" 2>&1 | tee "$log"; then
        exit 0
    fi
    grep -Fq "Plugin [id: 'com.google.devtools.ksp'" "$log" || exit 1
    grep -Fq 'was not found in any of the following sources' "$log" || exit 1
done
exit 1
