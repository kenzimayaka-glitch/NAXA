set -euo pipefail
test_class=cm.naxa.zipple.ZippleServiceDirectoryTest
log="$RUNNER_TEMP/zipple-directory-gradle.log"
for attempt in 1 2; do
  if gradle --no-daemon --configure-on-demand --max-workers=2 :zipple:clean :zipple:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=$test_class" 2>&1 | tee "$log"; then exit 0; fi
  if [[ "$attempt" == 2 ]] || grep -Eiq 'Starting [0-9]+ tests|There were [0-9]+ failures|FAILURES!!!|:zipple:connectedDebugAndroidTest FAILED' "$log" || ! grep -Eiq 'repo.maven.apache.org' "$log" || ! grep -Eiq 'status code 429|429[[:space:]]+Too Many Requests' "$log"; then exit 1; fi
  sleep 20
done
exit 1
