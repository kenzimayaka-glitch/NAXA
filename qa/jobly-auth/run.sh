#!/bin/bash
set -euo pipefail
src="$PWD/integration/NAXA"
tests="$PWD/qa/jobly-auth"
sandbox="$(mktemp -d)"
cd "$sandbox"
mkdir -p src/app/api/auth/login src/lib/{auth,supabase} src/app/api/who
cp "$src/src/app/api/auth/login/route.ts" src/app/api/auth/login/
cp "$src/src/lib/supabase/server.ts" src/lib/supabase/
cp "$src/src/lib/pharmacie-rate-limit.ts" src/lib/
cp "$src/src/lib/auth/finalized-profile.ts" src/lib/auth/
cp "$tests/check.mjs" .
cp "$tests/who.ts" src/app/api/who/route.ts
node - "$src/package.json" <<'NODE'
const d=require(process.argv[2]).dependencies, fs=require('fs')
const deps=Object.fromEntries(['next','react','react-dom','@supabase/ssr','@supabase/supabase-js'].map(k=>[k,d[k]]))
fs.writeFileSync('package.json',JSON.stringify({private:true,dependencies:{...deps,typescript:'5.6.2','@types/node':'22','@types/react':'19'}}))
fs.writeFileSync('tsconfig.json',JSON.stringify({compilerOptions:{baseUrl:'.',paths:{'@/*':['./src/*']}}}))
NODE
npm install --no-fund --no-audit --ignore-scripts --legacy-peer-deps &
npm_pid=$!
supabase init >/dev/null
trap 'if [[ -n "${server:-}" ]]; then kill "$server" || true; fi; supabase stop --no-backup >/dev/null 2>&1 || true; rm -f .test.env' EXIT
supabase start -x studio,inbucket,edge-runtime,storage-api,imgproxy,realtime,logflare,vector,postgres-meta,supavisor >startup.log 2>&1 || { grep -E 'failed|Error response|not healthy' startup.log | cut -c1-100 | tail -3; exit 1; }
supabase status -o env >.test.env 2>/dev/null
source .test.env
[[ "$API_URL" == http://127.0.0.1:54321 && "$DB_URL" == *@127.0.0.1:54322/postgres ]]
psql "$DB_URL" -Xq -v ON_ERROR_STOP=1 -f "$tests/fixture.sql"
wait "$npm_pid"
export NEXT_PUBLIC_SUPABASE_URL="$API_URL" NEXT_PUBLIC_SUPABASE_ANON_KEY="$ANON_KEY" SUPABASE_SECRET_KEY="$SERVICE_ROLE_KEY"
export NAXA_RATE_LIMIT_SECRET="$(openssl rand -hex 32)" NEXT_TELEMETRY_DISABLED=1
node_modules/.bin/next dev --webpack -H 127.0.0.1 -p 3100 >app.log 2>&1 &
server=$!
for i in {1..60};do if curl -s -o /dev/null http://127.0.0.1:3100/api/who;then break;fi;sleep 1;done
node check.mjs || { grep -E 'phase:|errorCode:|Module not found|Error: ' app.log | head -8 | cut -c1-99; exit 1; }
