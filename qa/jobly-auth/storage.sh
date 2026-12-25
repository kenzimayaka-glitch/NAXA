#!/bin/bash
set -euo pipefail
src="$PWD/integration/NAXA"
umask 077
sandbox=$(mktemp -d)
cd "$sandbox"
mkdir -p e2e
cp "$src/scripts/e2e/storage-qualification.cjs" e2e/
# Isolate the existing bucket and its three policies. No application migrations in the sandbox.
python3 - "$src" <<'PY'
import pathlib as p,re,sys
src=p.Path(sys.argv[1])
ddl=(src/'supabase/reconciliation/bulk02_credit_phase_a.sql').read_text()
bucket=re.findall(r'insert into storage\.buckets\([^;]+;',ddl)
policies=re.findall(r'create policy credit_marketplace_proof_(?:insert|read|delete)_own on storage\.objects[^;]+;',ddl)
assert len(bucket)==1 and len(policies)==3 and all('credit-marketplace-justificatifs' in stmt for stmt in bucket+policies)
p.Path('fixtures.sql').write_text('\n'.join(bucket+policies))
# Only change the origin in the disposable copy. Keep the checked-in Replay harness pinned.
source=(src/'scripts/storage-e2e.cjs').read_text()
guard='parsedUrl.protocol !== "https:" || parsedUrl.hostname !== PROJECT_REF + ".supabase.co"'
assert source.count(guard)==1
p.Path('storage.cjs').write_text(source.replace(guard,'parsedUrl.href !== "http://127.0.0.1:54321/"'))
PY
supabase init >/dev/null
trap 'supabase stop --no-backup >/dev/null 2>&1 || true; rm -f .test.env report startup.log' EXIT
supabase start -x studio,inbucket,edge-runtime,imgproxy,realtime,logflare,vector,postgres-meta,supavisor >startup.log 2>&1 || { echo 'Local stack startup failed'; exit 1; }
supabase status -o env >.test.env 2>/dev/null
source .test.env
[[ "$API_URL" == http://127.0.0.1:54321 && "$DB_URL" == *@127.0.0.1:54322/postgres ]]
psql "$DB_URL" -Xq -v ON_ERROR_STOP=1 -f fixtures.sql
export NAXA_STORAGE_E2E_CREDIT_ONLY=1 NAXA_STORAGE_E2E_URL="$API_URL"
export NAXA_STORAGE_E2E_ADMIN_KEY="$SERVICE_ROLE_KEY" NAXA_STORAGE_E2E_ANON_KEY="$ANON_KEY"
result=0
node storage.cjs >report 2>&1 || result=$?
grep -E '^PASS |^CLEANUP PASS|^Storage E2E Replay : [0-9]+ PASS' report || true
if (( result != 0 )); then
  grep -Eo '(HTTP |status[=: ]+)[0-9]{3}|[A-Za-z]+Error|^Storage E2E FAILED' report | tail -6 || true
  exit 1
fi
grep -Fq '9 PASS, 0 SKIP' report
[[ "$(psql "$DB_URL" -XAtqc "select (select count(*) from auth.users) + (select count(*) from storage.objects)")" = 0 ]]
echo 'PASS zero users and objects after cleanup'
