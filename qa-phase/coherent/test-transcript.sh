#!/usr/bin/env bash
set -euo pipefail
cd "$GITHUB_WORKSPACE/integration/FAMILLE-NAXA"
node - <<'NODE' &
const fs=require('node:fs'),https=require('node:https'),dir=process.env.RUNNER_TEMP;
https.createServer({key:fs.readFileSync(dir+'/ns-replay.key'),cert:fs.readFileSync(dir+'/ns-replay.crt')},async(req,res)=>{
 if(req.url!='/rest/v1/rpc/ns_daily_briefing'||req.method!=='POST'||req.headers.authorization!=='Bearer synthetic'){res.writeHead(403);res.end();return}
 let body='';for await(const s of req)body+=s;
 const {p_day,p_org,p_site}=JSON.parse(body);
 if(p_site!=='site'||p_org!=='org'||!/^\d{4}-\d{2}-\d{2}$/.test(p_day)){res.writeHead(400);res.end();return}
 const r={day:p_day,generated_at:new Date().toISOString(),scope:'personal',coverage:'partial_confirmed_server_facts',finance:null,appointments:{scheduled_count:2,completed_count:1},personal_clock_events:{event_count:3}};
 res.writeHead(200,{'content-type':'application/json'});res.end(JSON.stringify(r));console.log('TEST_RESPONSE issued for local DailyBriefingCard')
}).listen(8443,'127.0.0.1')
NODE
pid=$!
trap 'kill "$pid" || true' EXIT
adb reverse tcp:8443 tcp:8443
pkg=cm.naxa.naxaservices
adb install -t apps/android/naxa-services/build/outputs/apk/debug/naxa-services-debug.apk
adb install -t apps/android/naxa-services/build/outputs/apk/androidTest/debug/naxa-services-debug-androidTest.apk
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
status=0
for lang in en fr ff-CM es it zh-CN;do
 f="$RUNNER_TEMP/$lang.log"
 adb shell am instrument -w -r -e nsLang "$lang" -e class "$pkg.ReportReadingTest" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" >"$f"
 echo "RUN $lang"
 grep -E 'Error|Exception|Failed|ReportReadingTest.kt:|OK \(' "$f"|cut -c1-165|head -12 || true
 grep -q 'OK (1 test)' "$f" || status=1
done
adb shell run-as "$pkg" cat files/report-checks.txt
adb shell pm grant "$pkg" android.permission.RECORD_AUDIO
f="$RUNNER_TEMP/transcript.log"
adb shell am instrument -w -r -e class "$pkg.TranscriptTest" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" >"$f"
adb shell pm revoke "$pkg" android.permission.RECORD_AUDIO
grep -E 'Error|Exception|Failed|TranscriptTest.kt:|OK \(' "$f" | cut -c1-155 | head -15 || true
grep -q 'OK (1 test)' "$f"
echo "PASS SYNTHETIC TRANSCRIPTS 6 languages private finance refusal and late callback dropped; no microphone or real ASR"
exit "$status"
