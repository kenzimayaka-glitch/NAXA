#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_ACTIONS" = true
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA
test "$RUNNER_ENVIRONMENT" = github-hosted
export PATH="$(pg_config --bindir):$PATH" PGHOST="$RUNNER_TEMP" PGDATABASE=services_link_lab
initdb -D "$RUNNER_TEMP/pg" --auth-local=trust --auth-host=reject >/dev/null
pg_ctl -D "$RUNNER_TEMP/pg" -l "$RUNNER_TEMP/server.log" -o "-k $PGHOST -c listen_addresses=''" start
trap 'pg_ctl -D "$RUNNER_TEMP/pg" stop -m fast' EXIT
createdb "$PGDATABASE"
q=qa/naxa-services/card/connected
export NS_CARD_CASE="${NS_CARD_CASE:-journey}"
case "$NS_CARD_CASE" in journey|named|denials) ;; *) exit 2 ;; esac
psql -Xqv ON_ERROR_STOP=1 -f "$q/environment.sql"
sed 's/^rollback;$/commit;/' supabase/drafts/naxa_services_v1.sql | psql -Xqv ON_ERROR_STOP=1
psql -Xqv ON_ERROR_STOP=1 -f "$q/catalog.sql"
echo 'bfa6004d416a040cd572c5f4fb205dde3c7129a4b04c69c8972d573c97ce4fba  supabase/review/applied/20261230081434_naxa_services_cards_review_closed_v1.sql' | sha256sum -c -
psql -Xqv ON_ERROR_STOP=1 -1 -f supabase/review/applied/20261230081434_naxa_services_cards_review_closed_v1.sql
psql -Xqv ON_ERROR_STOP=1 -f lab.sql
test "$(psql -XqAtc "select count(*) from pg_trigger where tgfoid='ns_card_private.on_reversal()'::regprocedure and tgenabled='O'")" = 3
echo 'PASS 20261230081434 -> invitation FK, 3 hooks, 2 API roles in local ephemeral database'
cp supabase/functions/naxa-services-cards/card-handler.mjs "$RUNNER_TEMP/"
cp apps/web/naxa-services/functions/api/services/card.js "$RUNNER_TEMP/card.mjs"
python3 - <<'PY'
import re,pathlib,os
P=pathlib.Path
lab=P(os.environ['RUNNER_TEMP'])
src=P('supabase/functions/naxa-services-auth/index.ts').read_text()
names='anonHeaders sha256 cardPrograms sessionPayload jwtClaim personalAlias personalStep nativeLogin servicesCodeDigest activationStep activatePromoter'.split()
parts=re.split(r'(?m)(?=^(?:async )?function )',src)
picked=[s for s in parts if any(re.match('(?:async )?function '+n+r'\(',s) for n in names)]
assert len(picked)==len(names)
q=P('qa/naxa-services/card/connected')
(lab/'run.mts').write_text((q/'ports.mts').read_text()+'\n'+'\n'.join(picked)+'\n'+(q/(os.environ['NS_CARD_CASE']+'.mts')).read_text())
my=P('../inputs/qa-ns-access15/supabase/functions/naxa-control-client-provision/handler.mjs').read_text()
assert 'const p_digest=await servicesCodeDigest(service,scope.p_request,code)' in my
(lab/'issuer.mjs').write_text(my[my.index('function servicesActivationCode()'):]+'\nexport {servicesActivationCode,servicesCodeDigest}\n')
PY
cd "$RUNNER_TEMP"
node --experimental-strip-types run.mts
