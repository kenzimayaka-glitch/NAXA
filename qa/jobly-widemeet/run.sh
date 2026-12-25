#!/bin/bash
set -euo pipefail
umask 077
root="$PWD/integration/FAMILLE-NAXA"
sql=integration/FAMILLE-NAXA/supabase/drafts/widemeet_n1_identity.sql
# The slices below correspond to tables, scopes, the limiter and refresh functions only.
test "$(git rev-parse "HEAD:$sql")" = "bb1442a31d75afc61ecdf5f78d9ef15808facdde"
sandbox=$(mktemp -d)
sed -n -e '5,101p' -e '104,130p' -e '198,210p' -e '503,539p' "$sql" > "$sandbox/fixture.sql"
echo "NOTIFY pgrst,'reload schema';" >> "$sandbox/fixture.sql"
cp qa/jobly-widemeet/test.mjs "$root/apps/web/widemeet/src/session.mjs" "$sandbox/"
cd "$sandbox"
supabase init >/dev/null
trap 'if [[ -n "${edge:-}" ]]; then kill "$edge" || true; fi; supabase stop --no-backup >/dev/null 2>&1 || true; rm -f local.env startup.log function.log' EXIT
supabase start -x studio,inbucket,edge-runtime,storage-api,imgproxy,realtime,logflare,vector,postgres-meta,supavisor >startup.log 2>&1 || { echo 'Local stack startup failed';exit 1; }
supabase status -o env >local.env 2>/dev/null
source local.env
[[ "$API_URL" == http://127.0.0.1:54321 && "$DB_URL" == *@127.0.0.1:54322/postgres ]]
psql "$DB_URL" -Xq -1 -v ON_ERROR_STOP=1 -f fixture.sql
export SUPABASE_URL="$API_URL" SUPABASE_SERVICE_ROLE_KEY="$SERVICE_ROLE_KEY"
# Bind only to loopback in the disposable working copy, keeping the request handler unchanged.
file="$root/supabase/functions/widemeet-auth/index.ts"
grep -qF 'Deno.serve(async request=>' "$file"
sed -i 's/Deno.serve(async request=>/Deno.serve({hostname:"127.0.0.1",port:8000},async request=>/' "$file"
env -i PATH="$PATH" HOME="$HOME" SUPABASE_URL="$API_URL" SUPABASE_ANON_KEY="$ANON_KEY" SUPABASE_SERVICE_ROLE_KEY="$SERVICE_ROLE_KEY" WM_AUTH_QUALIFIED=true WM_ALLOWED_ORIGINS=https://widemeet.example \
  deno run --no-config --no-prompt --no-remote --allow-env --allow-net=127.0.0.1:8000,127.0.0.1:54321 "$file" >function.log 2>&1 &
edge=$!
for i in {1..40}; do
  if curl -fs -o /dev/null -X OPTIONS http://127.0.0.1:8000/widemeet-auth; then break; fi
  if ! kill -0 "$edge" 2>/dev/null; then echo 'Function startup failed'; grep -oE 'NotCapable|PermissionDenied|Module not found|SyntaxError' function.log || true; exit 1; fi
  sleep 1
done
node test.mjs
