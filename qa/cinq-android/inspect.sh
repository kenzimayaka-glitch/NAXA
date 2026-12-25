#!/usr/bin/env bash
set -euo pipefail
cd "$RUNNER_TEMP"
tools="$(dirname "$(find "$ANDROID_HOME/build-tools" -name apksigner -type f | sort -V | tail -1)")"
"$tools/aapt" dump badging client.apk > manifest.txt
grep -Fq "package: name='$PACKAGE'" manifest.txt
grep -q '^application-debuggable' manifest.txt
grep -E '^package: |^launchable-activity: ' manifest.txt | cut -c1-140
"$tools/apksigner" verify --verbose --print-certs client.apk > check.txt
grep -Ei '^Signer #1 certificate DN: .*Android Debug' check.txt >/dev/null
grep '^Verified using v2 scheme.*true' check.txt
cert="$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' check.txt)"
[[ "$cert" =~ ^[0-9a-f]{64}$ ]]
sha256sum client.apk > client.sha256
echo "DEBUG_ONLY_NOT_RELEASE app=$CLIENT package=$PACKAGE apk=$(cut -d' ' -f1 client.sha256) debug_cert=$cert"
