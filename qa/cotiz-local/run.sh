#!/bin/bash
set -euo pipefail
umask 077
root=$PWD/integration/FAMILLE-NAXA
tests=$PWD/qa/cotiz-local
box=$(mktemp -d)
cd "$box"
python3 "$root/docs/cotiz/deployment/prepare-hosted-gateway.py" "$box/gateway.ts"
python3 - "$root" <<'PY'
from pathlib import Path
import sys
gateway=Path('gateway.ts')
src=gateway.read_text()
entry='Deno.serve(async req=>'
assert src.count(entry)==1
# Change only the listen address. The compiled gateway is confined to the local stack.
gateway.write_text(src.replace(entry,'Deno.serve({hostname:"127.0.0.1",port:8431},async req=>'))
# Reuse only the original invitation function in a synthetic schema. No migration execution.
source=Path(sys.argv[1])/'supabase/drafts/cotiz/05-invitation-links.sql'
sql=source.read_text()
start=sql.index('create function public.cz_b1_invitation_link(')
body=sql[start:sql.index('end $$;',start)+7]
assert body.endswith('end $$;') and body.count('create function')==1
Path('invitation.sql').write_text(body)
PY
supabase init >/dev/null
cleanup(){
  if [[ -n "${pid:-}" ]]; then kill "$pid" 2>/dev/null || true; fi
  supabase stop --no-backup >/dev/null 2>&1 || true
  rm -f .test.env startup.log gateway.log
}
trap cleanup EXIT
supabase start -x studio,inbucket,edge-runtime,storage-api,imgproxy,realtime,logflare,vector,postgres-meta,supavisor >startup.log 2>&1 || { echo 'Local service startup failed'; exit 1; }
supabase status -o env >.test.env 2>/dev/null
source .test.env
[[ "$API_URL" == http://127.0.0.1:54321 && "$DB_URL" == *@127.0.0.1:54322/postgres ]]
psql "$DB_URL" -Xq -v ON_ERROR_STOP=1 -f "$tests/schema.sql" -f invitation.sql -f "$tests/grants.sql"
# Only this isolated child process sees the runner settings. No repository credentials or remote host.
env -i PATH="$PATH" HOME="$HOME" SUPABASE_URL="$API_URL" SUPABASE_SERVICE_ROLE_KEY="$SERVICE_ROLE_KEY" SUPABASE_ANON_KEY="$ANON_KEY" COTIZ_HOSTED_ENABLED=true COTIZ_TERMS_VERSION='test-only' COTIZ_ALLOWED_ORIGINS='https://cotiz.example' deno run --no-prompt --no-remote --allow-env --allow-net=127.0.0.1:8431,127.0.0.1:54321 gateway.ts >gateway.log 2>&1 &
pid=$!
for i in {1..45};do
  if curl --noproxy '*' -fsS -X OPTIONS http://127.0.0.1:8431/ >/dev/null 2>&1;then break;fi
  kill -0 "$pid" 2>/dev/null || { echo 'Deno server failed'; exit 1; }
  sleep 1
done
export API_URL ANON_KEY SERVICE_ROLE_KEY
node "$tests/test.mjs"
psql "$DB_URL" -Xq -v ON_ERROR_STOP=1 -f "$tests/verify.sql"
echo 'PASS unique active membership, receipt, accepted invitation and audit row in PostgreSQL'
