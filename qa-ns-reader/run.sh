#!/bin/bash
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
test "$RUNNER_ENVIRONMENT" = github-hosted
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 35
adb shell svc wifi disable
adb shell svc data disable
adb shell wm size 480x1040
adb shell wm density 160
adb shell settings put system font_scale 2.00
adb shell cmd uimode night no
adb install -t services.apk
adb install -t probe.apk
adb install -t services-reader.apk
p=cm.naxa.naxaservices
adb shell am start -W -n "$p.test/.Wake" >/dev/null
adb shell cmd package query-services -a android.intent.action.TTS_SERVICE -c android.intent.category.DEFAULT | grep -qF "$p.test.LabSpeech"
cleanup(){
  adb shell settings delete secure enabled_accessibility_services
  adb shell settings put secure accessibility_enabled 0
  adb shell settings delete secure tts_default_synth
}
trap cleanup EXIT
adb shell settings put secure tts_default_synth "$p.test"
adb shell settings put secure enabled_accessibility_services com.android.talkback/com.google.android.marvin.talkback.TalkBackService
adb shell settings put secure accessibility_enabled 1
sleep 15
adb shell dumpsys activity services com.android.talkback | grep 'TalkBackService' >/dev/null
adb shell input keyevent BACK
adb shell input keyevent HOME
adb shell settings get system font_scale
adb shell dumpsys activity services "$p.test" | grep -c 'LabSpeech' || true
adb logcat -d -s NsSpeech:I '*:S' | sort -u | tail -6
status=0
for lang in fr en ar card; do
  adb logcat -c
  timeout 100 adb shell am instrument -w -r -e lang "$lang" -e class "$p.ServicesReaderTest" "$p.test/androidx.test.runner.AndroidJUnitRunner" > "$RUNNER_TEMP/result" || status=1
  adb logcat -d -s NsSpeech:I '*:S' > "$RUNNER_TEMP/nsmarkers"
  cat "$RUNNER_TEMP/nsmarkers"
  grep -E '^(OK \(|FAILURES|Tests run|INSTRUMENTATION_CODE|INSTRUMENTATION_RESULT: shortMsg|INSTRUMENTATION_STATUS: stack=|[[:space:]]*at cm.naxa.naxaservices.ServicesReaderTest\.)' "$RUNNER_TEMP/result" | cut -c1-170 || true
  grep -q 'OK (1 test)' "$RUNNER_TEMP/result" || status=1
  python3 - "$lang" "$RUNNER_TEMP/nsmarkers" <<'PY' || status=1
import sys, pathlib
lang=sys.argv[1]
records=pathlib.Path(sys.argv[2]).read_text().splitlines()
for k in (['read','total','cancel','empty'] if lang=='card' else ['dark','light','reader']):
 ident=lang+'_'+k
 begin=next(i for i,l in enumerate(records) if 'focus '+ident in l)
 end=next(i for i,l in enumerate(records) if 'held '+ident in l)
 assert any('spoken '+ident in l for l in records[begin+1:end]),ident
 print("PASS spoken",ident)
PY
done
exit "$status"
