#!/bin/bash
set -euo pipefail
umask 077
repo="$PWD"
suite="$repo/qa/jobly-kotlin"
contracts="$RUNNER_TEMP/contracts"
clients="$RUNNER_TEMP/clients"
cd "$(mktemp -d)"
export CLIENT_FIXTURES="$PWD/accounts.json"
trap 'supabase stop --no-backup >/dev/null 2>&1 || true; rm -f .local.env accounts.json startup.log gradle.log compile.log' EXIT
supabase init >/dev/null
gradle -p "$clients" --max-workers=2 --continue compileDebugUnitTestKotlin >compile.log 2>&1 &
compiler=$!
supabase start -x studio,inbucket,edge-runtime,storage-api,imgproxy,realtime,logflare,vector,postgres-meta,supavisor >startup.log 2>&1 || { echo 'Local stack failed to start'; exit 1; }
supabase status -o env >.local.env 2>/dev/null
source .local.env
[[ "$API_URL" == http://127.0.0.1:54321 && "$DB_URL" == *@127.0.0.1:54322/postgres ]]
run_seed() {
  PYTHONPATH="$repo/qa/jobly-five" API_URL="$API_URL" ANON_KEY="$ANON_KEY" SERVICE_ROLE_KEY="$SERVICE_ROLE_KEY" DB_URL="$DB_URL" python3 -u "$suite/seed.py" "$contracts" "$1"
}
run_seed seed
if ! wait "$compiler"; then
  grep -E '^e: |^Execution failed|^> |^Could not |^Cannot ' compile.log | grep -Eiv 'password|bearer|apikey|token|secret|eyJ|sb_' | cut -c1-210 | head -30 || true
  exit 1
fi
echo 'PASS compilation of 4 JVM suites'
sleep 1
status=0
gradle -p "$clients" --max-workers=2 --continue testDebugUnitTest --tests '*.SharedContractTest' >gradle.log 2>&1 || status=$?
python3 - "$clients" <<'PY'
from pathlib import Path
from xml.etree import ElementTree as ET
import re,sys
failed=False
for app in ['btp','finance','collect','logistics']:
    root=Path(sys.argv[1])/app/'app/build/test-results/testDebugUnitTest'
    reports=list(root.glob('TEST-*.SharedContractTest.xml'))
    if len(reports)!=1:
        print('MISSING',app,'JUnit report')
        failed=True
        continue
    suite=ET.parse(reports[0]).getroot()
    counts=[int(suite.get(k)) for k in ['tests','failures','errors','skipped']]
    print('JVM',app,counts)
    if counts!=[3,0,0,0]:
        failed=True
        for case in suite.findall('testcase'):
            for issue in case.findall('failure'):
                print('FAIL',app,case.get('name'),issue.get('type'),re.findall(r'HTTP [0-9]{3}|(?:SharedContractTest|DraftSession)\.kt:[0-9]+',issue.text or '')[:5])
if failed:sys.exit(1)
PY
test "$status" -eq 0
run_seed verify
