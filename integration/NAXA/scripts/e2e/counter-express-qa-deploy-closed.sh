#!/usr/bin/env bash
# Deliberately unavailable to push-triggered workflows. Deploy closed Worker only
# after owner approval + isolated database marker/manifest + free Cloudflare access.
set -euo pipefail
set +x
cd "$(dirname "$0")/../.."
test "${GITHUB_REF:-refs/heads/$(git branch --show-current)}" = "refs/heads/qa/naxa-ticket-express-integral-20261222"
git merge-base --is-ancestor a6c6f211e3002aeddffdcc44b20bee2ae9ff1904 HEAD
git diff --exit-code a6c6f211e3002aeddffdcc44b20bee2ae9ff1904 HEAD -- android src/lib/promoteurPaymentSms.ts src/lib/supabase/bearer-auth.ts
test "${NAXA_COUNTER_QA_PROJECT_REF:-}" = "pwfftcsjyeibxxqhwysw"
test "${NAXA_COUNTER_QA_URL:-}" = "https://pwfftcsjyeibxxqhwysw.supabase.co"
test "${NAXA_COUNTER_QA_CF_ACCOUNT_ID:-}" = "d36bf94078c26b43b0a70df395b601b6"
: "${NAXA_COUNTER_QA_GATE:?QA HMAC key required}"
: "${NAXA_COUNTER_QA_EXPIRES_AT:?QA hard window expiry required}"
: "${NAXA_COUNTER_QA_SERVICE_KEY:?QA service key required}"
: "${NAXA_COUNTER_QA_ANON:?QA anon required}"
: "${NAXA_COUNTER_QA_CF_API_TOKEN:?dedicated QA token required}"
[[ "${#NAXA_COUNTER_QA_GATE}" -ge 48 ]]
[[ "$NAXA_COUNTER_QA_EXPIRES_AT" =~ ^[0-9]{10}$ ]]
now="$(date +%s)"; (( NAXA_COUNTER_QA_EXPIRES_AT > now && NAXA_COUNTER_QA_EXPIRES_AT <= now+1800 ))
[[ "$NAXA_COUNTER_QA_ANON" != "$NAXA_COUNTER_QA_SERVICE_KEY" ]]
[[ -d .wrangler/counter-express-qa-dry-run ]]
umask 077
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
export NAXA_COUNTER_QA_TMP="$tmp"
# Validate project JWT claims and verify real isolated marker and manifest
# without displaying any secret or fixture account token.
node --input-type=module <<'JS'
import fs from "node:fs";
import {randomBytes} from "node:crypto";
const e=process.env,ref="pwfftcsjyeibxxqhwysw";
for(const [key,role] of [[e.NAXA_COUNTER_QA_ANON,"anon"],[e.NAXA_COUNTER_QA_SERVICE_KEY,"service_role"]]){
 if(key.includes(".")){const p=JSON.parse(Buffer.from(key.split(".")[1],"base64url"));if(p.ref!==ref||p.role!==role)throw Error("QA key claims refused");}
 else if(!key.startsWith(role==="anon"?"sb_publishable_":"sb_secret_"))throw Error("QA key format refused");
}
const key=e.NAXA_COUNTER_QA_SERVICE_KEY;
const post=async (name,body={})=>{const r=await fetch(e.NAXA_COUNTER_QA_URL+"/rest/v1/rpc/"+name,{method:"POST",headers:{"Content-Type":"application/json",apikey:key,...(key.startsWith("sb_secret_")?{}:{Authorization:"Bearer "+key})},body:JSON.stringify(body),redirect:"error"});if(!r.ok){console.log("QA_DIRECT_RPC_DIAGNOSTIC",name,"HTTP",r.status);throw Error("QA isolation RPC unavailable: "+name);}return r.json()};
const marker=await post("naxa_counter_qa_environment_identity");
const manifest=await post("naxa_counter_qa_fixture_manifest");
const fixturePrefix="22ce0000-0000-4000-8000-0000000000";
if(marker.marker!=="counter-express-20261222"||marker.project_ref!==ref||marker.synthetic_only!==true||
 manifest.marker!==marker.marker||manifest.project_ref!==ref||manifest.synthetic_only!==true||
 ![manifest.cashier_id,manifest.client_id,manifest.outsider_id].every(x=>typeof x==="string"&&x.startsWith(fixturePrefix))||
 manifest.sales?.length!==2||!manifest.sales.every(s=>[s.sale_id,s.pharmacie_id,s.device_id,s.product_id].every(x=>typeof x==="string"&&x.startsWith(fixturePrefix))))
 throw Error("QA isolation/fixture manifest refused");
const nonce={p_nonce:randomBytes(16).toString("hex"),p_ts:Math.floor(Date.now()/1000)};
if(await post("naxa_counter_qa_claim_http_nonce",nonce)!==true||await post("naxa_counter_qa_claim_http_nonce",nonce)!==false)throw Error("QA direct REST nonce contract refused");
console.log("QA_DIRECT_REST_SERVICE_NONCE_ACCEPT_AND_REPLAY_DENY");
const c=JSON.parse(fs.readFileSync("wrangler.counter-express-qa.jsonc","utf8"));
if(c.name!=="naxa-counter-express-qa-20261222"||c.main!=="./cloudflare/counter-express-qa-worker.mjs"||c.workers_dev!==false||c.preview_urls!==false||c.triggers.crons.length||c.assets||c.vars.NAXA_COUNTER_QA_PRIVATE_MODE!=="signed-window-no-access")throw Error("Only closed QA Worker permitted");
fs.writeFileSync(e.NAXA_COUNTER_QA_TMP+"/secrets.json",JSON.stringify({NAXA_COUNTER_QA_GATE:e.NAXA_COUNTER_QA_GATE,SUPABASE_SECRET_KEY:key}),{mode:0o600});
console.log("QA_DATABASE_MARKER_AND_FIXTURE_MANIFEST_VERIFIED");
JS
# Never reuse another globally configured Wrangler token.
export CLOUDFLARE_ACCOUNT_ID="$NAXA_COUNTER_QA_CF_ACCOUNT_ID"
export CLOUDFLARE_API_TOKEN="$NAXA_COUNTER_QA_CF_API_TOKEN"
if ! npx --no-install wrangler deploy --config wrangler.counter-express-qa.jsonc --secrets-file "$tmp/secrets.json" --var "NEXT_PUBLIC_SUPABASE_URL:$NAXA_COUNTER_QA_URL" --var "NEXT_PUBLIC_SUPABASE_ANON_KEY:$NAXA_COUNTER_QA_ANON" --var "NAXA_COUNTER_QA_PROJECT_REF:$NAXA_COUNTER_QA_PROJECT_REF" --var "NAXA_COUNTER_QA_CANDIDATE:a6c6f211e3002aeddffdcc44b20bee2ae9ff1904" --var "NAXA_COUNTER_QA_EXPIRES_AT:$NAXA_COUNTER_QA_EXPIRES_AT" >"$tmp/deploy" 2>&1; then
 echo "Closed Worker deployment failed; no route authorized."
 exit 1
fi
node --input-type=module <<'JS'
const e=process.env,base="https://api.cloudflare.com/client/v4/accounts/"+e.NAXA_COUNTER_QA_CF_ACCOUNT_ID+"/workers/scripts/naxa-counter-express-qa-20261222";
async function read(path){const r=await fetch(base+"/"+path,{headers:{Authorization:"Bearer "+e.NAXA_COUNTER_QA_CF_API_TOKEN},redirect:"error"}); if(!r.ok)throw Error("QA Worker readback denied: "+path);const x=await r.json();if(x.success!==true)throw Error("QA Worker readback invalid: "+path);return x.result;}
const [settings,scheduled,subdomain]=await Promise.all([read("settings"),read("schedules"),read("subdomain")]);
const b=settings.bindings??[];
if(!["NAXA_COUNTER_QA_GATE","SUPABASE_SECRET_KEY","NEXT_PUBLIC_SUPABASE_URL","NEXT_PUBLIC_SUPABASE_ANON_KEY","NAXA_COUNTER_QA_PROJECT_REF","NAXA_QA_ONLY","NAXA_COUNTER_QA_PRIVATE_MODE","NAXA_COUNTER_QA_EXPIRES_AT"].every(n=>b.some(x=>x.name===n)))throw Error("QA binding mismatch");
if(b.some(x=>/FIREBASE|GOOGLE_APPS_SCRIPT|SMTP|CRON_SECRET|PAYMENT_API|ORANGE_API|MTN_API/.test(x.name)))throw Error("Forbidden QA bindings");
if((scheduled.schedules??[]).length!==0||subdomain.enabled!==false||subdomain.previews_enabled!==false)throw Error("QA route/schedule not closed");
console.log("QA_WORKER_DEPLOYED_CLOSED_NO_CRON_NO_PUBLIC_OR_PREVIEW");
JS
echo "STOP: Keep closed until signed HMAC window runner. Cloudflare Access not activated. No real payment."
