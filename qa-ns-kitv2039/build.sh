#!/usr/bin/env bash
set -euo pipefail
# Run only in the isolated Jobly worker. The archived build files stay pristine.
cd "$(dirname "$0")"
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA
sha256sum -c INPUTS.sha256 > /dev/null
export NS_CI_DIRECT_KSP=1
work=$(mktemp -d "$RUNNER_TEMP/services-notifications.XXXXXXXX")
cp -a apps packages assets qa scripts "$work/"
cd "$work"
app=apps/android/naxa-services
sed -i 's/signingConfig = signingConfigs.getByName("naxaRelease")/signingConfig = null/' "$app/build.gradle.kts"
grep -q 'signingConfig = null' "$app/build.gradle.kts"
sed -i '/^dependencyResolutionManagement/s@google(); mavenCentral()@google(); maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }; mavenCentral()@' apps/android/naxa-services/standalone/settings.gradle.kts
sed -i '/^    repositories/s@google(); mavenCentral()@google(); maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }; mavenCentral()@' apps/android/naxa-services/standalone/settings.gradle.kts
bash qa/naxa-services/build.sh --max-workers=2 -Dorg.gradle.jvmargs=-Xmx4g -Pkotlin.compiler.execution.strategy=in-process :naxa-services:assembleRelease
apk="$app/build/outputs/apk/release/naxa-services-release-unsigned.apk"
if ! test -s "$apk"; then apk=$(find "$app/build/outputs/apk/release/" -name '*-unsigned.apk' -print -quit); fi
test -s "$apk"
tools=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)
"$tools/aapt" dump badging "$apk" > "$work/check"
grep "^package: name='cm.naxa.naxaservices' versionCode='14' versionName='0.3.9'" "$work/check"
grep "sdkVersion:'26'" "$work/check"
grep "targetSdkVersion:'35'" "$work/check"
"$tools/aapt" dump xmltree "$apk" AndroidManifest.xml > "$work/manifest"
grep -q "NaxaServicesFirebaseMessagingService" "$work/manifest"
if "$tools/apksigner" verify "$apk" >/dev/null 2>&1; then exit 1; fi
unzip -p "$apk" 'classes*.dex' | strings > "$work/strings"
for marker in register_push_token_v2 resolve_push_v2; do grep -q "$marker" "$work/strings"; done
if grep -E 'InboxStatesTest|ServicesBindingTest|ServicesDepth|localhost:|10\.0\.2\.2:' "$work/strings"; then exit 1; fi
echo 'PASS unsigned notification receiver and contract'
sha256sum "$apk"
