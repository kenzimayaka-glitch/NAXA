#!/usr/bin/env bash
# Only after explicit owner authorization of the temporary public-facing HMAC route.
set -euo pipefail
set +x
cd "$(dirname "$0")/../.."
test "${NAXA_COUNTER_QA_CF_ACCOUNT_ID:-}" = d36bf94078c26b43b0a70df395b601b6
test "${NAXA_COUNTER_QA_PROJECT_REF:-}" = pwfftcsjyeibxxqhwysw
: "${NAXA_COUNTER_QA_CF_API_TOKEN:?Dedicated QA token is required}"
: "${NAXA_COUNTER_QA_SERVICE_KEY:?Replay2 key is required}"
test -d .wrangler/counter-express-qa-dry-run
export NAXA_COUNTER_QA_GATE="$(openssl rand -hex 32)"
export NAXA_COUNTER_QA_EXPIRES_AT="$(($(date +%s)+900))"
export NAXA_COUNTER_QA_WORKER_URL="https://naxa-counter-express-qa-20261222.naxa-home.workers.dev"
opened=false
function finish(){
 local rc=$?
 trap - EXIT INT TERM
 if [[ "$opened" == true ]]; then
   if ! node scripts/e2e/counter-express-qa-window.mjs close; then
     echo "QA_ROUTE_CLOSURE_UNVERIFIED; immediately close exact QA Worker, never declare pass."
     exit 1
   fi
 fi
 exit "$rc"
}
trap finish EXIT INT TERM
# Closed deploy verifies marker, manifest, no cron, no public route, no preview.
bash scripts/e2e/counter-express-qa-deploy-closed.sh
# Enable briefly; set opened first so even a failed exchange invokes closure.
opened=true
node scripts/e2e/counter-express-qa-window.mjs open
# A plain curl 403 can be an edge response; the Node recipe below waits
# for three exact-version 403 refusals and validates provenance of every result.
# Actual signed HTTP route, synthetic accounts/transactions only, no retry.
node --experimental-strip-types scripts/e2e/counter-express-qa-hosted.mjs
# EXIT trap closes the exact QA workers.dev and confirms disabled state.
