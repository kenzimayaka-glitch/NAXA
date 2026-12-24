#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
# Build only; never docker, production, deployment or mutation from this stage.
test "${GITHUB_REF:-refs/heads/$(git branch --show-current)}" = "refs/heads/qa/naxa-ticket-express-integral-20261222"
git merge-base --is-ancestor a6c6f211e3002aeddffdcc44b20bee2ae9ff1904 HEAD
git diff --exit-code a6c6f211e3002aeddffdcc44b20bee2ae9ff1904 HEAD -- android src/lib/promoteurPaymentSms.ts src/lib/supabase/bearer-auth.ts
: "${NAXA_COUNTER_QA_PROJECT_REF:?dedicated verified QA project ref}"
: "${NAXA_COUNTER_QA_URL:?dedicated verified QA URL}"
: "${NAXA_COUNTER_QA_ANON:?dedicated QA anon key}"
[[ "$NAXA_COUNTER_QA_PROJECT_REF" =~ ^[a-z]{20}$ ]]
[[ "$NAXA_COUNTER_QA_PROJECT_REF" != "eouwtuusnsuxaejsxknf" ]]
[[ "$NAXA_COUNTER_QA_PROJECT_REF" == "pwfftcsjyeibxxqhwysw" ]] # owner authorized QA only; marker still required at runtime
[[ "$NAXA_COUNTER_QA_URL" == "https://$NAXA_COUNTER_QA_PROJECT_REF.supabase.co" ]]
for x in SUPABASE_SECRET_KEY SUPABASE_SERVICE_ROLE_KEY FIREBASE_SERVICE_ACCOUNT_JSON CLOUDFLARE_API_TOKEN NAXA_COUNTER_QA_GATE NAXA_COUNTER_QA_SERVICE_KEY; do
  [[ -z "${!x:-}" ]] || { echo "No private key at build stage"; exit 1; }
done
export NEXT_PUBLIC_SUPABASE_URL="$NAXA_COUNTER_QA_URL"
export NEXT_PUBLIC_SUPABASE_ANON_KEY="$NAXA_COUNTER_QA_ANON"
node -e 'const k=process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY;if(k.includes(".")){const c=JSON.parse(Buffer.from(k.split(".")[1],"base64url"));if(c.role!=="anon"||c.ref!==process.env.NAXA_COUNTER_QA_PROJECT_REF)throw Error("Anon key not QA");}else if(!k.startsWith("sb_publishable_"))throw Error("Bad public key format");'
npm ci --no-audit --no-fund
npm install --no-save --package-lock=false wrangler@4.164.0
# Qualify the exact shared source route under Node and bundle with Wrangler.
node --experimental-strip-types scripts/e2e/naxa-express-counter-client-route-contract.mjs
npx tsc --noEmit
npx --no-install wrangler deploy --config wrangler.counter-express-qa.jsonc --dry-run --outdir .wrangler/counter-express-qa-dry-run
echo COUNTER_QA_BUILD_ONLY_NO_DEPLOY
