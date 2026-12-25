#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA && test "$GITHUB_ACTIONS" = true || exit 1
umask 077
source_dir=$PWD
lab="$RUNNER_TEMP/ns-lab"
mkdir "$lab"
cd "$lab"
supabase --version
supabase init
sed -i 's/^major_version = .*/major_version = 17/' supabase/config.toml
# Local gateway v2 does not verify the asymmetric tokens issued by local Auth.
# Let the unchanged function check GoTrue, device session and RLS. Probe both paths.
printf '\n[functions.naxa-services-auth]\nverify_jwt = false\n' >>supabase/config.toml
mkdir -p supabase/functions/_shared
cp -r "$source_dir/supabase/functions/naxa-services-auth" supabase/functions/
cp "$source_dir/supabase/functions/_shared/naxa-services-device-session.ts" supabase/functions/_shared/
supabase start -x studio,imgproxy,inbucket,logflare,vector,supavisor >"$RUNNER_TEMP/stack.log" 2>&1 || { grep -iE 'failed|error|rate exceeded' "$RUNNER_TEMP/stack.log" | tail -3 | cut -c1-140; exit 1; }
supabase status -o env >"$RUNNER_TEMP/stack.env"
set -a
source "$RUNNER_TEMP/stack.env"
set +a
test "$API_URL" = http://127.0.0.1:54321
[[ "$DB_URL" =~ ^postgres(ql)?://postgres:postgres@127\.0\.0\.1:54322/postgres$ ]]
cd "$source_dir"
export NS_PASSWORD_1="$(openssl rand -hex 20)Aa4!" NS_PASSWORD_2="$(openssl rand -hex 20)Aa4!"
printf 'export NS_PASSWORD_1=%q NS_PASSWORD_2=%q\n' "$NS_PASSWORD_1" "$NS_PASSWORD_2" >"$RUNNER_TEMP/qa-accounts"
node scripts/naxa-services/jobly-auth-lab.mjs seed
# Bootstrap only the empty test container. No linked project or migration command.
{
 for sql in supabase/drafts/naxa_services_{v1,v2_activity_onboarding_management}.sql; do
   grep -q '^rollback;$' "$sql"
   sed 's/^rollback;$/commit;/' "$sql"
 done
 python3 - <<'PY'
from pathlib import Path
s=Path('supabase/drafts/naxa_services_v8_subscription_payment.sql').read_text()
# Only the subscription tables, underlying read helpers and access snapshot.
print(s[:s.index('create function public.ns_subscription_amount')])
print(s[s.index('create function public.ns_erp_access_reason'):s.index('create policy ns_loyalty_programs_subscription_guard')])
print(s[s.index('create function public.ns_subscription_access_state'):s.rindex('rollback;')])
print('commit;')
PY
 cat scripts/naxa-services/jobly-auth-fixture.sql
} | psql "$DB_URL" -X -q -v ON_ERROR_STOP=1
sleep 3
node scripts/naxa-services/jobly-auth-lab.mjs probe
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -keyout "$RUNNER_TEMP/ns.key" -out "$RUNNER_TEMP/ns.crt" -subj /CN=127.0.0.1 -addext subjectAltName=IP:127.0.0.1 2>/dev/null
d=apps/android/naxa-services/src/debug
mkdir -p "$d/res/xml" "$d/res/raw"
cp "$RUNNER_TEMP/ns.crt" "$d/res/raw/ns_local.crt"
echo '<network-security-config><domain-config><domain>127.0.0.1</domain><trust-anchors><certificates src="@raw/ns_local"/></trust-anchors></domain-config></network-security-config>' >"$d/res/xml/ns_lab.xml"
echo '<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application android:networkSecurityConfig="@xml/ns_lab" /></manifest>' >"$d/AndroidManifest.xml"
gradle -p apps/android/naxa-services/standalone --max-workers=2 -Dorg.gradle.jvmargs=-Xmx4g -Pkotlin.compiler.execution.strategy=in-process -PNS_AUTH_FUNCTION_URL=https://127.0.0.1:18443/functions/v1/naxa-services-auth -PNS_SUPABASE_ANON_KEY="$ANON_KEY" :naxa-services:assembleDebug :naxa-services:assembleDebugAndroidTest >"$RUNNER_TEMP/build.log" 2>&1 || { grep -E '^e:|^> |^FAILURE|^\\* What' "$RUNNER_TEMP/build.log" | tail -16; exit 1; }
