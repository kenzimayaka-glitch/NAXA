#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
python3 -c 'import sys; assert sys.version_info >= (3,11)'
node -e 'if(+process.versions.node.split(".")[0]<22) process.exit(1)'
java -version
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
platform=35
if [[ -f scripts/e2e/verify-direct-android-apk.sh ]]; then platform=36; fi
if [[ "${1:-}" != --check ]]; then
  if [[ -n "$sdk" && -x "$sdk/cmdline-tools/latest/bin/sdkmanager" ]]; then
    "$sdk/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$sdk" "platforms;android-$platform" "build-tools;35.0.0" platform-tools </dev/null
  fi
  if ! command -v gradle >/dev/null && [[ ! -x "$HOME/.naxa/gradle-8.14.3/bin/gradle" ]]; then
    tmp=$(mktemp -d)
    trap 'rm -rf -- "$tmp"' EXIT
    curl -fsSL --retry 2 https://services.gradle.org/distributions/gradle-8.14.3-bin.zip -o "$tmp/gradle.zip"
    echo "bd71102213493060956ec229d946beee57158dbd89d0e62b91bca0fa2c5f3531  $tmp/gradle.zip" | sha256sum -c -
    unzip -qo "$tmp/gradle.zip" -d "$HOME/.naxa"
  fi
fi
test -n "$sdk" && test -f "$sdk/platforms/android-$platform/android.jar" || { echo 'SDK Android 35 ou 36 requis'; exit 1; }
for tool in aapt apksigner zipalign; do test -x "$sdk/build-tools/35.0.0/$tool"; done
if ! command -v gradle >/dev/null && ! test -x "$HOME/.naxa/gradle-8.14.3/bin/gradle" && ! test -f gradlew && ! test -f android/gradlew; then
  echo 'Gradle 8.14.3 requis en absence de wrapper'
  exit 1
fi
python3 .codex/naxa-cloud/run.py list
if [[ "${1:-}" != --check ]]; then
  python3 .codex/naxa-cloud/run.py setup
fi
