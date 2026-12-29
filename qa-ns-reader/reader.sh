set -euo pipefail
sha=229212fdf5842191d0a93fc95d9ca1423b346866
cd "$RUNNER_TEMP"
git init -q services-reader
cd services-reader
git fetch --quiet --no-tags --depth=1 https://github.com/google/talkback.git "$sha"
git -c advice.detachedHead=false checkout -q --detach FETCH_HEAD
test "$(git rev-parse HEAD)" = "$sha"
grep -Fq 'TfPu_release_16_2' version.gradle
test "$(git hash-object shared.gradle)" = c783e539d04078e89ffdcfa1c22f7d0a5342db45
test "$(git hash-object talkback/src/main/AndroidManifest.xml)" = c873e354c26a1b7f472dd77a975a6960562ff85f
echo "Reader verified $sha"
python3 - <<'PY'
from pathlib import Path
p=Path("shared.gradle")
b=p.read_text()
old='abiFilters "armeabi-v7a", "arm64-v8a"'
assert b.count(old)==1
p.write_text(b.replace(old,'abiFilters "x86_64"'))
p=Path("talkback/src/main/AndroidManifest.xml")
xml=p.read_text()
q='<intent><action android:name="android.intent.action.TTS_SERVICE"/></intent>'
assert "android.intent.action.TTS_SERVICE" not in xml
p.write_text(xml.replace('<queries>','<queries>'+q,1) if '<queries>' in xml else xml.replace('</manifest>','<queries>'+q+'</queries></manifest>',1))
PY
printf 'sdk.dir=%s\n' "$ANDROID_HOME" > local.properties
export ANDROID_SDK="$ANDROID_HOME"
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" 'platforms;android-36' 'build-tools;35.0.0' 'ndk;21.4.7075529' > "$RUNNER_TEMP/sdk-reader.log" 2>&1
cat > "$RUNNER_TEMP/reader.gradle" <<'GRADLE'
def mirror = { repos ->
  repos.withType(org.gradle.api.artifacts.repositories.MavenArtifactRepository).configureEach { repo ->
    if (repo.url?.host == 'repo.maven.apache.org') repo.url=java.net.URI.create("https://maven-central.storage-download.googleapis.com/maven2/")
  }
}
gradle.settingsEvaluated { settings ->
  mirror(settings.pluginManagement.repositories)
  mirror(settings.dependencyResolutionManagement.repositories)
}
allprojects {p ->
  mirror(p.buildscript.repositories)
  mirror(p.repositories)
}
GRADLE
ok=false
for mode in mirror normal; do
  args=()
  if [ "$mode" = mirror ]; then args+=(-I "$RUNNER_TEMP/reader.gradle"); fi
  if gradle --no-daemon --max-workers=2 --console=plain -Dorg.gradle.parallel=false "${args[@]}" :assemblePhoneDebug > "$RUNNER_TEMP/reader.log" 2>&1; then ok=true;break;fi
  grep -Eo 'status code [0-9]+|Could not resolve|Could not find|UnknownHostException|No space left|Compilation error|BUILD FAILED|What went wrong|ndk-build|[[:alnum:]_]+[.]gradle[: ]+[0-9]+|[[:alnum:]_]+[.]java:[0-9]+' "$RUNNER_TEMP/reader.log" | head -12 || true
  grep -Eiq '429|Could not resolve|Could not find|timeout|timed out' "$RUNNER_TEMP/reader.log" || break
done
"$ok"
mapfile -t files < <(find build/outputs/apk/phone/debug -name '*.apk' -type f)
test "${#files[@]}" = 1
tool="$ANDROID_HOME/build-tools/35.0.0"
"$tool/apksigner" verify "${files[0]}"
"$tool/aapt" dump badging "${files[0]}" > "$RUNNER_TEMP/tool-meta"
grep -q "^package: name='com.android.talkback'" "$RUNNER_TEMP/tool-meta"
grep -q "versionName='TfPu_release_16_2" "$RUNNER_TEMP/tool-meta"
cp "${files[0]}" "$RUNNER_TEMP/services-reader.apk"
echo "Verified reader APK $(sha256sum "$RUNNER_TEMP/services-reader.apk" | cut -d ' ' -f1)"